package ru.sfedu.blockchain;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.cli.CliArguments;
import ru.sfedu.blockchain.cli.CliEntities;
import ru.sfedu.blockchain.cli.CliProvider;
import ru.sfedu.blockchain.cli.CliUsageException;
import ru.sfedu.blockchain.cli.OutputFormat;
import ru.sfedu.blockchain.dataprovider.DataProviderFactory;
import ru.sfedu.blockchain.dataprovider.IDataProvider;
import ru.sfedu.blockchain.dataprovider.ProviderType;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DatabaseProviderFactory;
import ru.sfedu.blockchain.eth.EthereumConfig;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.EthereumRpcClient;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.history.HistoryConfig;
import ru.sfedu.blockchain.history.HistoryRecorder;
import ru.sfedu.blockchain.history.MongoHistoryRepository;
import ru.sfedu.blockchain.indexer.IndexingResult;
import ru.sfedu.blockchain.service.BlockRange;
import ru.sfedu.blockchain.service.BlockchainService;
import ru.sfedu.blockchain.service.IBlockchainService;
import ru.sfedu.blockchain.service.TimeRange;
import ru.sfedu.blockchain.util.JsonConverter;
import ru.sfedu.blockchain.util.LoggingConfigurator;
import ru.sfedu.blockchain.util.TableFormatter;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Точка входа CLI-приложения BlockchainAnal: разбирает аргументы, выбирает провайдер и команду, выводит
 * результат в табличном или JSON-формате.
 */
public class App {

    private static final Logger log = Logger.getLogger(App.class);

    public static final int EXIT_SUCCESS = 0;
    public static final int EXIT_FAILURE = 1;
    public static final int EXIT_USAGE = 2;

    private static final Pattern HASH_PATTERN = Pattern.compile("^0x[0-9a-fA-F]{64}$");
    private static final Pattern ADDRESS_PATTERN = Pattern.compile("^0x[0-9a-fA-F]{40}$");

    private final IBlockchainService injectedService;
    private final IEthereumRpcClient injectedRpcClient;
    private final EthereumMapper mapper;
    private final EthereumConfig injectedEthConfig;

    private IBlockchainService ownedService;
    private EthereumConfig loadedEthConfig;
    private OutputFormat outputFormat = OutputFormat.TABLE;

    /**
     * Создаёт пустой экземпляр класса App.
     */
    public App() {
        this(null, null, null, null);
    }

    /**
     * Создаёт экземпляр класса App с заданными значениями полей.
     *
     * @param service сервисный слой BlockchainAnal
     * @param rpcClient клиент Ethereum JSON-RPC
     * @param mapper маппер Ethereum
     */
    public App(IBlockchainService service, IEthereumRpcClient rpcClient, EthereumMapper mapper) {
        this(service, rpcClient, mapper, null);
    }

    /**
     * Создаёт экземпляр класса App с заданными значениями полей.
     *
     * @param service сервисный слой BlockchainAnal
     * @param rpcClient клиент Ethereum JSON-RPC
     * @param mapper маппер Ethereum
     * @param ethConfig конфигурация Ethereum
     */
    public App(IBlockchainService service, IEthereumRpcClient rpcClient,
               EthereumMapper mapper, EthereumConfig ethConfig) {
        this.injectedService = service;
        this.injectedRpcClient = rpcClient;
        this.mapper = mapper != null ? mapper : new EthereumMapper();
        this.injectedEthConfig = ethConfig;
    }

    /**
     * Запускает CLI-приложение BlockchainAnal и завершает процесс с кодом возврата.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        System.exit(new App().run(args));
    }

    /**
     * Выполняет CLI-команду: разбирает аргументы, подключает провайдер данных и выводит результат.
     *
     * @param rawArguments исходные аргументы командной строки
     * @return код возврата процесса (0 — успех, 1 — ошибка выполнения, 2 — ошибка аргументов).
     */
    public int run(String[] rawArguments) {
        CliArguments arguments;
        try {
            arguments = CliArguments.parse(rawArguments);
            outputFormat = resolveOutputFormat(arguments);
        } catch (CliUsageException ex) {
            log.error("Argument error: " + ex.getMessage(), ex);
            log.info("Use --help to list available commands");
            return EXIT_USAGE;
        }

        LoggingConfigurator.LoggingScope loggingScope = arguments.flag("verbose")
                ? LoggingConfigurator.enableConsoleDebug() : null;
        try {
            if (arguments.flag("help")
                    || arguments.optional("command")
                    .map(value -> "help".equalsIgnoreCase(value)).orElse(false)
                    || (arguments.positionals().size() == 1
                    && "help".equalsIgnoreCase(arguments.positionals().get(0)))) {
                logUsage();
                return EXIT_SUCCESS;
            }
            if (arguments.flag("version")) {
                log.info("BlockchainAnal " + version());
                return EXIT_SUCCESS;
            }

            int positionalIndex = 0;
            List<String> positionals = arguments.positionals();
            String providerValue = arguments.optional("provider").orElse(null);
            if (providerValue == null && positionalIndex < positionals.size()) {
                providerValue = positionals.get(positionalIndex++);
            }
            String command = arguments.optional("command").orElse(null);
            if (command == null && positionalIndex < positionals.size()) {
                command = positionals.get(positionalIndex++);
            }
            if (positionalIndex < positionals.size()) {
                throw new CliUsageException("Unexpected argument: "
                        + positionals.get(positionalIndex));
            }
            if ("help".equalsIgnoreCase(command)) {
                logUsage();
                return EXIT_SUCCESS;
            }
            if (command == null || command.isBlank()) {
                throw new CliUsageException("Command is required");
            }

            CliProvider provider = CliProvider.parse(providerValue);
            switch (provider) {
                case CSV:
                    return executeCrud(provider, ProviderType.CSV, command, arguments);
                case XML:
                    return executeCrud(provider, ProviderType.XML, command, arguments);
                case DB:
                    return executeCrud(provider, null, command, arguments);
                case ETH:
                    return executeEthCommand(command, arguments);
                case SERVICE:
                    return executeServiceCommand(command, arguments);
                case HISTORY:
                    return executeHistoryCommand(command, arguments);
                default:
                    throw new CliUsageException("Unsupported provider: " + provider);
            }
        } catch (CliUsageException ex) {
            log.error("Argument error: " + ex.getMessage(), ex);
            log.info("Use --help to list available commands");
            return EXIT_USAGE;
        } catch (Exception ex) {
            log.error("Command failed: " + ex.getMessage(), ex);
            log.debug("Command failure details", ex);
            return EXIT_FAILURE;
        } finally {
            closeOwnedService();
            if (loggingScope != null) {
                loggingScope.close();
            }
        }
    }

    private int executeCrud(CliProvider cliProvider, ProviderType fileProviderType,
                            String rawCommand, CliArguments arguments) {
        String command = normalizeCrudCommand(rawCommand);
        switch (command) {
            case "create":
            case "read":
            case "update":
            case "delete":
            case "list":
                break;
            default:
                throw new CliUsageException("Unknown CRUD command: " + rawCommand
                        + ". Supported: create, read, update, delete, list");
        }

        Class<? extends BaseEntity> rawEntityClass = CliEntities.resolve(arguments.require("entity"));
        Map<String, String> fields = null;
        if ("create".equals(command) || "update".equals(command)) {
            fields = CliEntities.parseFields(arguments);
        }
        Long id = null;
        if ("read".equals(command) || "update".equals(command) || "delete".equals(command)) {
            id = requireId(arguments);
        }
        boolean recordHistory = arguments.flag("history");
        if (recordHistory && !"create".equals(command) && !"update".equals(command)
                && !"delete".equals(command)) {
            throw new CliUsageException("Option --history is supported only for create, update, delete");
        }
        return executeCrudCommand(cliProvider, fileProviderType, command, rawEntityClass,
                fields, id, recordHistory);
    }

    private <T extends BaseEntity> int executeCrudCommand(CliProvider cliProvider,
                                                          ProviderType fileProviderType,
                                                          String command,
                                                          Class<T> entityClass,
                                                          Map<String, String> fields,
                                                          Long id,
                                                          boolean recordHistory) {
        IDataProvider<T> provider = null;
        MongoHistoryRepository historyRepository = null;
        try {
            HistoryRecorder recorder = null;
            if (recordHistory) {
                HistoryConfig historyConfig = HistoryConfig.load();
                historyRepository = new MongoHistoryRepository(historyConfig.getUri(),
                        historyConfig.getDatabase(), historyConfig.getCollection());
                historyRepository.init();
                recorder = new HistoryRecorder(historyRepository, historyConfig.getActor());
            }
            provider = openProvider(cliProvider, fileProviderType, entityClass, recorder);
            provider.initDataSource();
            switch (command) {
                case "create":
                    T entity = CliEntities.newInstance(entityClass);
                    CliEntities.apply(entity, fields);
                    T saved = provider.saveRecord(entity);
                    printData("Created", saved);
                    return EXIT_SUCCESS;
                case "read":
                    Optional<T> found = provider.getRecordById(id);
                    if (!found.isPresent()) {
                        log.error("Record not found: " + entityClass.getSimpleName() + " id=" + id);
                        return EXIT_FAILURE;
                    }
                    printData("Record", found.get());
                    return EXIT_SUCCESS;
                case "update":
                    Optional<T> existing = provider.getRecordById(id);
                    if (!existing.isPresent()) {
                        log.error("Record not found: " + entityClass.getSimpleName() + " id=" + id);
                        return EXIT_FAILURE;
                    }
                    CliEntities.apply(existing.get(), fields);
                    T updated = provider.saveRecord(existing.get());
                    printData("Updated", updated);
                    return EXIT_SUCCESS;
                case "delete":
                    Optional<T> toDelete = provider.getRecordById(id);
                    if (!toDelete.isPresent()) {
                        log.error("Record not found: " + entityClass.getSimpleName() + " id=" + id);
                        return EXIT_FAILURE;
                    }
                    boolean removed = provider.deleteRecord(toDelete.get());
                    if (!removed) {
                        log.error("Record was not deleted: " + entityClass.getSimpleName()
                                + " id=" + id);
                        return EXIT_FAILURE;
                    }
                    log.info("Deleted " + entityClass.getSimpleName() + " id=" + id);
                    return EXIT_SUCCESS;
                case "list":
                    List<T> all = provider.findAll();
                    printList("Records", all);
                    return EXIT_SUCCESS;
                default:
                    throw new CliUsageException("Unknown CRUD command: " + command);
            }
        } finally {
            closeQuietly(provider);
            closeQuietly(historyRepository);
        }
    }

    private <T extends BaseEntity> IDataProvider<T> openProvider(CliProvider cliProvider,
                                                                 ProviderType fileProviderType,
                                                                 Class<T> entityClass,
                                                                 HistoryRecorder recorder) {
        if (cliProvider == CliProvider.DB) {
            return DatabaseProviderFactory.create(DatabaseConfig.load(), entityClass, recorder);
        }
        if (fileProviderType == null) {
            throw new CliUsageException("File provider type is required");
        }
        return DataProviderFactory.create(fileProviderType, entityClass, recorder);
    }

    private String normalizeCrudCommand(String rawCommand) {
        String normalized = rawCommand.trim().toLowerCase(Locale.ROOT)
                .replace('_', '-');
        switch (normalized) {
            case "create":
            case "add":
            case "save":
                return "create";
            case "read":
            case "get":
                return "read";
            case "update":
            case "edit":
                return "update";
            case "delete":
            case "remove":
                return "delete";
            case "list":
            case "all":
            case "find-all":
                return "list";
            default:
                return normalized;
        }
    }

    private int executeEthCommand(String rawCommand, CliArguments arguments) {
        String command = normalizeEthCommand(rawCommand);
        IEthereumRpcClient rpc = rpc();
        switch (command) {
            case "head":
                log.info("Latest block: " + rpc.getBlockNumber());
                return EXIT_SUCCESS;
            case "chain-id":
                log.info("Chain id: " + rpc.getChainId());
                return EXIT_SUCCESS;
            case "block":
                return ethBlock(arguments, rpc);
            case "receipt":
                return ethReceipt(arguments, rpc);
            case "logs":
                return ethLogs(arguments, rpc);
            default:
                throw new CliUsageException("Unknown eth command: " + rawCommand
                        + ". Supported: head, chain-id, block, tx, logs");
        }
    }

    private String normalizeEthCommand(String rawCommand) {
        String normalized = rawCommand.trim().toLowerCase(Locale.ROOT)
                .replace('_', '-');
        switch (normalized) {
            case "head":
            case "latest":
            case "block-number":
            case "blocknumber":
                return "head";
            case "chain-id":
            case "chainid":
                return "chain-id";
            case "block":
                return "block";
            case "tx":
            case "transaction":
            case "receipt":
                return "receipt";
            case "logs":
            case "log":
                return "logs";
            default:
                return normalized;
        }
    }

    private int ethBlock(CliArguments arguments, IEthereumRpcClient rpc) {
        OptionalLong numberValue = arguments.optionalLong("number");
        Long number = numberValue.isPresent() ? numberValue.getAsLong() : null;
        String hash = arguments.optional("hash").orElse(null);
        if ((number == null) == (hash == null)) {
            throw new CliUsageException("Specify exactly one of --number or --hash");
        }
        Optional<JsonNode> node;
        if (number != null) {
            if (number < 0) {
                throw new CliUsageException("Option --number cannot be negative: " + number);
            }
            node = rpc.getBlockByNumber(number, true);
        } else {
            requireHash(hash, "hash");
            node = rpc.getBlockByHash(hash, true);
        }
        if (!node.isPresent()) {
            log.error("Block not found");
            return EXIT_FAILURE;
        }
        Block block = mapper.mapBlock(node.get());
        printData("Block", block);
        return EXIT_SUCCESS;
    }

    private int ethReceipt(CliArguments arguments, IEthereumRpcClient rpc) {
        String hash = requireHash(arguments.require("hash"), "hash");
        Optional<JsonNode> receipt = rpc.getTransactionReceipt(hash);
        if (!receipt.isPresent()) {
            log.error("Transaction receipt not found: " + hash);
            return EXIT_FAILURE;
        }
        printData("Receipt", receipt.get());
        return EXIT_SUCCESS;
    }

    private int ethLogs(CliArguments arguments, IEthereumRpcClient rpc) {
        long from = requireNonNegativeLong(arguments, "from");
        long to = requireNonNegativeLong(arguments, "to");
        if (to < from) {
            throw new CliUsageException("Option --to cannot be less than --from");
        }
        String address = arguments.optional("contract", "address").orElse(null);
        if (address != null) {
            requireAddress(address, "contract");
        }
        List<JsonNode> logs = rpc.getLogs(from, to, address);
        List<LogEvent> events = mapper.mapLogs(logs);
        printList("Logs", events);
        return EXIT_SUCCESS;
    }

    private int executeHistoryCommand(String rawCommand, CliArguments arguments) {
        String command = normalizeHistoryCommand(rawCommand);
        switch (command) {
            case "list":
                return historyList(arguments);
            case "read":
                return historyRead(arguments);
            case "delete":
                return historyDelete(arguments);
            case "count":
                return historyCount();
            default:
                throw new CliUsageException("Unknown history command: " + rawCommand
                        + ". Supported: list, read, delete, count");
        }
    }

    private String normalizeHistoryCommand(String rawCommand) {
        String normalized = rawCommand.trim().toLowerCase(Locale.ROOT)
                .replace('_', '-');
        switch (normalized) {
            case "all":
            case "find-all":
            case "find":
                return "list";
            case "get":
                return "read";
            case "remove":
                return "delete";
            default:
                return normalized;
        }
    }

    private int historyList(CliArguments arguments) {
        Class<? extends BaseEntity> entityClass = arguments.optional("entity").isPresent()
                ? CliEntities.resolve(arguments.require("entity")) : null;
        final String actor = arguments.optional("actor").orElse(null);
        final Status status = arguments.optional("status").isPresent()
                ? parseHistoryStatus(arguments.require("status")) : null;
        HistoryConfig config = HistoryConfig.load();
        try (MongoHistoryRepository repository = openHistoryRepository(config)) {
            List<HistoryContent> records;
            if (entityClass != null) {
                records = repository.findByClassName(entityClass.getSimpleName());
            } else if (actor != null) {
                records = repository.findByActor(actor);
            } else if (status != null) {
                records = repository.findByStatus(status);
            } else {
                records = repository.findAll();
            }
            if (entityClass != null && actor != null) {
                records = records.stream()
                        .filter(item -> actor.equals(item.getActor()))
                        .collect(Collectors.toList());
            }
            if (status != null) {
                records = records.stream()
                        .filter(item -> status == item.getStatus())
                        .collect(Collectors.toList());
            }
            printList("History", records);
            return EXIT_SUCCESS;
        }
    }

    private int historyRead(CliArguments arguments) {
        String id = arguments.require("id");
        HistoryConfig config = HistoryConfig.load();
        try (MongoHistoryRepository repository = openHistoryRepository(config)) {
            Optional<HistoryContent> found = repository.findById(id);
            if (!found.isPresent()) {
                log.error("History record not found: id=" + id);
                return EXIT_FAILURE;
            }
            printData("History record", found.get());
            return EXIT_SUCCESS;
        }
    }

    private int historyDelete(CliArguments arguments) {
        String id = arguments.require("id");
        HistoryConfig config = HistoryConfig.load();
        try (MongoHistoryRepository repository = openHistoryRepository(config)) {
            boolean removed = repository.deleteById(id);
            if (!removed) {
                log.error("History record not found: id=" + id);
                return EXIT_FAILURE;
            }
            log.info("Deleted history record: id=" + id);
            return EXIT_SUCCESS;
        }
    }

    private int historyCount() {
        HistoryConfig config = HistoryConfig.load();
        try (MongoHistoryRepository repository = openHistoryRepository(config)) {
            log.info("History records: " + repository.count());
            return EXIT_SUCCESS;
        }
    }

    private MongoHistoryRepository openHistoryRepository(HistoryConfig config) {
        MongoHistoryRepository repository = new MongoHistoryRepository(config.getUri(),
                config.getDatabase(), config.getCollection());
        repository.init();
        return repository;
    }

    private Status parseHistoryStatus(String value) {
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        try {
            return Status.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new CliUsageException("Option --status must be SUCCESS or FAULT: " + value);
        }
    }

    private int executeServiceCommand(String rawCommand, CliArguments arguments) {
        String command = normalizeServiceCommand(rawCommand);
        switch (command) {
            case "sync":
                return serviceSync(arguments);
            case "start":
                return report(service().startIndexing()) ? EXIT_SUCCESS : EXIT_FAILURE;
            case "stop":
                return report(service().stopIndexing()) ? EXIT_SUCCESS : EXIT_FAILURE;
            case "status":
                return report(service().getIndexerStatus()) ? EXIT_SUCCESS : EXIT_FAILURE;
            case "block":
                return serviceBlock(arguments);
            case "tx":
                return serviceTransaction(arguments);
            case "address":
                return serviceAddress(arguments);
            case "top":
                return serviceTopAddresses(arguments);
            case "transactions":
                return serviceTransactions(arguments);
            case "tokens":
                return report(service().getTokens()) ? EXIT_SUCCESS : EXIT_FAILURE;
            case "transfers":
                return serviceTransfers(arguments);
            case "logs":
                return serviceLogs(arguments);
            case "anomalies":
                return serviceAnomalies(arguments);
            case "reorgs":
                return report(service().getReorganizations()) ? EXIT_SUCCESS : EXIT_FAILURE;
            case "speed":
                return serviceSpeed(arguments);
            default:
                throw new CliUsageException("Unknown service command: " + rawCommand
                        + ". Supported: sync, start, stop, status, block, tx, address, "
                        + "top, transactions, tokens, transfers, logs, anomalies, reorgs, speed");
        }
    }

    private String normalizeServiceCommand(String rawCommand) {
        String normalized = rawCommand.trim().toLowerCase(Locale.ROOT)
                .replace('_', '-');
        switch (normalized) {
            case "transaction":
                return "tx";
            case "txs":
            case "transactions-by-address":
                return "transactions";
            case "address-summary":
                return "address";
            case "top-addresses":
                return "top";
            case "token-transfers":
                return "transfers";
            case "logs-by-contract":
                return "logs";
            case "reorganizations":
                return "reorgs";
            case "indexer-status":
                return "status";
            case "indexer-speed":
                return "speed";
            case "sync-from-last":
                return "sync";
            default:
                return normalized;
        }
    }

    private int serviceSync(CliArguments arguments) {
        boolean follow = arguments.flag("follow");
        if (follow) {
            if (arguments.has("from") || arguments.has("to")) {
                throw new CliUsageException("--follow cannot be combined with --from or --to");
            }
            Integer iterations = null;
            if (arguments.has("iterations")) {
                iterations = arguments.requirePositiveInt("iterations");
            }
            return followSync(iterations);
        }
        if (arguments.has("iterations")) {
            throw new CliUsageException("--iterations requires --follow");
        }
        boolean hasFrom = arguments.optional("from").isPresent();
        boolean hasTo = arguments.optional("to").isPresent();
        if (hasFrom != hasTo) {
            throw new CliUsageException("Specify both --from and --to or neither");
        }
        OperationResult<IndexingResult> result;
        if (hasFrom) {
            long from = requireNonNegativeLong(arguments, "from");
            long to = requireNonNegativeLong(arguments, "to");
            if (from > to) {
                throw new CliUsageException("Option --to cannot be less than --from");
            }
            result = service().sync(new BlockRange(from, to));
        } else {
            result = service().syncFromLast();
        }
        return report(result) ? EXIT_SUCCESS : EXIT_FAILURE;
    }

    private int followSync(Integer maxIterations) {
        int completed = 0;
        while (!Thread.currentThread().isInterrupted()) {
            OperationResult<IndexingResult> result = service().syncFromLast();
            if (!report(result)) {
                return EXIT_FAILURE;
            }
            completed++;
            if (maxIterations != null && completed >= maxIterations) {
                return EXIT_SUCCESS;
            }
            long interval = Math.max(1L, ethConfig().getPollIntervalMillis());
            try {
                Thread.sleep(interval);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                log.info("Follow indexing interrupted", ex);
                return EXIT_SUCCESS;
            }
        }
        return EXIT_SUCCESS;
    }

    private int serviceBlock(CliArguments arguments) {
        OptionalLong numberValue = arguments.optionalLong("number");
        Long number = numberValue.isPresent() ? numberValue.getAsLong() : null;
        String hash = arguments.optional("hash").orElse(null);
        if ((number == null) == (hash == null)) {
            throw new CliUsageException("Specify exactly one of --number or --hash");
        }
        if (number != null) {
            if (number < 0) {
                throw new CliUsageException("Option --number cannot be negative: " + number);
            }
            return report(service().getBlock(number)) ? EXIT_SUCCESS : EXIT_FAILURE;
        }
        requireHash(hash, "hash");
        return report(service().findBlockByHash(hash)) ? EXIT_SUCCESS : EXIT_FAILURE;
    }

    private int serviceTransaction(CliArguments arguments) {
        String hash = requireHash(arguments.require("hash"), "hash");
        return report(service().getTransaction(hash)) ? EXIT_SUCCESS : EXIT_FAILURE;
    }

    private int serviceAddress(CliArguments arguments) {
        String address = arguments.optional("address").orElse(null);
        boolean hasTop = arguments.optional("top", "limit").isPresent();
        if (address != null && hasTop) {
            throw new CliUsageException("Specify either --address or --top, not both");
        }
        if (address != null) {
            requireAddress(address, "address");
            return report(service().getAddressSummary(address)) ? EXIT_SUCCESS : EXIT_FAILURE;
        }
        if (hasTop) {
            return serviceTopAddresses(arguments);
        }
        throw new CliUsageException("Specify --address or --top");
    }

    private int serviceTopAddresses(CliArguments arguments) {
        int limit;
        if (arguments.optional("top").isPresent()) {
            limit = arguments.requirePositiveInt("top");
        } else if (arguments.optional("limit").isPresent()) {
            limit = arguments.requirePositiveInt("limit");
        } else {
            throw new CliUsageException("Missing required option --top");
        }
        return report(service().getTopAddresses(limit)) ? EXIT_SUCCESS : EXIT_FAILURE;
    }

    private int serviceTransactions(CliArguments arguments) {
        String address = requireAddress(arguments.require("address"), "address");
        return report(service().getTransactionsByAddress(address)) ? EXIT_SUCCESS : EXIT_FAILURE;
    }

    private int serviceTransfers(CliArguments arguments) {
        String address = requireAddress(arguments.require("address"), "address");
        return report(service().getTokenTransfers(address)) ? EXIT_SUCCESS : EXIT_FAILURE;
    }

    private int serviceLogs(CliArguments arguments) {
        String contract = requireAddress(arguments.require("contract"), "contract");
        return report(service().getLogsByContract(contract)) ? EXIT_SUCCESS : EXIT_FAILURE;
    }

    private int serviceAnomalies(CliArguments arguments) {
        if (arguments.flag("detect")) {
            return report(service().detectAnomalies()) ? EXIT_SUCCESS : EXIT_FAILURE;
        }
        return report(service().getAnomalies()) ? EXIT_SUCCESS : EXIT_FAILURE;
    }

    private int serviceSpeed(CliArguments arguments) {
        LocalDateTime from = parseDateTime(arguments.require("from"), "from");
        LocalDateTime to = parseDateTime(arguments.require("to"), "to");
        if (!from.isBefore(to)) {
            throw new CliUsageException("Option --from must be before --to");
        }
        try {
            return report(service().getIndexerSpeed(new TimeRange(from, to)))
                    ? EXIT_SUCCESS : EXIT_FAILURE;
        } catch (IllegalArgumentException ex) {
            throw new CliUsageException(ex.getMessage());
        }
    }

    private boolean report(OperationResult<?> result) {
        if (result == null) {
            log.error("Operation returned no result");
            return false;
        }
        if (!result.isSuccess()) {
            log.error("Operation failed (" + result.getStatus() + "): " + result.getMessage());
            return false;
        }
        log.info("Result: " + result.getMessage());
        if (result.getData().isPresent()) {
            Object data = result.getData().get();
            if (data instanceof List) {
                printList("Data", (List<?>) data);
            } else {
                printData("Data", data);
            }
        }
        return true;
    }

    private void printData(String prefix, Object data) {
        if (data == null) {
            log.info(prefix + ": none");
            return;
        }
        try {
            if (outputFormat == OutputFormat.JSON) {
                log.info(prefix + ": " + JsonConverter.objectToJson(data));
            } else {
                log.info(prefix + ":\n" + TableFormatter.format(data));
            }
        } catch (RuntimeException ex) {
            log.error("Cannot format output: " + ex.getMessage(), ex);
            log.info(prefix + ": " + data);
        }
    }

    private OutputFormat resolveOutputFormat(CliArguments arguments) {
        if (!arguments.has("format")) {
            return OutputFormat.TABLE;
        }
        return OutputFormat.parse(arguments.require("format"));
    }

    private void printList(String prefix, List<?> values) {
        if (values == null || values.isEmpty()) {
            log.info(prefix + ": []");
            return;
        }
        printData(prefix + " (" + values.size() + ")", values);
    }

    private IBlockchainService service() {
        if (injectedService != null) {
            return injectedService;
        }
        if (ownedService == null) {
            ownedService = BlockchainService.create(ethConfig(), DatabaseConfig.load());
        }
        return ownedService;
    }

    private IEthereumRpcClient rpc() {
        if (injectedRpcClient != null) {
            return injectedRpcClient;
        }
        return new EthereumRpcClient(ethConfig());
    }

    private EthereumConfig ethConfig() {
        if (injectedEthConfig != null) {
            return injectedEthConfig;
        }
        if (loadedEthConfig == null) {
            loadedEthConfig = EthereumConfig.load();
        }
        return loadedEthConfig;
    }

    private void closeOwnedService() {
        if (ownedService != null) {
            IBlockchainService service = ownedService;
            ownedService = null;
            try {
                service.close();
            } catch (RuntimeException ex) {
                log.error("Cannot close blockchain service: " + ex.getMessage(), ex);
            }
        }
    }

    private void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception ex) {
            log.error("Cannot close provider: " + ex.getMessage(), ex);
        }
    }

    private Long requireId(CliArguments arguments) {
        long id = arguments.requireLong("id");
        if (id <= 0) {
            throw new CliUsageException("Option --id must be positive: " + id);
        }
        return id;
    }

    private long requireNonNegativeLong(CliArguments arguments, String name) {
        long value = arguments.requireLong(name);
        if (value < 0) {
            throw new CliUsageException("Option --" + name + " cannot be negative: " + value);
        }
        return value;
    }

    private String requireHash(String value, String name) {
        if (value == null || !HASH_PATTERN.matcher(value).matches()) {
            throw new CliUsageException("Option --" + name
                    + " must be a 0x-prefixed 64-character hex string");
        }
        return value;
    }

    private String requireAddress(String value, String name) {
        if (value == null || !ADDRESS_PATTERN.matcher(value).matches()) {
            throw new CliUsageException("Option --" + name
                    + " must be a 0x-prefixed 40-character hex address");
        }
        return value;
    }

    private LocalDateTime parseDateTime(String value, String name) {
        String normalized = value.length() > 10 && value.charAt(10) == ' '
                ? value.substring(0, 10) + "T" + value.substring(11) : value;
        try {
            return LocalDateTime.parse(normalized);
        } catch (DateTimeParseException ex) {
            throw new CliUsageException("Option --" + name
                    + " must be ISO date-time (yyyy-MM-ddTHH:mm:ss): " + value);
        }
    }

    private String version() {
        Package appPackage = App.class.getPackage();
        if (appPackage != null && appPackage.getImplementationVersion() != null
                && !appPackage.getImplementationVersion().isBlank()) {
            return appPackage.getImplementationVersion();
        }
        return "1.0-SNAPSHOT";
    }

    private void logUsage() {
        log.info("\nBlockchainAnal CLI\n"
                + "Usage: java -jar blockchainAnal.jar --provider <provider> --command <command> [options]\n"
                + "Providers:\n"
                + "  csv, xml  CRUD over files in blockchain.data.dir (default: data)\n"
                + "  db        CRUD over JDBC database configured by db.* settings\n"
                + "  eth       Direct Ethereum JSON-RPC: head, chain-id, block, tx, logs\n"
                + "  service   Indexer and analytics: sync, start, stop, status, block, tx,\n"
                + "            address, top, transactions, tokens, transfers, logs,\n"
                + "            anomalies, reorgs, speed\n"
                + "  history   MongoDB change history: list, read, delete, count\n"
                + "CRUD commands (csv, xml, db): create, read, update, delete, list\n"
                + "Common options:\n"
                + "  --entity <Entity>  Block, Transaction, Address, Token, TokenTransfer,\n"
                + "                     LogEvent, Anomaly, Reorganization, IndexerStatus\n"
                + "  --id <id>          Record identifier for read/update/delete\n"
                + "  --args a=b,c=d     Entity fields for create/update\n"
                + "  --history          Record CRUD operations in MongoDB history\n"
                + "  --actor <name>     Filter history by actor\n"
                + "  --status <S|F>     Filter history by status: SUCCESS or FAULT\n"
                + "  --from/--to        Block range for sync, block/time range for logs/speed\n"
                + "  --follow           Continuous sync from last indexed block\n"
                + "  --iterations <n>   Number of follow iterations (default: unlimited)\n"
                + "  --address <addr>   Address for service queries\n"
                + "  --top <n>          Limit for top addresses\n"
                + "  --hash <hash>      Block or transaction hash\n"
                + "  --contract <addr>  Contract address\n"
                + "  --detect           Run anomaly detection and save results (service anomalies)\n"
                + "  --format, -f <table|json>\n"
                + "                     Output format (default: table)\n"
                + "  --verbose, -v      Show DEBUG messages in console (also written to logs/app.log)\n"
                + "  --help, --version  Show help or version");
    }
}
