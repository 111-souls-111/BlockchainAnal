package ru.sfedu.blockchain.indexer;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Reorganization;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.IndexerState;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DatabaseProviderFactory;
import ru.sfedu.blockchain.db.IQueryProvider;
import ru.sfedu.blockchain.eth.EthereumConfig;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.EthereumRpcClient;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.eth.RpcException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Сервис синхронизации блоков Ethereum с обработкой реорганизаций.
 */
public class IndexerService implements AutoCloseable {

    private static final Logger log = Logger.getLogger(IndexerService.class);

    private static final int MAX_REORGANIZATIONS_PER_SYNC = 1000;

    private final IEthereumRpcClient rpcClient;
    private final EthereumMapper mapper;
    private final IQueryProvider<Block> blockProvider;
    private final IQueryProvider<Transaction> transactionProvider;
    private final IQueryProvider<LogEvent> logProvider;
    private final IQueryProvider<TokenTransfer> tokenTransferProvider;
    private final IQueryProvider<Reorganization> reorganizationProvider;
    private final IQueryProvider<Address> addressProvider;
    private final IQueryProvider<Token> tokenProvider;
    private final IQueryProvider<Anomaly> anomalyProvider;
    private final IndexerStateStore stateStore;
    private final EthereumConfig config;

    private final Object lifecycleLock = new Object();
    private volatile boolean running;
    private volatile Thread worker;
    private volatile boolean chainIdVerified;

    /**
     * Создаёт экземпляр класса IndexerService с заданными значениями полей.
     *
     * @param rpcClient клиент Ethereum JSON-RPC
     * @param mapper маппер Ethereum
     * @param blockProvider провайдер блоков
     * @param transactionProvider провайдер транзакций
     * @param logProvider провайдер логов
     * @param tokenTransferProvider провайдер переводов токенов
     * @param reorganizationProvider провайдер реорганизаций
     * @param stateStore хранилище состояния индексатора
     * @param config конфигурация
     */
    public IndexerService(IEthereumRpcClient rpcClient,
                          EthereumMapper mapper,
                          IQueryProvider<Block> blockProvider,
                          IQueryProvider<Transaction> transactionProvider,
                          IQueryProvider<LogEvent> logProvider,
                          IQueryProvider<TokenTransfer> tokenTransferProvider,
                          IQueryProvider<Reorganization> reorganizationProvider,
                          IndexerStateStore stateStore,
                          EthereumConfig config) {
        this(rpcClient, mapper, blockProvider, transactionProvider, logProvider,
                tokenTransferProvider, reorganizationProvider, stateStore, config,
                null, null, null);
    }

    /**
     * Создаёт экземпляр класса IndexerService с сохранением адресов, токенов и очисткой аномалий.
     *
     * @param rpcClient клиент Ethereum JSON-RPC
     * @param mapper маппер Ethereum
     * @param blockProvider провайдер блоков
     * @param transactionProvider провайдер транзакций
     * @param logProvider провайдер логов
     * @param tokenTransferProvider провайдер переводов токенов
     * @param reorganizationProvider провайдер реорганизаций
     * @param stateStore хранилище состояния индексатора
     * @param config конфигурация
     * @param addressProvider провайдер адресов или null, если адреса не сохраняются
     * @param tokenProvider провайдер токенов или null, если токены не сохраняются
     * @param anomalyProvider провайдер аномалий или null, если аномалии не очищаются
     */
    public IndexerService(IEthereumRpcClient rpcClient,
                          EthereumMapper mapper,
                          IQueryProvider<Block> blockProvider,
                          IQueryProvider<Transaction> transactionProvider,
                          IQueryProvider<LogEvent> logProvider,
                          IQueryProvider<TokenTransfer> tokenTransferProvider,
                          IQueryProvider<Reorganization> reorganizationProvider,
                          IndexerStateStore stateStore,
                          EthereumConfig config,
                          IQueryProvider<Address> addressProvider,
                          IQueryProvider<Token> tokenProvider,
                          IQueryProvider<Anomaly> anomalyProvider) {
        this.rpcClient = require("Ethereum rpc client", rpcClient);
        this.mapper = require("Ethereum mapper", mapper);
        this.blockProvider = require("Block provider", blockProvider);
        this.transactionProvider = require("Transaction provider", transactionProvider);
        this.logProvider = require("Log provider", logProvider);
        this.tokenTransferProvider = require("Token transfer provider", tokenTransferProvider);
        this.reorganizationProvider = require("Reorganization provider", reorganizationProvider);
        this.stateStore = require("Indexer state store", stateStore);
        this.config = require("Ethereum config", config);
        this.addressProvider = addressProvider;
        this.tokenProvider = tokenProvider;
        this.anomalyProvider = anomalyProvider;
        log.debug("IndexerService[1]: created.");
    }

    /**
     * Создаёт сервис индексации с провайдерами БД по настройкам по умолчанию.
     *
     * @param ethConfig конфигурация Ethereum JSON-RPC и индексатора
     * @return созданный сервис индексации.
     */
    public static IndexerService create(EthereumConfig ethConfig) {
        return create(ethConfig, DatabaseConfig.load());
    }

    /**
     * Создаёт сервис индексации с провайдерами указанной БД и HTTP-клиентом RPC.
     *
     * @param ethConfig конфигурация Ethereum JSON-RPC и индексатора
     * @param dbConfig конфигурация подключения к реляционной БД
     * @return созданный сервис индексации.
     */
    public static IndexerService create(EthereumConfig ethConfig, DatabaseConfig dbConfig) {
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
        IQueryProvider<LogEvent> logProvider = DatabaseProviderFactory.createQuery(dbConfig, LogEvent.class);
        IQueryProvider<TokenTransfer> tokenTransferProvider =
                DatabaseProviderFactory.createQuery(dbConfig, TokenTransfer.class);
        IQueryProvider<Reorganization> reorganizationProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Reorganization.class);
        IQueryProvider<Address> addressProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Address.class);
        IQueryProvider<Token> tokenProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Token.class);
        IQueryProvider<Anomaly> anomalyProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Anomaly.class);

        blockProvider.initDataSource();
        transactionProvider.initDataSource();
        logProvider.initDataSource();
        tokenTransferProvider.initDataSource();
        reorganizationProvider.initDataSource();
        addressProvider.initDataSource();
        tokenProvider.initDataSource();
        anomalyProvider.initDataSource();

        IndexerStateStore stateStore = new IndexerStateStore(
                DatabaseProviderFactory.createQuery(dbConfig, IndexerStatus.class));
        stateStore.init();

        IEthereumRpcClient rpcClient = new EthereumRpcClient(ethConfig);
        log.debug("create[3]: indexer created for database platform=" + dbConfig.getPlatform());
        return new IndexerService(rpcClient, new EthereumMapper(), blockProvider,
                transactionProvider, logProvider, tokenTransferProvider,
                reorganizationProvider, stateStore, ethConfig,
                addressProvider, tokenProvider, anomalyProvider);
    }

    /**
     * Синхронизирует с БД блоки Ethereum в заданном диапазоне номеров.
     *
     * @param fromBlock начальный номер блока включительно
     * @param toBlock конечный номер блока включительно
     * @return результат синхронизации с количеством обработанных сущностей.
     */
    public synchronized IndexingResult sync(long fromBlock, long toBlock) {
        log.info("sync[1]: fromBlock=" + fromBlock + ", toBlock=" + toBlock);
        if (fromBlock < 0 || toBlock < 0) {
            log.error("sync[2]: error - block numbers cannot be negative.");
            return IndexingResult.failure(fromBlock, toBlock, -1L,
                    "Block numbers cannot be negative");
        }
        long currentLast;
        try {
            currentLast = stateStore.lastProcessedBlock(-1L);
        } catch (RuntimeException ex) {
            log.error("sync[3]: error - cannot read indexer state: " + ex.getMessage(), ex);
            return IndexingResult.failure(fromBlock, toBlock, -1L,
                    "Cannot read indexer state: " + ex.getMessage());
        }
        if (fromBlock > toBlock) {
            log.info("sync[4]: block range is empty.");
            return IndexingResult.empty(fromBlock, toBlock, currentLast, "Block range is empty");
        }
        try {
            verifyChainId();
        } catch (RuntimeException ex) {
            log.error("sync[5]: error - " + ex.getMessage(), ex);
            return IndexingResult.failure(fromBlock, toBlock, currentLast, ex.getMessage());
        }
        SyncAccumulator accumulator = new SyncAccumulator(currentLast);
        return processRange(fromBlock, toBlock, accumulator, -1L);
    }

    /**
     * Синхронизирует блоки начиная с последнего обработанного до текущей вершины цепи.
     *
     * @return результат синхронизации.
     */
    public synchronized IndexingResult syncFromLast() {
        log.info("syncFromLast[1]: started.");
        SyncAccumulator accumulator = new SyncAccumulator(-1L);
        try {
            accumulator = new SyncAccumulator(stateStore.lastProcessedBlock(-1L));
            verifyChainId();
            long chainHead = withRetry("eth_blockNumber", () -> rpcClient.getBlockNumber());
            if (chainHead < 0) {
                throw new RpcException("Latest block number cannot be negative: " + chainHead);
            }
            if (accumulator.lastProcessedBlock >= 0) {
                Optional<Block> storedTip =
                        blockProvider.findOneBy("blockNumber", accumulator.lastProcessedBlock);
                if (storedTip.isPresent()) {
                    Optional<JsonNode> canonicalTip =
                            fetchBlock(accumulator.lastProcessedBlock, false);
                    if (!canonicalTip.isPresent()) {
                        throw new RpcException("Canonical block not found at height "
                                + accumulator.lastProcessedBlock);
                    }
                    String canonicalHash = mapper.mapBlock(canonicalTip.get()).getBlockHash();
                    if (!Objects.equals(storedTip.get().getBlockHash(), canonicalHash)) {
                        long fork = rollbackToFork(accumulator.lastProcessedBlock, accumulator);
                        accumulator.lastProcessedBlock = fork;
                        saveState(fork, IndexerState.SYNCING);
                    }
                }
            }
            long start = accumulator.lastProcessedBlock >= 0
                    ? accumulator.lastProcessedBlock + 1 : config.getStartBlock();
            if (start > chainHead) {
                saveState(accumulator.lastProcessedBlock, IndexerState.SYNCING);
                log.info("syncFromLast[2]: no new blocks. start=" + start + ", chainHead=" + chainHead);
                return result(true, start, chainHead, accumulator, "No new blocks to sync");
            }
            long batchEnd = Math.min(chainHead,
                    start + Math.max(1, config.getBatchSize()) - 1L);
            log.debug("syncFromLast[5]: batch " + start + ".." + batchEnd
                    + ", chainHead=" + chainHead);
            return processRange(start, batchEnd, accumulator, chainHead);
        } catch (RuntimeException ex) {
            if (isStopRequested()) {
                log.info("syncFromLast[3]: stopped: " + ex.getMessage(), ex);
                long from = accumulator.lastProcessedBlock >= 0
                        ? accumulator.lastProcessedBlock + 1 : config.getStartBlock();
                return result(false, from, -1L, accumulator, "Indexing stopped");
            }
            log.error("syncFromLast[4]: error - " + ex.getMessage(), ex);
            markError(accumulator.lastProcessedBlock);
            long from = accumulator.lastProcessedBlock >= 0
                    ? accumulator.lastProcessedBlock + 1 : config.getStartBlock();
            return result(false, from, -1L, accumulator, "Sync failed: " + ex.getMessage());
        }
    }

    /**
     * Запускает фоновую периодическую индексацию новых блоков.
     *
     * @return true, если индексация была запущена.
     */
    public boolean start() {
        synchronized (lifecycleLock) {
            if (running) {
                log.debug("start[1]: indexer is already running.");
                return false;
            }
            running = true;
            Thread thread = new Thread(this::runLoop, "blockchain-indexer");
            thread.setDaemon(true);
            worker = thread;
            thread.start();
            log.info("start[2]: indexer background thread started.");
            return true;
        }
    }

    /**
     * Останавливает фоновую индексацию.
     */
    public void stop() {
        Thread thread;
        synchronized (lifecycleLock) {
            if (!running && worker == null) {
                log.debug("stop[1]: indexer is not running.");
                return;
            }
            running = false;
            thread = worker;
        }
        if (thread != null && thread != Thread.currentThread()) {
            thread.interrupt();
            try {
                thread.join(5000L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                log.debug("stop[4]: waiting for indexer thread was interrupted", ex);
            }
            if (thread.isAlive()) {
                log.warn("stop[2]: indexer thread did not finish within timeout.");
            }
        }
        log.info("stop[3]: indexer stopped.");
    }

    /**
     * Проверяет признак поля running.
     *
     * @return true, если признак поля running.
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * Останавливает фоновую индексацию и закрывает провайдеры и хранилище состояния.
     */
    @Override
    public void close() {
        stop();
        closeQuietly(stateStore);
        closeQuietly(blockProvider);
        closeQuietly(transactionProvider);
        closeQuietly(logProvider);
        closeQuietly(tokenTransferProvider);
        closeQuietly(reorganizationProvider);
        closeQuietly(addressProvider);
        closeQuietly(tokenProvider);
        closeQuietly(anomalyProvider);
    }

    private void runLoop() {
        try {
            while (running) {
                IndexingResult result = syncFromLast();
                log.debug("runLoop[1]: scheduled sync finished: success=" + result.isSuccess()
                        + ", blocks=" + result.getBlocksProcessed());
                if (!running) {
                    break;
                }
                if (result.isSuccess()
                        && stateStore.state(IndexerState.SYNCING) == IndexerState.LAG) {
                    continue;
                }
                try {
                    Thread.sleep(Math.max(1L, config.getPollIntervalMillis()));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    log.debug("runLoop[2]: indexer sleep was interrupted", ex);
                    break;
                }
            }
        } finally {
            running = false;
            synchronized (lifecycleLock) {
                if (worker == Thread.currentThread()) {
                    worker = null;
                }
            }
        }
    }

    private IndexingResult processRange(long fromBlock, long toBlock, SyncAccumulator accumulator,
                                        long chainHead) {
        long next = fromBlock;
        int reorgEvents = 0;
        while (next <= toBlock) {
            if (isStopRequested()) {
                log.info("processRange[1]: indexing stopped before block " + next);
                return result(false, fromBlock, toBlock, accumulator, "Indexing stopped");
            }
            long current = next;
            try {
                Optional<JsonNode> blockNode = fetchBlock(current, true);
                if (!blockNode.isPresent()) {
                    throw new RpcException("Block not found: " + current);
                }
                Block canonical = mapper.mapBlock(blockNode.get());
                Optional<Block> storedAtHeight = blockProvider.findOneBy("blockNumber", current);
                if (storedAtHeight.isPresent()
                        && Objects.equals(storedAtHeight.get().getBlockHash(), canonical.getBlockHash())) {
                    log.debug("processRange[2]: block already indexed: " + current);
                    if (accumulator.lastProcessedBlock < current) {
                        accumulator.lastProcessedBlock = current;
                        saveState(accumulator.lastProcessedBlock, IndexerState.SYNCING);
                    }
                    next = current + 1;
                    continue;
                }
                if (storedAtHeight.isPresent()) {
                    if (++reorgEvents > MAX_REORGANIZATIONS_PER_SYNC) {
                        throw new RpcException("Too many reorganizations during one sync");
                    }
                    long rollbackFrom = Math.max(current, accumulator.lastProcessedBlock);
                    long fork = rollbackToFork(rollbackFrom, accumulator);
                    accumulator.lastProcessedBlock = fork;
                    saveState(fork, IndexerState.SYNCING);
                    next = fork + 1;
                    continue;
                }
                if (current > 0) {
                    Optional<Block> previous = blockProvider.findOneBy("blockNumber", current - 1);
                    if (previous.isPresent()
                            && !Objects.equals(previous.get().getBlockHash(), canonical.getParentHash())) {
                        if (++reorgEvents > MAX_REORGANIZATIONS_PER_SYNC) {
                            throw new RpcException("Too many reorganizations during one sync");
                        }
                        long rollbackFrom = Math.max(current - 1, accumulator.lastProcessedBlock);
                        long fork = rollbackToFork(rollbackFrom, accumulator);
                        if (fork >= current - 1) {
                            throw new RpcException("Cannot resolve reorganization at block " + current);
                        }
                        accumulator.lastProcessedBlock = fork;
                        saveState(fork, IndexerState.SYNCING);
                        next = fork + 1;
                        continue;
                    }
                }
                processBlock(current, blockNode.get(), accumulator);
                accumulator.lastProcessedBlock = Math.max(accumulator.lastProcessedBlock, current);
                saveState(accumulator.lastProcessedBlock, IndexerState.SYNCING);
                next = current + 1;
            } catch (RuntimeException ex) {
                if (isStopRequested()) {
                    log.info("processRange[3]: interrupted at block " + current, ex);
                    return result(false, fromBlock, toBlock, accumulator, "Indexing stopped");
                }
                log.error("processRange[4]: error at block " + current + ": " + ex.getMessage(), ex);
                markError(accumulator.lastProcessedBlock);
                return result(false, fromBlock, toBlock, accumulator,
                        "Indexing failed at block " + current + ": " + ex.getMessage());
            }
        }
        boolean lagging = chainHead >= 0 && accumulator.lastProcessedBlock < chainHead;
        IndexerState finalState = lagging ? IndexerState.LAG : IndexerState.SYNCING;
        saveState(accumulator.lastProcessedBlock, finalState);
        String message = lagging
                ? "Sync completed (lagging): lastProcessedBlock="
                + accumulator.lastProcessedBlock + ", chainHead=" + chainHead
                : "Sync completed";
        return result(true, fromBlock, toBlock, accumulator, message);
    }

    private void processBlock(long blockNumber, JsonNode blockNode, SyncAccumulator accumulator) {
        Block block = mapper.mapBlock(blockNode);
        List<Transaction> transactions = mapper.mapTransactions(blockNode);
        List<JsonNode> logs = new ArrayList<>();

        if (config.isReceiptsEnabled()) {
            for (Transaction transaction : transactions) {
                transaction.setBlockNumber(blockNumber);
                if (transaction.getTimestamp() == null) {
                    transaction.setTimestamp(block.getTimestamp());
                }
                String txHash = transaction.getTxHash();
                Optional<JsonNode> receipt = withRetry("eth_getTransactionReceipt(" + txHash + ")",
                        () -> rpcClient.getTransactionReceipt(txHash));
                if (receipt.isPresent()) {
                    mapper.applyReceipt(transaction, receipt.get());
                    JsonNode receiptLogs = receipt.get().get("logs");
                    if (receiptLogs != null && receiptLogs.isArray()) {
                        receiptLogs.forEach(logs::add);
                    }
                }
            }
        } else {
            List<JsonNode> rpcLogs = withRetry("eth_getLogs(" + blockNumber + ")",
                    () -> rpcClient.getLogs(blockNumber, blockNumber, null));
            logs.addAll(rpcLogs);
            for (Transaction transaction : transactions) {
                transaction.setBlockNumber(blockNumber);
                if (transaction.getTimestamp() == null) {
                    transaction.setTimestamp(block.getTimestamp());
                }
            }
        }

        List<LogEvent> logEvents = mapper.mapLogs(logs);
        List<TokenTransfer> tokenTransfers = mapper.mapTokenTransfers(logs);
        Set<String> newTxHashes = new HashSet<>();
        for (Transaction transaction : transactions) {
            if (transaction.getTxHash() != null) {
                newTxHashes.add(transaction.getTxHash());
            }
        }
        Map<String, Boolean> affectedAddresses = new LinkedHashMap<>();
        Set<String> touchedContracts = new LinkedHashSet<>();
        for (Transaction existing : transactionProvider.findBy("blockNumber", blockNumber)) {
            if (existing.getTxHash() == null || !newTxHashes.contains(existing.getTxHash())) {
                trackAddress(affectedAddresses, existing.getFromAddress(), false);
                trackAddress(affectedAddresses, existing.getToAddress(), false);
                collectTransactionReferences(existing.getTxHash(), affectedAddresses,
                        touchedContracts);
                deleteLogsAndTransfers(existing.getTxHash());
                deleteAnomaliesForEntity(existing.getTxHash());
                transactionProvider.deleteRecord(existing);
            }
        }

        saveOrUpdateBlock(block);
        resolvePendingReorganizations(blockNumber, accumulator);
        for (Transaction transaction : transactions) {
            ensureAddress(affectedAddresses, transaction.getFromAddress(), false);
            ensureAddress(affectedAddresses, transaction.getToAddress(), false);
        }
        for (LogEvent event : logEvents) {
            ensureAddress(affectedAddresses, event.getContractAddress(), true);
        }
        for (TokenTransfer transfer : tokenTransfers) {
            ensureAddress(affectedAddresses, transfer.getFromAddress(), false);
            ensureAddress(affectedAddresses, transfer.getToAddress(), false);
            ensureAddress(affectedAddresses, transfer.getContractAddress(), true);
        }

        for (Transaction transaction : transactions) {
            Optional<Transaction> previous =
                    transactionProvider.findOneBy("txHash", transaction.getTxHash());
            if (previous.isPresent()) {
                trackAddress(affectedAddresses, previous.get().getFromAddress(), false);
                trackAddress(affectedAddresses, previous.get().getToAddress(), false);
                collectTransactionReferences(previous.get().getTxHash(), affectedAddresses,
                        touchedContracts);
            }
            deleteLogsAndTransfers(transaction.getTxHash());
            saveOrUpdateTransaction(transaction);
            trackAddress(affectedAddresses, transaction.getFromAddress(), false);
            trackAddress(affectedAddresses, transaction.getToAddress(), false);
            accumulator.transactionsSaved++;
        }
        for (LogEvent event : logEvents) {
            logProvider.saveRecord(event);
            accumulator.logsSaved++;
        }
        for (TokenTransfer transfer : tokenTransfers) {
            transfer.setTokenId(resolveTokenId(transfer.getContractAddress()));
            tokenTransferProvider.saveRecord(transfer);
            trackAddress(affectedAddresses, transfer.getFromAddress(), false);
            trackAddress(affectedAddresses, transfer.getToAddress(), false);
            trackAddress(affectedAddresses, transfer.getContractAddress(), true);
            accumulator.tokenTransfersSaved++;
        }
        cleanupTokens(touchedContracts);
        if (addressProvider != null) {
            for (Map.Entry<String, Boolean> entry : affectedAddresses.entrySet()) {
                refreshAddress(entry.getKey(), block.getTimestamp(),
                        Boolean.TRUE.equals(entry.getValue()));
            }
        }
        accumulator.blocksProcessed++;
        log.debug("processBlock[1]: block " + blockNumber + " processed: txs=" + transactions.size()
                + ", logs=" + logs.size());
    }

    private long rollbackToFork(long startHeight, SyncAccumulator accumulator) {
        log.info("rollbackToFork[1]: checking chain from height " + startHeight);
        List<OrphanBlock> orphans = new ArrayList<>();
        long height = startHeight;
        while (true) {
            if (height < 0) {
                processOrphans(orphans, accumulator);
                return -1L;
            }
            Optional<Block> stored = blockProvider.findOneBy("blockNumber", height);
            if (!stored.isPresent()) {
                processOrphans(orphans, accumulator);
                return height;
            }
            Optional<JsonNode> canonicalNode = fetchBlock(height, false);
            if (!canonicalNode.isPresent()) {
                throw new RpcException("Canonical block not found at height " + height);
            }
            String canonicalHash = mapper.mapBlock(canonicalNode.get()).getBlockHash();
            if (canonicalHash.equals(stored.get().getBlockHash())) {
                processOrphans(orphans, accumulator);
                return height;
            }
            orphans.add(new OrphanBlock(stored.get(), canonicalHash));
            height--;
        }
    }

    private void resolvePendingReorganizations(long blockNumber, SyncAccumulator accumulator) {
        if (accumulator.pendingReorganizations.isEmpty()) {
            return;
        }
        java.util.Iterator<PendingReorganization> iterator =
                accumulator.pendingReorganizations.iterator();
        while (iterator.hasNext()) {
            PendingReorganization pending = iterator.next();
            if (pending.blockNumber != null && pending.blockNumber == blockNumber) {
                reorganizationProvider.saveRecord(new Reorganization(pending.blockNumber,
                        pending.oldHash, pending.canonicalHash));
                iterator.remove();
            }
        }
    }

    private void processOrphans(List<OrphanBlock> orphans, SyncAccumulator accumulator) {
        orphans.sort(Comparator.comparing(orphan -> orphan.block.getBlockNumber()));
        Map<String, Boolean> affectedAddresses = new LinkedHashMap<>();
        Set<String> touchedContracts = new LinkedHashSet<>();
        for (OrphanBlock orphan : orphans) {
            Long blockNumber = orphan.block.getBlockNumber();
            for (Transaction transaction : transactionProvider.findBy("blockNumber", blockNumber)) {
                String txHash = transaction.getTxHash();
                trackAddress(affectedAddresses, transaction.getFromAddress(), false);
                trackAddress(affectedAddresses, transaction.getToAddress(), false);
                collectTransactionReferences(txHash, affectedAddresses, touchedContracts);
                deleteLogsAndTransfers(txHash);
                deleteAnomaliesForEntity(txHash);
                transactionProvider.deleteRecord(transaction);
            }
            blockProvider.deleteRecord(orphan.block);
            accumulator.pendingReorganizations.add(new PendingReorganization(blockNumber,
                    orphan.block.getBlockHash(), canonicalHash(orphan.canonicalHash)));
            accumulator.blocksRolledBack++;
            accumulator.reorganizationsDetected++;
            log.info("processOrphans[1]: orphan block rolled back: number=" + blockNumber
                    + ", oldHash=" + orphan.block.getBlockHash()
                    + ", newHash=" + orphan.canonicalHash);
        }
        cleanupTokens(touchedContracts);
        for (Map.Entry<String, Boolean> entry : affectedAddresses.entrySet()) {
            deleteAnomaliesForEntity(entry.getKey());
            if (addressProvider != null) {
                refreshAddress(entry.getKey(), null, Boolean.TRUE.equals(entry.getValue()));
            }
        }
    }

    private void cleanupTokens(Set<String> contracts) {
        if (tokenProvider == null) {
            return;
        }
        for (String contractAddress : contracts) {
            if (contractAddress == null || contractAddress.isBlank()) {
                continue;
            }
            if (tokenTransferProvider.existsBy("contractAddress", contractAddress)) {
                continue;
            }
            Optional<Token> token = tokenProvider.findOneBy("contractAddress", contractAddress);
            if (token.isPresent()
                    && !tokenTransferProvider.existsBy("tokenId", token.get().getId())) {
                tokenProvider.deleteRecord(token.get());
            }
        }
    }

    private void collectTransactionReferences(String txHash, Map<String, Boolean> addresses,
                                              Set<String> contracts) {
        if (txHash == null || txHash.isBlank()) {
            return;
        }
        for (LogEvent event : logProvider.findBy("txHash", txHash)) {
            trackAddress(addresses, event.getContractAddress(), true);
            addIfPresent(contracts, event.getContractAddress());
        }
        for (TokenTransfer transfer : tokenTransferProvider.findBy("txHash", txHash)) {
            trackAddress(addresses, transfer.getFromAddress(), false);
            trackAddress(addresses, transfer.getToAddress(), false);
            trackAddress(addresses, transfer.getContractAddress(), true);
            addIfPresent(contracts, transfer.getContractAddress());
        }
    }

    private void ensureAddress(Map<String, Boolean> addresses, String address, boolean contract) {
        trackAddress(addresses, address, contract);
        if (addressProvider == null || address == null || address.isBlank()) {
            return;
        }
        Optional<Address> existing = addressProvider.findOneBy("address", address);
        if (existing.isPresent()) {
            if (contract && !Boolean.TRUE.equals(existing.get().isContract())) {
                existing.get().setContract(true);
                addressProvider.saveRecord(existing.get());
            }
            return;
        }
        Address stub = new Address(address, contract);
        if (contract) {
            stub.setContract(true);
        }
        addressProvider.saveRecord(stub);
    }

    private Long resolveTokenId(String contractAddress) {
        if (tokenProvider == null || contractAddress == null || contractAddress.isBlank()) {
            return null;
        }
        Optional<Token> existing = tokenProvider.findOneBy("contractAddress", contractAddress);
        if (existing.isPresent()) {
            return existing.get().getId();
        }
        Token token = new Token();
        token.setContractAddress(contractAddress);
        Token saved = tokenProvider.saveRecord(token);
        return saved.getId();
    }

    private void trackAddress(Map<String, Boolean> addresses, String address, boolean contract) {
        if (address == null || address.isBlank()) {
            return;
        }
        addresses.merge(address, contract, Boolean::logicalOr);
    }

    private void addIfPresent(Set<String> values, String value) {
        if (value != null && !value.isBlank()) {
            values.add(value);
        }
    }

    private void refreshAddress(String address, LocalDateTime fallbackTimestamp,
                                boolean contractHint) {
        if (address == null || address.isBlank()) {
            return;
        }
        Optional<Address> existing = addressProvider.findOneBy("address", address);
        List<Transaction> outgoing = transactionProvider.findBy("fromAddress", address);
        List<Transaction> incoming = transactionProvider.findBy("toAddress", address);
        boolean hasTransfers = tokenTransferProvider.existsBy("fromAddress", address)
                || tokenTransferProvider.existsBy("toAddress", address)
                || tokenTransferProvider.existsBy("contractAddress", address);
        boolean hasLogs = logProvider.existsBy("contractAddress", address);
        boolean hasToken = tokenProvider != null
                && tokenProvider.existsBy("contractAddress", address);
        if (outgoing.isEmpty() && incoming.isEmpty() && !hasTransfers
                && !hasLogs && !hasToken) {
            if (existing.isPresent()) {
                addressProvider.deleteRecord(existing.get());
            }
            return;
        }
        BigDecimal balance = BigDecimal.ZERO;
        LocalDateTime first = null;
        LocalDateTime last = null;
        for (Transaction transaction : outgoing) {
            if (includesValue(transaction) && transaction.getValue() != null) {
                balance = balance.subtract(transaction.getValue());
            }
            LocalDateTime timestamp = transaction.getTimestamp();
            if (timestamp != null) {
                if (first == null || timestamp.isBefore(first)) {
                    first = timestamp;
                }
                if (last == null || timestamp.isAfter(last)) {
                    last = timestamp;
                }
            }
        }
        for (Transaction transaction : incoming) {
            if (includesValue(transaction) && transaction.getValue() != null) {
                balance = balance.add(transaction.getValue());
            }
            LocalDateTime timestamp = transaction.getTimestamp();
            if (timestamp != null) {
                if (first == null || timestamp.isBefore(first)) {
                    first = timestamp;
                }
                if (last == null || timestamp.isAfter(last)) {
                    last = timestamp;
                }
            }
        }
        if (fallbackTimestamp != null) {
            if (first == null || fallbackTimestamp.isBefore(first)) {
                first = fallbackTimestamp;
            }
            if (last == null || fallbackTimestamp.isAfter(last)) {
                last = fallbackTimestamp;
            }
        }
        Address entity = existing.orElseGet(Address::new);
        entity.setAddress(address);
        boolean isContract = (existing.isPresent()
                && Boolean.TRUE.equals(existing.get().isContract()))
                || contractHint
                || tokenTransferProvider.existsBy("contractAddress", address);
        entity.setContract(isContract);
        entity.setBalance(balance);
        entity.setFirstSeen(first);
        entity.setLastActive(last);
        addressProvider.saveRecord(entity);
    }

    private boolean includesValue(Transaction transaction) {
        return transaction.getStatus() == null || Boolean.TRUE.equals(transaction.getStatus());
    }

    private void deleteAnomaliesForEntity(String entityId) {
        if (anomalyProvider == null || entityId == null || entityId.isBlank()) {
            return;
        }
        for (Anomaly anomaly : anomalyProvider.findBy("entityId", entityId)) {
            anomalyProvider.deleteRecord(anomaly);
        }
    }

    private void deleteLogsAndTransfers(String txHash) {
        if (txHash == null) {
            return;
        }
        for (LogEvent event : logProvider.findBy("txHash", txHash)) {
            logProvider.deleteRecord(event);
        }
        for (TokenTransfer transfer : tokenTransferProvider.findBy("txHash", txHash)) {
            tokenTransferProvider.deleteRecord(transfer);
        }
    }

    private void saveOrUpdateTransaction(Transaction transaction) {
        Optional<Transaction> existing =
                transactionProvider.findOneBy("txHash", transaction.getTxHash());
        if (existing.isPresent()) {
            transaction.setId(existing.get().getId());
            transaction.setCreatedDate(existing.get().getCreatedDate());
        }
        transactionProvider.saveRecord(transaction);
    }

    private void saveOrUpdateBlock(Block block) {
        Optional<Block> existing = blockProvider.findOneBy("blockNumber", block.getBlockNumber());
        if (existing.isPresent()) {
            block.setId(existing.get().getId());
            block.setCreatedDate(existing.get().getCreatedDate());
        }
        blockProvider.saveRecord(block);
    }

    private Optional<JsonNode> fetchBlock(long blockNumber, boolean fullTransactions) {
        return withRetry("eth_getBlockByNumber(" + blockNumber + ")",
                () -> rpcClient.getBlockByNumber(blockNumber, fullTransactions));
    }

    private <R> R withRetry(String action, Supplier<R> operation) {
        int maxAttempts = Math.max(1, config.getRetryMaxAttempts());
        long baseDelay = Math.max(0L, config.getRetryDelayMillis());
        RuntimeException last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return operation.get();
            } catch (RuntimeException ex) {
                last = ex;
                if (Thread.currentThread().isInterrupted() || attempt >= maxAttempts) {
                    break;
                }
                long pause = baseDelay * (1L << Math.min(attempt - 1, 10));
                log.warn("withRetry[1]: " + action + " attempt " + attempt + "/" + maxAttempts
                        + " failed: " + ex.getMessage() + ", retry in " + pause + " ms", ex);
                try {
                    Thread.sleep(pause);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    log.debug("withRetry[2]: retry sleep was interrupted", interrupted);
                    throw new RpcException(action + " was interrupted", interrupted);
                }
            }
        }
        if (last == null) {
            throw new RpcException(action + " failed");
        }
        throw last;
    }

    private void verifyChainId() {
        if (chainIdVerified) {
            return;
        }
        long actualChainId = withRetry("eth_chainId", () -> rpcClient.getChainId());
        if (actualChainId != config.getChainId()) {
            log.error("verifyChainId[1]: error - configured chain id " + config.getChainId()
                    + " does not match node chain id " + actualChainId);
            throw new RpcException("Ethereum chain id mismatch: configured "
                    + config.getChainId() + ", node returned " + actualChainId);
        }
        chainIdVerified = true;
        log.debug("verifyChainId[2]: chain id verified: " + actualChainId);
    }

    private void saveState(long lastProcessedBlock, IndexerState state) {
        stateStore.save(lastProcessedBlock, state);
    }

    private void markError(long lastProcessedBlock) {
        try {
            stateStore.save(lastProcessedBlock, IndexerState.ERROR);
        } catch (RuntimeException ex) {
            log.error("markError[1]: cannot save error state: " + ex.getMessage(), ex);
        }
    }

    private IndexingResult result(boolean success, long fromBlock, long toBlock,
                                  SyncAccumulator accumulator, String message) {
        return new IndexingResult(success, message, fromBlock, toBlock,
                accumulator.lastProcessedBlock, accumulator.blocksProcessed,
                accumulator.transactionsSaved, accumulator.logsSaved,
                accumulator.tokenTransfersSaved, accumulator.blocksRolledBack,
                accumulator.reorganizationsDetected);
    }

    private boolean isStopRequested() {
        Thread current = Thread.currentThread();
        return current.isInterrupted() || (current == worker && !running);
    }

    private static <V> V require(String name, V value) {
        if (value == null) {
            log.error("require[1]: error - " + name + " cannot be null.");
            throw new IllegalArgumentException(name + " cannot be null");
        }
        return value;
    }

    private void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception ex) {
            log.error("closeQuietly[1]: error - " + ex.getMessage(), ex);
        }
    }

    /**
     * Накопитель статистики синхронизации блоков в рамках одного вызова.
     */
    private static class SyncAccumulator {
        private long lastProcessedBlock;
        private int blocksProcessed;
        private int transactionsSaved;
        private int logsSaved;
        private int tokenTransfersSaved;
        private int blocksRolledBack;
        private int reorganizationsDetected;
        private final List<PendingReorganization> pendingReorganizations = new ArrayList<>();

        private SyncAccumulator(long lastProcessedBlock) {
            this.lastProcessedBlock = lastProcessedBlock;
        }
    }

    private static String canonicalHash(String hash) {
        return hash == null || hash.isBlank() ? null : hash;
    }

    /**
     * Реорганизация, ожидающая сохранения канонического блока для ссылки по blockNumber.
     */
    private static class PendingReorganization {
        private final Long blockNumber;
        private final String oldHash;
        private final String canonicalHash;

        private PendingReorganization(Long blockNumber, String oldHash, String canonicalHash) {
            this.blockNumber = blockNumber;
            this.oldHash = oldHash;
            this.canonicalHash = canonicalHash;
        }
    }

    /**
     * Сведения об осиротевшем блоке, откатываемом при реорганизации цепи.
     */
    private static class OrphanBlock {
        private final Block block;
        private final String canonicalHash;

        private OrphanBlock(Block block, String canonicalHash) {
            this.block = block;
            this.canonicalHash = canonicalHash;
        }
    }
}
