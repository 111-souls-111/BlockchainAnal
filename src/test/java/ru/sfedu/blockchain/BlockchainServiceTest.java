package ru.sfedu.blockchain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Reorganization;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;
import ru.sfedu.blockchain.beans.enums.IndexerState;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DatabaseProviderFactory;
import ru.sfedu.blockchain.db.DbPlatform;
import ru.sfedu.blockchain.db.IQueryProvider;
import ru.sfedu.blockchain.eth.EthereumConfig;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.eth.RpcException;
import ru.sfedu.blockchain.indexer.IndexerService;
import ru.sfedu.blockchain.indexer.IndexerStateStore;
import ru.sfedu.blockchain.indexer.IndexingResult;
import ru.sfedu.blockchain.service.AddressSummary;
import ru.sfedu.blockchain.service.BlockRange;
import ru.sfedu.blockchain.service.BlockchainService;
import ru.sfedu.blockchain.service.IBlockchainService;
import ru.sfedu.blockchain.service.IndexerSpeed;
import ru.sfedu.blockchain.service.TimeRange;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class BlockchainServiceTest extends TestBase {

    private static final ObjectMapper JSON = new ObjectMapper();

    private static final String ADDR_A = "0x" + "a".repeat(40);
    private static final String ADDR_B = "0x" + "b".repeat(40);
    private static final String ADDR_C = "0x" + "c".repeat(40);
    private static final String ADDR_D = "0x" + "d".repeat(40);
    private static final String TOKEN_ADDR = "0x" + "e".repeat(40);

    private static final String HASH_BLOCK_5 = "0x" + "5".repeat(64);
    private static final String HASH_BLOCK_1 = "0x" + "1".repeat(64);
    private static final String HASH_TX_1 = "0x" + "a1".repeat(32);
    private static final String HASH_TX_2 = "0x" + "b2".repeat(32);
    private static final String HASH_TX_3 = "0x" + "c3".repeat(32);

    private DatabaseConfig dbConfig;
    private StubRpcClient rpc;
    private EthereumConfig config;
    private IQueryProvider<Block> blockProvider;
    private IQueryProvider<Transaction> transactionProvider;
    private IQueryProvider<Address> addressProvider;
    private IQueryProvider<Token> tokenProvider;
    private IQueryProvider<TokenTransfer> tokenTransferProvider;
    private IQueryProvider<LogEvent> logProvider;
    private IQueryProvider<Anomaly> anomalyProvider;
    private IQueryProvider<Reorganization> reorganizationProvider;
    private IndexerStateStore stateStore;
    private IndexerService indexer;
    private BlockchainService service;

    @Before
    public void setUp() {
        String url = "jdbc:h2:mem:service_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        dbConfig = new DatabaseConfig(DbPlatform.H2, url, "blockchain", "blockchain");
        rpc = new StubRpcClient();
        blockProvider = DatabaseProviderFactory.createQuery(dbConfig, Block.class);
        transactionProvider = DatabaseProviderFactory.createQuery(dbConfig, Transaction.class);
        addressProvider = DatabaseProviderFactory.createQuery(dbConfig, Address.class);
        tokenProvider = DatabaseProviderFactory.createQuery(dbConfig, Token.class);
        tokenTransferProvider = DatabaseProviderFactory.createQuery(dbConfig, TokenTransfer.class);
        logProvider = DatabaseProviderFactory.createQuery(dbConfig, LogEvent.class);
        anomalyProvider = DatabaseProviderFactory.createQuery(dbConfig, Anomaly.class);
        reorganizationProvider = DatabaseProviderFactory.createQuery(dbConfig, Reorganization.class);
        initialize(blockProvider, transactionProvider, addressProvider, tokenProvider,
                tokenTransferProvider, logProvider, anomalyProvider, reorganizationProvider);
        IQueryProvider<IndexerStatus> statusProvider =
                DatabaseProviderFactory.createQuery(dbConfig, IndexerStatus.class);
        statusProvider.initDataSource();
        stateStore = new IndexerStateStore(statusProvider);
        stateStore.init();
        config = new EthereumConfig("http://localhost:8545", 1, 1, 10, 5,
                true, 1, 0L, 25L);
        indexer = new IndexerService(rpc, new EthereumMapper(), blockProvider,
                transactionProvider, logProvider, tokenTransferProvider,
                reorganizationProvider, stateStore, config);
        service = createService(indexer);
    }

    @After
    public void tearDown() {
        service.close();
    }

    @SafeVarargs
    private final void initialize(IQueryProvider<?>... providers) {
        for (IQueryProvider<?> provider : providers) {
            provider.initDataSource();
        }
    }

    private BlockchainService createService(IndexerService customIndexer) {
        return new BlockchainService(blockProvider, transactionProvider, addressProvider,
                tokenProvider, tokenTransferProvider, logProvider, anomalyProvider,
                reorganizationProvider, stateStore, customIndexer, rpc, config);
    }

    @Test
    public void testSyncPositive() throws Exception {
        rpc.putBlock(block(1L, HASH_BLOCK_1, "0x" + "0".repeat(64),
                1_700_000_000L, HASH_TX_1));
        rpc.putReceipt(receipt(HASH_TX_1, true));

        OperationResult<IndexingResult> result = service.sync(new BlockRange(1L, 1L));

        assertTrue(result.isSuccess());
        assertTrue(result.getData().isPresent());
        assertEquals(1, result.getData().get().getBlocksProcessed());
        assertEquals(1L, blockProvider.count());
        assertEquals(1L, transactionProvider.count());
        assertEquals(IndexerState.SYNCING, stateStore.state(IndexerState.ERROR));
    }

    @Test
    public void testSyncNegativeNullRange() {
        OperationResult<IndexingResult> result = service.sync(null);

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertTrue(result.getMessage().contains("null"));
    }

    @Test
    public void testSyncNegativeNodeFailure() {
        rpc.failBlocks = true;

        OperationResult<IndexingResult> result = service.sync(new BlockRange(1L, 1L));

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("node is unavailable"));
        assertEquals(IndexerState.ERROR, stateStore.state(IndexerState.SYNCING));
    }

    @Test
    public void testSyncFromLastPositive() throws Exception {
        rpc.blockNumber = 1L;
        rpc.putBlock(block(1L, HASH_BLOCK_1, "0x" + "0".repeat(64),
                1_700_000_000L, HASH_TX_1));
        rpc.putReceipt(receipt(HASH_TX_1, true));

        OperationResult<IndexingResult> result = service.syncFromLast();

        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().get().getBlocksProcessed());
        assertEquals(1L, blockProvider.count());
    }

    @Test
    public void testSyncFromLastNegative() {
        rpc.failHead = true;

        OperationResult<IndexingResult> result = service.syncFromLast();

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("head unavailable"));
        assertEquals(IndexerState.ERROR, stateStore.state(IndexerState.SYNCING));
    }

    @Test
    public void testStartIndexingPositive() {
        rpc.blockNumber = 0L;

        OperationResult<Boolean> started = service.startIndexing();
        OperationResult<Boolean> second = service.startIndexing();

        assertTrue(started.isSuccess());
        assertTrue(started.getData().get());
        assertTrue(second.isSuccess());
        assertFalse(second.getData().get());
        OperationResult<Boolean> stopped = service.stopIndexing();
        assertTrue(stopped.isSuccess());
        assertTrue(stopped.getData().get());
        assertFalse(indexer.isRunning());
    }

    @Test
    public void testStartIndexingNegative() {
        IndexerService failing = new FailingIndexerService(true, rpc, blockProvider,
                transactionProvider, logProvider, tokenTransferProvider,
                reorganizationProvider, stateStore, config);
        BlockchainService failingService = createService(failing);

        OperationResult<Boolean> result = failingService.startIndexing();

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("start failed"));
    }

    @Test
    public void testStopIndexingPositive() {
        rpc.blockNumber = 0L;
        assertTrue(service.startIndexing().isSuccess());

        OperationResult<Boolean> result = service.stopIndexing();

        assertTrue(result.isSuccess());
        assertTrue(result.getData().get());
        assertFalse(indexer.isRunning());
    }

    @Test
    public void testStopIndexingNegative() {
        IndexerService failing = new FailingIndexerService(false, rpc, blockProvider,
                transactionProvider, logProvider, tokenTransferProvider,
                reorganizationProvider, stateStore, config);
        BlockchainService failingService = createService(failing);

        OperationResult<Boolean> result = failingService.stopIndexing();

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("stop failed"));
    }

    @Test
    public void testGetIndexerStatusPositive() {
        stateStore.save(7L, IndexerState.LAG);

        OperationResult<IndexerStatus> result = service.getIndexerStatus();

        assertTrue(result.isSuccess());
        assertTrue(result.getData().isPresent());
        assertEquals(Long.valueOf(7L), result.getData().get().getLastProcessedBlock());
        assertEquals(IndexerState.LAG, result.getData().get().getStatus());
    }

    @Test
    public void testGetIndexerStatusNegativeNotFound() {
        OperationResult<IndexerStatus> result = service.getIndexerStatus();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.NOT_FOUND, result.getStatus());
    }

    @Test
    public void testGetIndexerStatusNegativeProviderFailure() {
        stateStore.close();

        OperationResult<IndexerStatus> result = service.getIndexerStatus();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
    }

    @Test
    public void testGetIndexerSpeedPositive() {
        LocalDateTime rangeStart = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime rangeEnd = LocalDateTime.of(2026, 1, 1, 10, 1);
        Block first = new Block(100L, HASH_BLOCK_1, "0xparent", rangeStart.plusSeconds(10), 1);
        first.setCreatedDate(rangeStart.plusSeconds(10));
        blockProvider.saveRecord(first);
        Block second = new Block(101L, HASH_BLOCK_5, HASH_BLOCK_1, rangeEnd.minusSeconds(40), 1);
        second.setCreatedDate(rangeStart.plusSeconds(20));
        blockProvider.saveRecord(second);
        Transaction transaction = new Transaction(HASH_TX_1, BigDecimal.ONE);
        transaction.setCreatedDate(rangeStart.plusSeconds(15));
        transactionProvider.saveRecord(transaction);
        TokenTransfer transfer = new TokenTransfer(HASH_TX_1, 1L, TOKEN_ADDR,
                ADDR_A, ADDR_B, BigDecimal.TEN);
        transfer.setCreatedDate(rangeStart.plusSeconds(25));
        tokenTransferProvider.saveRecord(transfer);
        stateStore.save(100L, IndexerState.SYNCING);
        rpc.blockNumber = 110L;

        OperationResult<IndexerSpeed> result =
                service.getIndexerSpeed(new TimeRange(rangeStart, rangeEnd));

        assertTrue(result.isSuccess());
        IndexerSpeed speed = result.getData().get();
        assertEquals(2L, speed.getBlocksIndexed());
        assertEquals(1L, speed.getTransactionsIndexed());
        assertEquals(1L, speed.getTokenTransfersIndexed());
        assertEquals(60_000L, speed.getElapsedMillis());
        assertEquals(2.0 / 60.0, speed.getBlocksPerSecond(), 0.0001);
        assertEquals(100L, speed.getLastProcessedBlock());
        assertEquals(110L, speed.getChainHead());
        assertEquals(10L, speed.getBlocksRemaining());
        assertEquals(300L, speed.getEstimatedRemainingSeconds());
    }

    @Test
    public void testGetIndexerSpeedNegativeNullRange() {
        OperationResult<IndexerSpeed> result = service.getIndexerSpeed(null);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("null"));
    }

    @Test
    public void testGetIndexerSpeedNegativeRpcFailure() {
        rpc.failHead = true;
        TimeRange range = new TimeRange(LocalDateTime.of(2026, 1, 1, 10, 0),
                LocalDateTime.of(2026, 1, 1, 10, 1));

        OperationResult<IndexerSpeed> result = service.getIndexerSpeed(range);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("head unavailable"));
    }

    @Test
    public void testGetBlockPositive() {
        blockProvider.saveRecord(new Block(5L, HASH_BLOCK_5, HASH_BLOCK_1,
                LocalDateTime.of(2026, 1, 1, 12, 0), 2));

        OperationResult<Block> result = service.getBlock(5L);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(5L), result.getData().get().getBlockNumber());
        assertEquals(HASH_BLOCK_5, result.getData().get().getBlockHash());
    }

    @Test
    public void testGetBlockNegativeMissing() {
        OperationResult<Block> result = service.getBlock(99L);

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.NOT_FOUND, result.getStatus());
    }

    @Test
    public void testGetBlockNegativeNumber() {
        OperationResult<Block> result = service.getBlock(-1L);

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
    }

    @Test
    public void testFindBlockByHashPositive() {
        blockProvider.saveRecord(new Block(5L, HASH_BLOCK_5, HASH_BLOCK_1,
                LocalDateTime.of(2026, 1, 1, 12, 0), 2));

        OperationResult<Block> result = service.findBlockByHash(HASH_BLOCK_5);

        assertTrue(result.isSuccess());
        assertEquals(Long.valueOf(5L), result.getData().get().getBlockNumber());
    }

    @Test
    public void testFindBlockByHashNegativeInvalid() {
        OperationResult<Block> result = service.findBlockByHash("0x123");

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Invalid"));
    }

    @Test
    public void testFindBlockByHashNegativeNotFound() {
        OperationResult<Block> result = service.findBlockByHash(HASH_BLOCK_5);

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.NOT_FOUND, result.getStatus());
    }

    @Test
    public void testGetTransactionPositive() {
        transactionProvider.saveRecord(transaction(HASH_TX_1, ADDR_A, ADDR_B,
                new BigDecimal("10"), LocalDateTime.of(2026, 1, 1, 10, 0), 1L));

        OperationResult<Transaction> result = service.getTransaction(HASH_TX_1);

        assertTrue(result.isSuccess());
        assertEquals(HASH_TX_1, result.getData().get().getTxHash());
        assertEquals(ADDR_A, result.getData().get().getFromAddress());
    }

    @Test
    public void testGetTransactionNegativeInvalid() {
        OperationResult<Transaction> result = service.getTransaction("bad-hash");

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Invalid"));
    }

    @Test
    public void testGetTransactionNegativeNotFound() {
        OperationResult<Transaction> result = service.getTransaction(HASH_TX_2);

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.NOT_FOUND, result.getStatus());
    }

    @Test
    public void testGetTransactionsByAddressPositive() {
        transactionProvider.saveRecord(transaction(HASH_TX_1, ADDR_A, ADDR_B,
                new BigDecimal("10"), LocalDateTime.of(2026, 1, 1, 10, 0), 1L));
        transactionProvider.saveRecord(transaction(HASH_TX_2, ADDR_B, ADDR_C,
                new BigDecimal("2"), LocalDateTime.of(2026, 1, 1, 11, 0), 2L));
        transactionProvider.saveRecord(transaction(HASH_TX_3, ADDR_C, ADDR_A,
                new BigDecimal("3"), LocalDateTime.of(2026, 1, 1, 12, 0), 3L));

        OperationResult<List<Transaction>> result = service.getTransactionsByAddress(ADDR_A);

        assertTrue(result.isSuccess());
        assertEquals(2, result.getData().get().size());
        assertEquals(HASH_TX_1, result.getData().get().get(0).getTxHash());
        assertEquals(HASH_TX_3, result.getData().get().get(1).getTxHash());
    }

    @Test
    public void testGetTransactionsByAddressNegative() {
        OperationResult<List<Transaction>> result = service.getTransactionsByAddress("0xbad");

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Invalid address"));
    }

    @Test
    public void testGetAddressSummaryPositive() {
        Address stored = new Address(ADDR_A, true);
        addressProvider.saveRecord(stored);
        LocalDateTime first = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime second = LocalDateTime.of(2026, 1, 1, 11, 0);
        transactionProvider.saveRecord(transaction(HASH_TX_1, ADDR_A, ADDR_B,
                new BigDecimal("10"), first, 1L));
        transactionProvider.saveRecord(transaction(HASH_TX_2, ADDR_B, ADDR_A,
                new BigDecimal("4"), second, 2L));
        tokenTransferProvider.saveRecord(new TokenTransfer(HASH_TX_1, 1L, TOKEN_ADDR,
                ADDR_A, ADDR_B, new BigDecimal("3")));

        OperationResult<AddressSummary> result = service.getAddressSummary(ADDR_A);

        assertTrue(result.isSuccess());
        AddressSummary summary = result.getData().get();
        assertEquals(ADDR_A, summary.getAddress());
        assertEquals(2L, summary.getTransactionCount());
        assertEquals(1L, summary.getSentCount());
        assertEquals(1L, summary.getReceivedCount());
        assertEquals(0, new BigDecimal("10").compareTo(summary.getTotalSent()));
        assertEquals(0, new BigDecimal("4").compareTo(summary.getTotalReceived()));
        assertEquals(0, new BigDecimal("-6").compareTo(summary.getNetBalance()));
        assertEquals(1L, summary.getTokenTransferCount());
        assertTrue(summary.isContract());
        assertTrue(summary.getFirstSeen().isPresent());
        assertEquals(first, summary.getFirstSeen().get());
        assertTrue(summary.getLastActive().isPresent());
        assertEquals(second, summary.getLastActive().get());
    }

    @Test
    public void testGetAddressSummaryNegativeNotFound() {
        OperationResult<AddressSummary> result = service.getAddressSummary(ADDR_C);

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.NOT_FOUND, result.getStatus());
    }

    @Test
    public void testGetAddressSummaryNegativeInvalid() {
        OperationResult<AddressSummary> result = service.getAddressSummary("bad-address");

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Invalid address"));
    }

    @Test
    public void testGetAddressSummaryTokenOnlyPositive() {
        tokenTransferProvider.saveRecord(new TokenTransfer(HASH_TX_1, 1L, TOKEN_ADDR,
                ADDR_A, ADDR_B, new BigDecimal("2")));

        OperationResult<AddressSummary> result = service.getAddressSummary(ADDR_A);

        assertTrue(result.isSuccess());
        AddressSummary summary = result.getData().get();
        assertEquals(ADDR_A, summary.getAddress());
        assertEquals(0L, summary.getTransactionCount());
        assertEquals(1L, summary.getTokenTransferCount());
        assertFalse(summary.isContract());
    }

    @Test
    public void testGetAddressSummaryContractByTransferPositive() {
        tokenTransferProvider.saveRecord(new TokenTransfer(HASH_TX_1, 1L, TOKEN_ADDR,
                ADDR_A, ADDR_B, new BigDecimal("2")));

        OperationResult<AddressSummary> result = service.getAddressSummary(TOKEN_ADDR);

        assertTrue(result.isSuccess());
        AddressSummary summary = result.getData().get();
        assertTrue(summary.isContract());
        assertEquals(1L, summary.getTokenTransferCount());
    }

    @Test
    public void testGetTopAddressesIncludesTokenTransfersPositive() {
        tokenTransferProvider.saveRecord(new TokenTransfer(HASH_TX_1, 1L, TOKEN_ADDR,
                ADDR_A, ADDR_B, new BigDecimal("2")));

        OperationResult<List<AddressSummary>> result = service.getTopAddresses(3);

        assertTrue(result.isSuccess());
        assertEquals(3, result.getData().get().size());
        List<AddressSummary> summaries = result.getData().get();
        assertTrue(summaries.stream().anyMatch(item -> ADDR_A.equals(item.getAddress())
                && item.getTokenTransferCount() == 1L));
        assertTrue(summaries.stream().anyMatch(item -> TOKEN_ADDR.equals(item.getAddress())
                && item.isContract()));
    }

    @Test
    public void testGetTopAddressesPositive() {
        transactionProvider.saveRecord(transaction(HASH_TX_1, ADDR_A, ADDR_B,
                new BigDecimal("10"), LocalDateTime.of(2026, 1, 1, 10, 0), 1L));
        transactionProvider.saveRecord(transaction(HASH_TX_2, ADDR_A, ADDR_C,
                new BigDecimal("5"), LocalDateTime.of(2026, 1, 1, 11, 0), 2L));
        transactionProvider.saveRecord(transaction(HASH_TX_3, ADDR_A, ADDR_B,
                new BigDecimal("2"), LocalDateTime.of(2026, 1, 1, 12, 0), 3L));

        OperationResult<List<AddressSummary>> result = service.getTopAddresses(2);

        assertTrue(result.isSuccess());
        assertEquals(2, result.getData().get().size());
        assertEquals(ADDR_A, result.getData().get().get(0).getAddress());
        assertEquals(3L, result.getData().get().get(0).getTransactionCount());
        assertEquals(ADDR_B, result.getData().get().get(1).getAddress());
        assertEquals(2L, result.getData().get().get(1).getTransactionCount());
    }

    @Test
    public void testGetTopAddressesNegativeLimit() {
        OperationResult<List<AddressSummary>> result = service.getTopAddresses(0);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Limit"));
    }

    @Test
    public void testGetTokensPositive() {
        tokenProvider.saveRecord(new Token(1L, TOKEN_ADDR, "TKN", "Token", 18));
        tokenProvider.saveRecord(new Token(2L, ADDR_D, "TWO", "Token Two", 6));

        OperationResult<List<Token>> result = service.getTokens();

        assertTrue(result.isSuccess());
        assertEquals(2, result.getData().get().size());
        assertEquals("TKN", result.getData().get().get(0).getSymbol());
    }

    @Test
    public void testGetTokensNegative() {
        tokenProvider.close();

        OperationResult<List<Token>> result = service.getTokens();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
    }

    @Test
    public void testGetTokenTransfersPositive() {
        tokenTransferProvider.saveRecord(new TokenTransfer(HASH_TX_1, 1L, TOKEN_ADDR,
                ADDR_A, ADDR_B, BigDecimal.TEN));
        tokenTransferProvider.saveRecord(new TokenTransfer(HASH_TX_2, 1L, TOKEN_ADDR,
                ADDR_C, ADDR_D, new BigDecimal("5")));

        OperationResult<List<TokenTransfer>> bySender = service.getTokenTransfers(ADDR_A);
        OperationResult<List<TokenTransfer>> byContract = service.getTokenTransfers(TOKEN_ADDR);

        assertTrue(bySender.isSuccess());
        assertEquals(1, bySender.getData().get().size());
        assertEquals(HASH_TX_1, bySender.getData().get().get(0).getTxHash());
        assertTrue(byContract.isSuccess());
        assertEquals(2, byContract.getData().get().size());
    }

    @Test
    public void testGetTokenTransfersNegative() {
        OperationResult<List<TokenTransfer>> result = service.getTokenTransfers("0xzzz");

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Invalid address"));
    }

    @Test
    public void testGetLogsByContractPositive() {
        logProvider.saveRecord(new LogEvent(HASH_TX_1, TOKEN_ADDR,
                EthereumMapper.ERC20_TRANSFER_TOPIC, "0x01"));
        logProvider.saveRecord(new LogEvent(HASH_TX_2, ADDR_D,
                EthereumMapper.ERC20_TRANSFER_TOPIC, "0x02"));

        OperationResult<List<LogEvent>> result = service.getLogsByContract(TOKEN_ADDR);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().get().size());
        assertEquals(HASH_TX_1, result.getData().get().get(0).getTxHash());
    }

    @Test
    public void testGetLogsByContractNegative() {
        OperationResult<List<LogEvent>> result = service.getLogsByContract("");

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Address"));
    }

    @Test
    public void testGetAnomaliesPositive() {
        anomalyProvider.saveRecord(new Anomaly(EntityType.TRANSACTION, HASH_TX_1,
                AnomalyType.HIGH_FREQUENCY, "high frequency"));
        anomalyProvider.saveRecord(new Anomaly(EntityType.ADDRESS, ADDR_A,
                AnomalyType.MIXER_INTERACTION, "mixer"));

        OperationResult<List<Anomaly>> result = service.getAnomalies();

        assertTrue(result.isSuccess());
        assertEquals(2, result.getData().get().size());
        assertEquals(AnomalyType.HIGH_FREQUENCY, result.getData().get().get(0).getAnomalyType());
    }

    @Test
    public void testGetAnomaliesNegative() {
        anomalyProvider.close();

        OperationResult<List<Anomaly>> result = service.getAnomalies();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
    }

    @Test
    public void testDetectAnomaliesPositive() {
        config.setAnomalySuspiciousVolumeThreshold(new BigDecimal("10"));
        transactionProvider.saveRecord(transaction(HASH_TX_1, ADDR_A, ADDR_B,
                new BigDecimal("20"), LocalDateTime.of(2026, 1, 1, 10, 0), 1L));

        OperationResult<List<Anomaly>> result = service.detectAnomalies();

        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().get().size());
        assertEquals(AnomalyType.SUSPICIOUS_VOLUME, result.getData().get().get(0).getAnomalyType());
        assertEquals(1L, anomalyProvider.count());
    }

    @Test
    public void testDetectAnomaliesNegative() {
        anomalyProvider.close();

        OperationResult<List<Anomaly>> result = service.detectAnomalies();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
    }

    @Test
    public void testSyncAutoDetectsAnomaliesPositive() {
        config.setAnomalySuspiciousVolumeThreshold(new BigDecimal("10"));
        rpc.putBlock(block(1L, HASH_BLOCK_1, "0x" + "0".repeat(64),
                1_700_000_000L, HASH_TX_1));
        rpc.putReceipt(receipt(HASH_TX_1, true));

        OperationResult<IndexingResult> result = service.sync(new BlockRange(1L, 1L));

        assertTrue(result.isSuccess());
        assertEquals(1L, anomalyProvider.count());
        Anomaly anomaly = anomalyProvider.findAll().get(0);
        assertEquals(HASH_TX_1, anomaly.getEntityId());
        assertEquals(AnomalyType.SUSPICIOUS_VOLUME, anomaly.getAnomalyType());
    }

    @Test
    public void testGetReorganizationsPositive() {
        reorganizationProvider.saveRecord(new Reorganization(5L, HASH_BLOCK_1, HASH_BLOCK_5));

        OperationResult<List<Reorganization>> result = service.getReorganizations();

        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().get().size());
        assertEquals(Long.valueOf(5L), result.getData().get().get(0).getBlockNumber());
        assertEquals(HASH_BLOCK_5, result.getData().get().get(0).getNewHash());
    }

    @Test
    public void testGetReorganizationsNegative() {
        reorganizationProvider.close();

        OperationResult<List<Reorganization>> result = service.getReorganizations();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
    }

    @Test
    public void testFactoryCreateAndClose() {
        String url = "jdbc:h2:mem:factory_service_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        DatabaseConfig factoryConfig = new DatabaseConfig(DbPlatform.H2, url,
                "blockchain", "blockchain");
        IBlockchainService created = BlockchainService.create(config, factoryConfig);

        assertNotNull(created);
        OperationResult<List<Token>> tokens = created.getTokens();
        assertTrue(tokens.isSuccess());
        assertTrue(tokens.getData().get().isEmpty());
        OperationResult<IndexerStatus> status = created.getIndexerStatus();
        assertEquals(OperationResult.ResultStatus.NOT_FOUND, status.getStatus());
        created.close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFactoryRejectsNullEthereumConfig() {
        BlockchainService.create(null, dbConfig);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFactoryRejectsNullDatabaseConfig() {
        BlockchainService.create(config, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorRejectsNullProvider() {
        new BlockchainService(null, transactionProvider, addressProvider,
                tokenProvider, tokenTransferProvider, logProvider, anomalyProvider,
                reorganizationProvider, stateStore, indexer, rpc, config);
    }

    @Test
    public void testBlockRangeValidationAndBehavior() {
        BlockRange range = new BlockRange(2L, 4L);

        assertEquals(2L, range.getFromBlock());
        assertEquals(4L, range.getToBlock());
        assertEquals(3L, range.size());
        assertTrue(range.contains(2L));
        assertTrue(range.contains(4L));
        assertFalse(range.contains(5L));
        assertEquals(new BlockRange(2L, 4L), range);
        assertEquals(new BlockRange(2L, 4L).hashCode(), range.hashCode());
        assertTrue(range.toString().contains("fromBlock=2"));

        try {
            new BlockRange(-1L, 2L);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("negative"));
        }
        try {
            new BlockRange(4L, 2L);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("greater"));
        }
    }

    @Test
    public void testTimeRangeValidationAndBehavior() {
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime to = LocalDateTime.of(2026, 1, 1, 11, 0);
        TimeRange range = new TimeRange(from, to);

        assertEquals(from, range.getFrom());
        assertEquals(to, range.getTo());
        assertEquals(3_600_000L, range.durationMillis());
        assertTrue(range.contains(from));
        assertTrue(range.contains(to));
        assertFalse(range.contains(null));
        assertEquals(new TimeRange(from, to), range);
        assertEquals(new TimeRange(from, to).hashCode(), range.hashCode());
        assertTrue(range.toString().contains("TimeRange"));

        try {
            new TimeRange(null, to);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("null"));
        }
        try {
            new TimeRange(from, null);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("null"));
        }
        try {
            new TimeRange(to, from);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("before"));
        }
        try {
            new TimeRange(from, from);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("before"));
        }
    }

    @Test
    public void testAddressSummaryDefaultsAndToString() {
        AddressSummary summary = new AddressSummary(null, 0, 0, 0,
                null, null, null, 0, false, null, null);

        assertEquals("", summary.getAddress());
        assertEquals(BigDecimal.ZERO, summary.getTotalSent());
        assertEquals(BigDecimal.ZERO, summary.getTotalReceived());
        assertEquals(BigDecimal.ZERO, summary.getNetBalance());
        assertFalse(summary.getFirstSeen().isPresent());
        assertFalse(summary.getLastActive().isPresent());
        assertTrue(summary.toString().contains("AddressSummary"));
    }

    @Test
    public void testIndexerSpeedGettersAndValidation() {
        IndexerSpeed speed = new IndexerSpeed(10, 20, 30, 1000, 10.0,
                5, 15, 10, 1);

        assertEquals(10L, speed.getBlocksIndexed());
        assertEquals(20L, speed.getTransactionsIndexed());
        assertEquals(30L, speed.getTokenTransfersIndexed());
        assertEquals(1000L, speed.getElapsedMillis());
        assertEquals(10.0, speed.getBlocksPerSecond(), 0.0001);
        assertEquals(5L, speed.getLastProcessedBlock());
        assertEquals(15L, speed.getChainHead());
        assertEquals(10L, speed.getBlocksRemaining());
        assertEquals(1L, speed.getEstimatedRemainingSeconds());
        assertTrue(speed.toString().contains("blocksPerSecond=10.0"));

        try {
            new IndexerSpeed(-1, 0, 0, 0, 0.0, 0, 0, 0, 0);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("negative"));
        }
        try {
            new IndexerSpeed(0, 0, 0, -1, 0.0, 0, 0, 0, 0);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("negative"));
        }
        try {
            new IndexerSpeed(0, 0, 0, 0, Double.NaN, 0, 0, 0, 0);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("finite"));
        }
        try {
            new IndexerSpeed(0, 0, 0, 0, 0.0, 0, 0, 0, -2);
            throw new AssertionError("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("-1"));
        }
    }

    private Transaction transaction(String txHash, String from, String to,
                                     BigDecimal value, LocalDateTime timestamp, long blockNumber) {
        Transaction transaction = new Transaction(txHash, blockNumber, from, to,
                value, timestamp, Boolean.TRUE);
        return transaction;
    }

    private JsonNode block(long number, String hash, String parentHash,
                           long timestampSeconds, String... txHashes) {
        ObjectNode node = JSON.createObjectNode();
        node.put("number", "0x" + Long.toHexString(number));
        node.put("hash", hash);
        node.put("parentHash", parentHash);
        node.put("timestamp", "0x" + Long.toHexString(timestampSeconds));
        ArrayNode transactions = node.putArray("transactions");
        for (String txHash : txHashes) {
            ObjectNode transaction = transactions.addObject();
            transaction.put("hash", txHash);
            transaction.put("blockNumber", "0x" + Long.toHexString(number));
            transaction.put("from", ADDR_A);
            transaction.put("to", ADDR_B);
            transaction.put("value", "0x10");
        }
        return node;
    }

    private JsonNode receipt(String txHash, boolean success) {
        ObjectNode receipt = JSON.createObjectNode();
        receipt.put("transactionHash", txHash);
        receipt.put("status", success ? "0x1" : "0x0");
        receipt.putArray("logs");
        return receipt;
    }

    private static class StubRpcClient implements IEthereumRpcClient {

        private final Map<Long, JsonNode> blocks = new HashMap<>();
        private final Map<String, JsonNode> receipts = new HashMap<>();
        private volatile long blockNumber;
        private volatile boolean failHead;
        private volatile boolean failBlocks;

        private void putBlock(JsonNode block) {
            long number = Long.decode(block.get("number").asText());
            blocks.put(number, block);
        }

        private void putReceipt(JsonNode receipt) {
            receipts.put(receipt.get("transactionHash").asText(), receipt);
        }

        @Override
        public long getChainId() {
            return 1L;
        }

        @Override
        public long getBlockNumber() {
            if (failHead) {
                throw new RpcException("head unavailable");
            }
            return blockNumber;
        }

        @Override
        public Optional<JsonNode> getBlockByNumber(long number, boolean fullTransactions) {
            if (failBlocks) {
                throw new RpcException("node is unavailable");
            }
            return Optional.ofNullable(blocks.get(number));
        }

        @Override
        public Optional<JsonNode> getBlockByHash(String hash, boolean fullTransactions) {
            for (JsonNode block : blocks.values()) {
                if (hash.equals(block.get("hash").asText())) {
                    return Optional.of(block);
                }
            }
            return Optional.empty();
        }

        @Override
        public Optional<JsonNode> getTransactionReceipt(String transactionHash) {
            return Optional.ofNullable(receipts.get(transactionHash));
        }

        @Override
        public List<JsonNode> getLogs(long fromBlock, long toBlock, String address) {
            return Collections.emptyList();
        }
    }

    private static class FailingIndexerService extends IndexerService {

        private final boolean failStart;

        private FailingIndexerService(boolean failStart,
                                      IEthereumRpcClient rpcClient,
                                      IQueryProvider<Block> blockProvider,
                                      IQueryProvider<Transaction> transactionProvider,
                                      IQueryProvider<LogEvent> logProvider,
                                      IQueryProvider<TokenTransfer> tokenTransferProvider,
                                      IQueryProvider<Reorganization> reorganizationProvider,
                                      IndexerStateStore stateStore,
                                      EthereumConfig config) {
            super(rpcClient, new EthereumMapper(), blockProvider, transactionProvider,
                    logProvider, tokenTransferProvider, reorganizationProvider,
                    stateStore, config);
            this.failStart = failStart;
        }

        @Override
        public boolean start() {
            if (failStart) {
                throw new RpcException("start failed");
            }
            return super.start();
        }

        @Override
        public void stop() {
            if (!failStart) {
                throw new RpcException("stop failed");
            }
            super.stop();
        }
    }
}
