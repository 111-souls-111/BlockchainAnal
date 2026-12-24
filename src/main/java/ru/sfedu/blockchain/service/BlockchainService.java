package ru.sfedu.blockchain.service;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.OperationResult;
import ru.sfedu.blockchain.anomaly.AnomalyDetector;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Reorganization;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DatabaseProviderFactory;
import ru.sfedu.blockchain.db.IQueryProvider;
import ru.sfedu.blockchain.eth.EthereumConfig;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.EthereumRpcClient;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.eth.RpcException;
import ru.sfedu.blockchain.indexer.IndexerService;
import ru.sfedu.blockchain.indexer.IndexerStateStore;
import ru.sfedu.blockchain.indexer.IndexingResult;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Сервисный слой синхронизации, запросов и аналитики.
 */
public class BlockchainService implements IBlockchainService {

    private static final Logger log = Logger.getLogger(BlockchainService.class);

    private static final Pattern HASH_PATTERN = Pattern.compile("^0x[0-9a-fA-F]{64}$");
    private static final Pattern ADDRESS_PATTERN = Pattern.compile("^0x[0-9a-fA-F]{40}$");

    private final IQueryProvider<Block> blockProvider;
    private final IQueryProvider<Transaction> transactionProvider;
    private final IQueryProvider<Address> addressProvider;
    private final IQueryProvider<Token> tokenProvider;
    private final IQueryProvider<TokenTransfer> tokenTransferProvider;
    private final IQueryProvider<LogEvent> logProvider;
    private final IQueryProvider<Anomaly> anomalyProvider;
    private final IQueryProvider<Reorganization> reorganizationProvider;
    private final IndexerStateStore stateStore;
    private final IndexerService indexer;
    private final IEthereumRpcClient rpcClient;
    private final EthereumConfig config;
    private final AnomalyDetector anomalyDetector;

    /**
     * Создаёт экземпляр класса BlockchainService с заданными значениями полей.
     *
     * @param blockProvider провайдер блоков
     * @param transactionProvider провайдер транзакций
     * @param addressProvider провайдер адресов
     * @param tokenProvider провайдер токенов
     * @param tokenTransferProvider провайдер переводов токенов
     * @param logProvider провайдер логов
     * @param anomalyProvider провайдер аномалий
     * @param reorganizationProvider провайдер реорганизаций
     * @param stateStore хранилище состояния индексатора
     * @param indexer сервис индексации
     * @param rpcClient клиент Ethereum JSON-RPC
     * @param config конфигурация
     */
    public BlockchainService(IQueryProvider<Block> blockProvider,
                             IQueryProvider<Transaction> transactionProvider,
                             IQueryProvider<Address> addressProvider,
                             IQueryProvider<Token> tokenProvider,
                             IQueryProvider<TokenTransfer> tokenTransferProvider,
                             IQueryProvider<LogEvent> logProvider,
                             IQueryProvider<Anomaly> anomalyProvider,
                             IQueryProvider<Reorganization> reorganizationProvider,
                             IndexerStateStore stateStore,
                             IndexerService indexer,
                             IEthereumRpcClient rpcClient,
                             EthereumConfig config) {
        this.blockProvider = require("Block provider", blockProvider);
        this.transactionProvider = require("Transaction provider", transactionProvider);
        this.addressProvider = require("Address provider", addressProvider);
        this.tokenProvider = require("Token provider", tokenProvider);
        this.tokenTransferProvider = require("Token transfer provider", tokenTransferProvider);
        this.logProvider = require("Log provider", logProvider);
        this.anomalyProvider = require("Anomaly provider", anomalyProvider);
        this.reorganizationProvider = require("Reorganization provider", reorganizationProvider);
        this.stateStore = require("Indexer state store", stateStore);
        this.indexer = require("Indexer service", indexer);
        this.rpcClient = require("Ethereum rpc client", rpcClient);
        this.config = require("Ethereum config", config);
        this.anomalyDetector = new AnomalyDetector(transactionProvider, anomalyProvider, config);
        log.debug("BlockchainService[1]: created.");
    }

    /**
     * Создаёт сервисный слой аналитики с провайдерами БД по настройкам по умолчанию.
     *
     * @param ethConfig конфигурация Ethereum JSON-RPC и индексатора
     * @return созданный сервисный слой.
     */
    public static BlockchainService create(EthereumConfig ethConfig) {
        return create(ethConfig, DatabaseConfig.load());
    }

    /**
     * Создаёт сервисный слой аналитики с провайдерами БД, индексатором и RPC-клиентом.
     *
     * @param ethConfig конфигурация Ethereum JSON-RPC и индексатора
     * @param dbConfig конфигурация подключения к реляционной БД
     * @return созданный сервисный слой.
     */
    public static BlockchainService create(EthereumConfig ethConfig, DatabaseConfig dbConfig) {
        if (ethConfig == null) {
            log.error("create[1]: error - ethereum config cannot be null.");
            throw new IllegalArgumentException("Ethereum config cannot be null");
        }
        if (dbConfig == null) {
            log.error("create[2]: error - database config cannot be null.");
            throw new IllegalArgumentException("Database config cannot be null");
        }
        IQueryProvider<Block> blockProvider = DatabaseProviderFactory.createQuery(dbConfig, Block.class);
        IQueryProvider<Transaction> transactionProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Transaction.class);
        IQueryProvider<Address> addressProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Address.class);
        IQueryProvider<Token> tokenProvider = DatabaseProviderFactory.createQuery(dbConfig, Token.class);
        IQueryProvider<TokenTransfer> tokenTransferProvider =
                DatabaseProviderFactory.createQuery(dbConfig, TokenTransfer.class);
        IQueryProvider<LogEvent> logProvider =
                DatabaseProviderFactory.createQuery(dbConfig, LogEvent.class);
        IQueryProvider<Anomaly> anomalyProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Anomaly.class);
        IQueryProvider<Reorganization> reorganizationProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Reorganization.class);
        IQueryProvider<IndexerStatus> indexerStatusProvider =
                DatabaseProviderFactory.createQuery(dbConfig, IndexerStatus.class);

        blockProvider.initDataSource();
        transactionProvider.initDataSource();
        addressProvider.initDataSource();
        tokenProvider.initDataSource();
        tokenTransferProvider.initDataSource();
        logProvider.initDataSource();
        anomalyProvider.initDataSource();
        reorganizationProvider.initDataSource();
        indexerStatusProvider.initDataSource();

        IndexerStateStore stateStore = new IndexerStateStore(indexerStatusProvider);
        stateStore.init();

        IEthereumRpcClient rpcClient = new EthereumRpcClient(ethConfig);
        IndexerService indexer = new IndexerService(rpcClient, new EthereumMapper(),
                blockProvider, transactionProvider, logProvider,
                tokenTransferProvider, reorganizationProvider, stateStore, ethConfig,
                addressProvider, tokenProvider, anomalyProvider);

        log.debug("create[3]: blockchain service created for platform=" + dbConfig.getPlatform());
        return new BlockchainService(blockProvider, transactionProvider, addressProvider,
                tokenProvider, tokenTransferProvider, logProvider, anomalyProvider,
                reorganizationProvider, stateStore, indexer, rpcClient, ethConfig);
    }

    /**
     * Запускает синхронизацию блоков в заданном диапазоне через сервисный слой.
     *
     * @param range диапазон номеров блоков
     * @return результат операции с результатом синхронизации.
     */
    @Override
    public OperationResult<IndexingResult> sync(BlockRange range) {
        log.info("sync[1]: range=" + range);
        if (range == null) {
            log.error("sync[2]: error - block range cannot be null.");
            return OperationResult.error("Block range cannot be null");
        }
        try {
            IndexingResult result = indexer.sync(range.getFromBlock(), range.getToBlock());
            if (!result.isSuccess()) {
                log.error("sync[3]: indexing failed: " + result.getMessage());
                return OperationResult.error(result.getMessage());
            }
            detectAnomaliesAfterSync(result);
            log.info("sync[4]: " + result);
            return OperationResult.success(result, result.getMessage());
        } catch (RuntimeException ex) {
            log.error("sync[5]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot sync blocks: " + ex.getMessage());
        }
    }

    /**
     * Синхронизирует блоки начиная с последнего обработанного до текущей вершины цепи.
     *
     * @return результат синхронизации.
     */
    @Override
    public OperationResult<IndexingResult> syncFromLast() {
        log.info("syncFromLast[1]: started.");
        try {
            IndexingResult result = indexer.syncFromLast();
            if (!result.isSuccess()) {
                log.error("syncFromLast[2]: indexing failed: " + result.getMessage());
                return OperationResult.error(result.getMessage());
            }
            detectAnomaliesAfterSync(result);
            log.info("syncFromLast[3]: " + result);
            return OperationResult.success(result, result.getMessage());
        } catch (RuntimeException ex) {
            log.error("syncFromLast[4]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot sync from last block: " + ex.getMessage());
        }
    }

    /**
     * Запускает фоновую индексацию через сервисный слой.
     *
     * @return результат операции с признаком успешного запуска.
     */
    @Override
    public OperationResult<Boolean> startIndexing() {
        log.info("startIndexing[1]: started.");
        try {
            boolean started = indexer.start();
            String message = started ? "Indexing started" : "Indexing is already running";
            log.info("startIndexing[2]: " + message);
            return OperationResult.success(started, message);
        } catch (RuntimeException ex) {
            log.error("startIndexing[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot start indexing: " + ex.getMessage());
        }
    }

    /**
     * Останавливает фоновую индексацию через сервисный слой.
     *
     * @return результат операции с признаком успешной остановки.
     */
    @Override
    public OperationResult<Boolean> stopIndexing() {
        log.info("stopIndexing[1]: started.");
        try {
            boolean wasRunning = indexer.isRunning();
            indexer.stop();
            String message = wasRunning ? "Indexing stopped" : "Indexing was not running";
            log.info("stopIndexing[2]: " + message);
            return OperationResult.success(wasRunning, message);
        } catch (RuntimeException ex) {
            log.error("stopIndexing[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot stop indexing: " + ex.getMessage());
        }
    }

    /**
     * Возвращает текущее состояние индексатора из базы данных.
     *
     * @return результат операции с состоянием индексатора или ошибкой.
     */
    @Override
    public OperationResult<IndexerStatus> getIndexerStatus() {
        log.info("getIndexerStatus[1]: started.");
        try {
            Optional<IndexerStatus> status = stateStore.load();
            if (!status.isPresent()) {
                log.info("getIndexerStatus[2]: status not found.");
                return OperationResult.notFound("Indexer status not found");
            }
            return OperationResult.success(status.get(), "Indexer status found");
        } catch (RuntimeException ex) {
            log.error("getIndexerStatus[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot read indexer status: " + ex.getMessage());
        }
    }

    /**
     * Рассчитывает скорость индексации и оценку оставшегося времени за период.
     *
     * @param range временной диапазон анализа
     * @return результат операции с метриками скорости.
     */
    @Override
    public OperationResult<IndexerSpeed> getIndexerSpeed(TimeRange range) {
        log.info("getIndexerSpeed[1]: range=" + range);
        if (range == null) {
            log.error("getIndexerSpeed[2]: error - time range cannot be null.");
            return OperationResult.error("Time range cannot be null");
        }
        try {
            LocalDateTime from = range.getFrom();
            LocalDateTime to = range.getTo();
            List<Block> blocks = blockProvider.findBetween("createdDate", from, to);
            List<Transaction> transactions =
                    transactionProvider.findBetween("createdDate", from, to);
            List<TokenTransfer> transfers =
                    tokenTransferProvider.findBetween("createdDate", from, to);
            long elapsedMillis = Duration.between(from, to).toMillis();
            if (elapsedMillis <= 0) {
                throw new IllegalArgumentException("Time range duration must be positive");
            }
            double blocksPerSecond = blocks.size() * 1000.0 / elapsedMillis;
            long chainHead = rpcClient.getBlockNumber();
            if (chainHead < 0) {
                throw new RpcException("Chain head cannot be negative: " + chainHead);
            }
            long lastProcessedBlock = resolveLastProcessedBlock();
            long blocksRemaining = Math.max(0L, chainHead - lastProcessedBlock);
            long estimatedRemainingSeconds;
            if (blocksRemaining == 0) {
                estimatedRemainingSeconds = 0L;
            } else if (blocksPerSecond > 0) {
                estimatedRemainingSeconds = Math.round(blocksRemaining / blocksPerSecond);
            } else {
                estimatedRemainingSeconds = -1L;
            }
            IndexerSpeed speed = new IndexerSpeed(blocks.size(), transactions.size(),
                    transfers.size(), elapsedMillis, blocksPerSecond, lastProcessedBlock,
                    chainHead, blocksRemaining, estimatedRemainingSeconds);
            log.info("getIndexerSpeed[3]: " + speed);
            return OperationResult.success(speed, "Indexer speed calculated");
        } catch (RuntimeException ex) {
            log.error("getIndexerSpeed[4]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot calculate indexer speed: " + ex.getMessage());
        }
    }

    /**
     * Находит блок по номеру в базе данных.
     *
     * @param blockNumber номер блока
     * @return результат операции с найденным блоком.
     */
    @Override
    public OperationResult<Block> getBlock(long blockNumber) {
        log.info("getBlock[1]: blockNumber=" + blockNumber);
        if (blockNumber < 0) {
            log.error("getBlock[2]: error - block number cannot be negative.");
            return OperationResult.error("Block number cannot be negative: " + blockNumber);
        }
        try {
            Optional<Block> block = blockProvider.findOneBy("blockNumber", blockNumber);
            if (!block.isPresent()) {
                log.info("getBlock[3]: block not found: " + blockNumber);
                return OperationResult.notFound("Block not found: " + blockNumber);
            }
            return OperationResult.success(block.get(), "Block found");
        } catch (RuntimeException ex) {
            log.error("getBlock[4]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot load block " + blockNumber + ": " + ex.getMessage());
        }
    }

    /**
     * Находит блок Ethereum по его хэшу через Ethereum JSON-RPC.
     *
     * @param blockHash хэш блока
     * @return результат операции с найденным блоком или сообщением об ошибке.
     */
    @Override
    public OperationResult<Block> findBlockByHash(String blockHash) {
        log.info("findBlockByHash[1]: blockHash=" + blockHash);
        try {
            String normalized = normalizeHash(blockHash, "Block hash");
            Optional<Block> block = blockProvider.findOneBy("blockHash", normalized);
            if (!block.isPresent()) {
                log.info("findBlockByHash[2]: block not found: " + normalized);
                return OperationResult.notFound("Block not found for hash: " + normalized);
            }
            return OperationResult.success(block.get(), "Block found");
        } catch (RuntimeException ex) {
            log.error("findBlockByHash[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error(ex.getMessage());
        }
    }

    /**
     * Находит транзакцию по хэшу в базе данных.
     *
     * @param txHash хэш транзакции
     * @return результат операции с найденной транзакцией.
     */
    @Override
    public OperationResult<Transaction> getTransaction(String txHash) {
        log.info("getTransaction[1]: txHash=" + txHash);
        try {
            String normalized = normalizeHash(txHash, "Transaction hash");
            Optional<Transaction> transaction =
                    transactionProvider.findOneBy("txHash", normalized);
            if (!transaction.isPresent()) {
                log.info("getTransaction[2]: transaction not found: " + normalized);
                return OperationResult.notFound("Transaction not found: " + normalized);
            }
            return OperationResult.success(transaction.get(), "Transaction found");
        } catch (RuntimeException ex) {
            log.error("getTransaction[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error(ex.getMessage());
        }
    }

    /**
     * Находит все транзакции, в которых участвует адрес как отправитель или получатель.
     *
     * @param address адрес Ethereum
     * @return результат операции со списком транзакций.
     */
    @Override
    public OperationResult<List<Transaction>> getTransactionsByAddress(String address) {
        log.info("getTransactionsByAddress[1]: address=" + address);
        try {
            String normalized = normalizeAddress(address);
            List<Transaction> outgoing = transactionProvider.findBy("fromAddress", normalized);
            List<Transaction> incoming = transactionProvider.findBy("toAddress", normalized);
            Map<String, Transaction> unique = new LinkedHashMap<>();
            for (Transaction transaction : outgoing) {
                unique.putIfAbsent(transactionKey(transaction), transaction);
            }
            for (Transaction transaction : incoming) {
                unique.putIfAbsent(transactionKey(transaction), transaction);
            }
            List<Transaction> result = new ArrayList<>(unique.values());
            result.sort(Comparator
                    .comparing(Transaction::getBlockNumber,
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Transaction::getTxHash,
                            Comparator.nullsLast(Comparator.naturalOrder())));
            log.info("getTransactionsByAddress[2]: found=" + result.size());
            return OperationResult.success(result, "Transactions loaded");
        } catch (RuntimeException ex) {
            log.error("getTransactionsByAddress[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error(ex.getMessage());
        }
    }

    /**
     * Формирует сводную аналитику по адресу: баланс, число транзакций и переводов токенов.
     *
     * @param address адрес Ethereum
     * @return результат операции со сводкой адреса.
     */
    @Override
    public OperationResult<AddressSummary> getAddressSummary(String address) {
        log.info("getAddressSummary[1]: address=" + address);
        try {
            String normalized = normalizeAddress(address);
            List<Transaction> outgoing = transactionProvider.findBy("fromAddress", normalized);
            List<Transaction> incoming = transactionProvider.findBy("toAddress", normalized);
            List<TokenTransfer> transfers = loadTokenTransfers(normalized);
            Optional<Address> storedAddress = addressProvider.findOneBy("address", normalized);
            if (outgoing.isEmpty() && incoming.isEmpty()
                    && transfers.isEmpty() && !storedAddress.isPresent()) {
                log.info("getAddressSummary[2]: address not found: " + normalized);
                return OperationResult.notFound("Address not found: " + normalized);
            }

            Set<String> transactionKeys = new HashSet<>();
            BigDecimal totalSent = BigDecimal.ZERO;
            BigDecimal totalReceived = BigDecimal.ZERO;
            LocalDateTime firstSeen = storedAddress
                    .map(Address::getFirstSeen).orElse(null);
            LocalDateTime lastActive = storedAddress
                    .map(Address::getLastActive).orElse(null);

            for (Transaction transaction : outgoing) {
                transactionKeys.add(transactionKey(transaction));
                if (transaction.getValue() != null) {
                    totalSent = totalSent.add(transaction.getValue());
                }
                firstSeen = minDateTime(firstSeen, transaction.getTimestamp());
                lastActive = maxDateTime(lastActive, transaction.getTimestamp());
            }
            for (Transaction transaction : incoming) {
                transactionKeys.add(transactionKey(transaction));
                if (transaction.getValue() != null) {
                    totalReceived = totalReceived.add(transaction.getValue());
                }
                firstSeen = minDateTime(firstSeen, transaction.getTimestamp());
                lastActive = maxDateTime(lastActive, transaction.getTimestamp());
            }
            for (TokenTransfer transfer : transfers) {
                if (transfer.getTxHash() == null) {
                    continue;
                }
                Optional<Transaction> transferTransaction =
                        transactionProvider.findOneBy("txHash", transfer.getTxHash());
                if (transferTransaction.isPresent()) {
                    LocalDateTime timestamp = transferTransaction.get().getTimestamp();
                    firstSeen = minDateTime(firstSeen, timestamp);
                    lastActive = maxDateTime(lastActive, timestamp);
                }
            }

            boolean contract = storedAddress
                    .map(Address::isContract)
                    .map(Boolean::booleanValue)
                    .orElse(false)
                    || tokenTransferProvider.existsBy("contractAddress", normalized);
            AddressSummary summary = new AddressSummary(normalized, transactionKeys.size(),
                    outgoing.size(), incoming.size(), totalSent, totalReceived,
                    totalReceived.subtract(totalSent), transfers.size(), contract,
                    firstSeen, lastActive);
            log.info("getAddressSummary[3]: " + summary);
            return OperationResult.success(summary, "Address summary calculated");
        } catch (RuntimeException ex) {
            log.error("getAddressSummary[4]: error - " + ex.getMessage(), ex);
            return OperationResult.error(ex.getMessage());
        }
    }

    /**
     * Возвращает наиболее активные адреса, упорядоченные по числу транзакций.
     *
     * @param limit максимальное количество адресов
     * @return результат операции со списком сводок адресов.
     */
    @Override
    public OperationResult<List<AddressSummary>> getTopAddresses(int limit) {
        log.info("getTopAddresses[1]: limit=" + limit);
        if (limit <= 0) {
            log.error("getTopAddresses[2]: error - limit must be positive.");
            return OperationResult.error("Limit must be positive: " + limit);
        }
        try {
            List<Transaction> transactions = transactionProvider.findAll();
            List<TokenTransfer> transfers = tokenTransferProvider.findAll();
            Map<String, Address> storedAddresses = new HashMap<>();
            for (Address address : addressProvider.findAll()) {
                if (address.getAddress() != null) {
                    storedAddresses.put(address.getAddress(), address);
                }
            }

            Map<String, AddressStats> statsByAddress = new HashMap<>();
            Set<String> contractAddresses = new HashSet<>();
            for (Transaction transaction : transactions) {
                String key = transactionKey(transaction);
                if (transaction.getFromAddress() != null) {
                    AddressStats stats = statsByAddress.computeIfAbsent(
                            transaction.getFromAddress(), AddressStats::new);
                    stats.transactionKeys.add(key);
                    stats.sentCount++;
                    stats.totalSent = stats.totalSent.add(
                            transaction.getValue() == null ? BigDecimal.ZERO : transaction.getValue());
                    stats.updateTimes(transaction.getTimestamp());
                }
                if (transaction.getToAddress() != null) {
                    AddressStats stats = statsByAddress.computeIfAbsent(
                            transaction.getToAddress(), AddressStats::new);
                    stats.transactionKeys.add(key);
                    stats.receivedCount++;
                    stats.totalReceived = stats.totalReceived.add(
                            transaction.getValue() == null ? BigDecimal.ZERO : transaction.getValue());
                    stats.updateTimes(transaction.getTimestamp());
                }
            }
            for (TokenTransfer transfer : transfers) {
                String key = transferKey(transfer);
                addTransfer(statsByAddress, transfer.getFromAddress(), key);
                addTransfer(statsByAddress, transfer.getToAddress(), key);
                addTransfer(statsByAddress, transfer.getContractAddress(), key);
                if (transfer.getContractAddress() != null) {
                    contractAddresses.add(transfer.getContractAddress());
                }
            }

            List<AddressSummary> summaries = new ArrayList<>();
            for (AddressStats stats : statsByAddress.values()) {
                Address stored = storedAddresses.get(stats.address);
                LocalDateTime firstSeen = stats.firstSeen;
                LocalDateTime lastActive = stats.lastActive;
                if (stored != null) {
                    firstSeen = minDateTime(firstSeen, stored.getFirstSeen());
                    lastActive = maxDateTime(lastActive, stored.getLastActive());
                }
                boolean contract = (stored != null && Boolean.TRUE.equals(stored.isContract()))
                        || contractAddresses.contains(stats.address);
                summaries.add(new AddressSummary(stats.address, stats.transactionKeys.size(),
                        stats.sentCount, stats.receivedCount, stats.totalSent, stats.totalReceived,
                        stats.totalReceived.subtract(stats.totalSent), stats.transferKeys.size(),
                        contract, firstSeen, lastActive));
            }
            summaries.sort(Comparator
                    .comparingLong(AddressSummary::getTransactionCount).reversed()
                    .thenComparing(summary -> summary.getTotalSent().add(summary.getTotalReceived()),
                            Comparator.reverseOrder())
                    .thenComparing(AddressSummary::getAddress));
            if (summaries.size() > limit) {
                summaries = new ArrayList<>(summaries.subList(0, limit));
            }
            log.info("getTopAddresses[3]: returned=" + summaries.size());
            return OperationResult.success(summaries, "Top addresses loaded");
        } catch (RuntimeException ex) {
            log.error("getTopAddresses[4]: error - " + ex.getMessage(), ex);
            return OperationResult.error(ex.getMessage());
        }
    }

    /**
     * Возвращает все сохранённые токены.
     *
     * @return результат операции со списком токенов.
     */
    @Override
    public OperationResult<List<Token>> getTokens() {
        log.info("getTokens[1]: started.");
        try {
            List<Token> tokens = tokenProvider.findAll();
            return OperationResult.success(tokens, "Tokens loaded");
        } catch (RuntimeException ex) {
            log.error("getTokens[2]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot load tokens: " + ex.getMessage());
        }
    }

    /**
     * Возвращает переводы токенов, связанные с адресом.
     *
     * @param address адрес Ethereum
     * @return результат операции со списком переводов токенов.
     */
    @Override
    public OperationResult<List<TokenTransfer>> getTokenTransfers(String address) {
        log.info("getTokenTransfers[1]: address=" + address);
        try {
            String normalized = normalizeAddress(address);
            List<TokenTransfer> result = loadTokenTransfers(normalized);
            log.info("getTokenTransfers[2]: found=" + result.size());
            return OperationResult.success(result, "Token transfers loaded");
        } catch (RuntimeException ex) {
            log.error("getTokenTransfers[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error(ex.getMessage());
        }
    }

    /**
     * Возвращает события журнала, эмитированные указанным контрактом.
     *
     * @param contractAddress адрес контракта
     * @return результат операции со списком событий журнала.
     */
    @Override
    public OperationResult<List<LogEvent>> getLogsByContract(String contractAddress) {
        log.info("getLogsByContract[1]: contractAddress=" + contractAddress);
        try {
            String normalized = normalizeAddress(contractAddress);
            List<LogEvent> logs = logProvider.findBy("contractAddress", normalized);
            return OperationResult.success(logs, "Logs loaded");
        } catch (RuntimeException ex) {
            log.error("getLogsByContract[2]: error - " + ex.getMessage(), ex);
            return OperationResult.error(ex.getMessage());
        }
    }

    /**
     * Возвращает все обнаруженные аномалии.
     *
     * @return результат операции со списком аномалий.
     */
    @Override
    public OperationResult<List<Anomaly>> getAnomalies() {
        log.info("getAnomalies[1]: started.");
        try {
            List<Anomaly> anomalies = anomalyProvider.findAll();
            return OperationResult.success(anomalies, "Anomalies loaded");
        } catch (RuntimeException ex) {
            log.error("getAnomalies[2]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot load anomalies: " + ex.getMessage());
        }
    }

    /**
     * Запускает анализ аномалий по сохранённым транзакциям и сохраняет новые или изменённые аномалии.
     *
     * @return результат операции со списком сохранённых и обновлённых аномалий.
     */
    @Override
    public OperationResult<List<Anomaly>> detectAnomalies() {
        log.info("detectAnomalies[1]: started.");
        try {
            OperationResult<List<Anomaly>> result = anomalyDetector.detectAndSave();
            if (!result.isSuccess()) {
                log.error("detectAnomalies[2]: error - " + result.getMessage());
                return result;
            }
            log.info("detectAnomalies[3]: " + result.getMessage());
            return result;
        } catch (RuntimeException ex) {
            log.error("detectAnomalies[4]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot detect anomalies: " + ex.getMessage());
        }
    }

    private void detectAnomaliesAfterSync(IndexingResult result) {
        try {
            OperationResult<List<Anomaly>> detection = anomalyDetector.detectAndSave();
            if (detection.isSuccess()) {
                log.info("detectAnomaliesAfterSync[1]: " + detection.getMessage()
                        + " after sync of " + result.getBlocksProcessed() + " blocks");
            } else {
                log.warn("detectAnomaliesAfterSync[2]: detection failed after sync: "
                        + detection.getMessage());
            }
        } catch (RuntimeException ex) {
            log.warn("detectAnomaliesAfterSync[3]: detection failed after sync: " + ex.getMessage(), ex);
        }
    }

    /**
     * Возвращает все зафиксированные реорганизации цепи.
     *
     * @return результат операции со списком реорганизаций.
     */
    @Override
    public OperationResult<List<Reorganization>> getReorganizations() {
        log.info("getReorganizations[1]: started.");
        try {
            List<Reorganization> reorganizations = reorganizationProvider.findAll();
            return OperationResult.success(reorganizations, "Reorganizations loaded");
        } catch (RuntimeException ex) {
            log.error("getReorganizations[2]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot load reorganizations: " + ex.getMessage());
        }
    }

    /**
     * Закрывает индексатор и провайдеры данных сервисного слоя.
     */
    @Override
    public void close() {
        log.debug("close[1]: closing blockchain service.");
        try {
            indexer.close();
        } catch (RuntimeException ex) {
            log.error("close[2]: error closing indexer: " + ex.getMessage(), ex);
        }
        closeQuietly(blockProvider);
        closeQuietly(transactionProvider);
        closeQuietly(addressProvider);
        closeQuietly(tokenProvider);
        closeQuietly(tokenTransferProvider);
        closeQuietly(logProvider);
        closeQuietly(anomalyProvider);
        closeQuietly(reorganizationProvider);
        closeQuietly(stateStore);
    }

    private long resolveLastProcessedBlock() {
        Optional<IndexerStatus> status = stateStore.load();
        if (status.isPresent() && status.get().getLastProcessedBlock() != null) {
            return status.get().getLastProcessedBlock();
        }
        Optional<Object> max = blockProvider.max("blockNumber");
        if (max.isPresent() && max.get() instanceof Number) {
            return ((Number) max.get()).longValue();
        }
        return -1L;
    }

    private List<TokenTransfer> loadTokenTransfers(String address) {
        Map<String, TokenTransfer> unique = new LinkedHashMap<>();
        for (List<TokenTransfer> transfers : java.util.Arrays.asList(
                tokenTransferProvider.findBy("fromAddress", address),
                tokenTransferProvider.findBy("toAddress", address),
                tokenTransferProvider.findBy("contractAddress", address))) {
            for (TokenTransfer transfer : transfers) {
                unique.putIfAbsent(transferKey(transfer), transfer);
            }
        }
        List<TokenTransfer> result = new ArrayList<>(unique.values());
        result.sort(Comparator.comparing(TokenTransfer::getId,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return result;
    }

    private void addTransfer(Map<String, AddressStats> statsByAddress,
                             String address, String key) {
        if (address == null) {
            return;
        }
        AddressStats stats = statsByAddress.computeIfAbsent(address, AddressStats::new);
        stats.transferKeys.add(key);
    }

    private String normalizeHash(String value, String label) {
        String normalized = normalizeValue(value, label);
        if (!HASH_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Invalid " + label.toLowerCase() + ": expected 0x followed by 64 hex characters");
        }
        return normalized;
    }

    private String normalizeAddress(String value) {
        String normalized = normalizeValue(value, "Address");
        if (!ADDRESS_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Invalid address: expected 0x followed by 40 hex characters");
        }
        return normalized;
    }

    private String normalizeValue(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " cannot be null or empty");
        }
        return value.trim();
    }

    private String transactionKey(Transaction transaction) {
        if (transaction.getId() != null) {
            return "id:" + transaction.getId();
        }
        if (transaction.getTxHash() != null) {
            return "hash:" + transaction.getTxHash();
        }
        return "object:" + System.identityHashCode(transaction);
    }

    private String transferKey(TokenTransfer transfer) {
        if (transfer.getId() != null) {
            return "id:" + transfer.getId();
        }
        return "tx:" + transfer.getTxHash() + "|contract:" + transfer.getContractAddress()
                + "|from:" + transfer.getFromAddress() + "|to:" + transfer.getToAddress()
                + "|amount:" + transfer.getAmount() + "|object:" + System.identityHashCode(transfer);
    }

    private LocalDateTime minDateTime(LocalDateTime current, LocalDateTime candidate) {
        if (candidate == null) {
            return current;
        }
        if (current == null || candidate.isBefore(current)) {
            return candidate;
        }
        return current;
    }

    private LocalDateTime maxDateTime(LocalDateTime current, LocalDateTime candidate) {
        if (candidate == null) {
            return current;
        }
        if (current == null || candidate.isAfter(current)) {
            return candidate;
        }
        return current;
    }

    private void closeQuietly(AutoCloseable closeable) {
        try {
            closeable.close();
        } catch (Exception ex) {
            log.error("closeQuietly[1]: error - " + ex.getMessage(), ex);
        }
    }

    private static <V> V require(String name, V value) {
        if (value == null) {
            log.error("require[1]: error - " + name + " cannot be null.");
            throw new IllegalArgumentException(name + " cannot be null");
        }
        return value;
    }

    /**
     * Накопитель статистики активности адреса при построении рейтинга.
     */
    private static class AddressStats {
        private final String address;
        private final Set<String> transactionKeys = new HashSet<>();
        private final Set<String> transferKeys = new HashSet<>();
        private long sentCount;
        private long receivedCount;
        private BigDecimal totalSent = BigDecimal.ZERO;
        private BigDecimal totalReceived = BigDecimal.ZERO;
        private LocalDateTime firstSeen;
        private LocalDateTime lastActive;

        private AddressStats(String address) {
            this.address = address;
        }

        private void updateTimes(LocalDateTime timestamp) {
            if (timestamp == null) {
                return;
            }
            if (firstSeen == null || timestamp.isBefore(firstSeen)) {
                firstSeen = timestamp;
            }
            if (lastActive == null || timestamp.isAfter(lastActive)) {
                lastActive = timestamp;
            }
        }
    }
}
