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
import ru.sfedu.blockchain.eth.EthereumHex;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.eth.RpcException;
import ru.sfedu.blockchain.indexer.IndexerService;
import ru.sfedu.blockchain.indexer.IndexerStateStore;
import ru.sfedu.blockchain.indexer.IndexingResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class IndexerServiceTest extends TestBase {

    private static final ObjectMapper JSON = new ObjectMapper();

    private static final String ADDRESS_FROM = "0x1111111111111111111111111111111111111111";
    private static final String ADDRESS_TO = "0x2222222222222222222222222222222222222222";
    private static final String ADDRESS_CONTRACT = "0xtoken";

    private DatabaseConfig dbConfig;
    private StubRpcClient rpc;
    private IQueryProvider<Block> blockProvider;
    private IQueryProvider<Transaction> transactionProvider;
    private IQueryProvider<LogEvent> logProvider;
    private IQueryProvider<TokenTransfer> transferProvider;
    private IQueryProvider<Reorganization> reorganizationProvider;
    private IQueryProvider<Address> addressProvider;
    private IQueryProvider<Token> tokenProvider;
    private IQueryProvider<Anomaly> anomalyProvider;
    private IndexerStateStore stateStore;
    private EthereumConfig config;
    private IndexerService indexer;

    @Before
    public void setUp() {
        String url = "jdbc:h2:mem:indexer_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        dbConfig = new DatabaseConfig(DbPlatform.H2, url, "blockchain", "blockchain");
        rpc = new StubRpcClient();
        blockProvider = DatabaseProviderFactory.createQuery(dbConfig, Block.class);
        transactionProvider = DatabaseProviderFactory.createQuery(dbConfig, Transaction.class);
        logProvider = DatabaseProviderFactory.createQuery(dbConfig, LogEvent.class);
        transferProvider = DatabaseProviderFactory.createQuery(dbConfig, TokenTransfer.class);
        reorganizationProvider = DatabaseProviderFactory.createQuery(dbConfig, Reorganization.class);
        addressProvider = DatabaseProviderFactory.createQuery(dbConfig, Address.class);
        tokenProvider = DatabaseProviderFactory.createQuery(dbConfig, Token.class);
        anomalyProvider = DatabaseProviderFactory.createQuery(dbConfig, Anomaly.class);
        blockProvider.initDataSource();
        transactionProvider.initDataSource();
        logProvider.initDataSource();
        transferProvider.initDataSource();
        reorganizationProvider.initDataSource();
        addressProvider.initDataSource();
        tokenProvider.initDataSource();
        anomalyProvider.initDataSource();
        stateStore = new IndexerStateStore(
                DatabaseProviderFactory.createQuery(dbConfig, IndexerStatus.class));
        stateStore.init();
        config = new EthereumConfig("http://localhost:8545", 1, 1, 10, 5,
                true, 3, 0L, 25L);
        indexer = createIndexer(config);
    }

    @After
    public void tearDown() {
        indexer.close();
    }

    private IndexerService createIndexer(EthereumConfig ethConfig) {
        return new IndexerService(rpc, new EthereumMapper(), blockProvider,
                transactionProvider, logProvider, transferProvider,
                reorganizationProvider, stateStore, ethConfig,
                addressProvider, tokenProvider, anomalyProvider);
    }

    @Test
    public void testSyncPositive() throws Exception {
        JsonNode block1 = block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1");
        JsonNode block2 = block(2, "0xb2", "0xb1", 1_700_000_012L, "0xtx2");
        rpc.putBlock(block1);
        rpc.putBlock(block2);
        rpc.putReceipt(receipt("0xtx1", true,
                transferLog("0xtx1", ADDRESS_CONTRACT, 10)));
        rpc.putReceipt(receipt("0xtx2", false));

        IndexingResult result = indexer.sync(1, 2);

        assertTrue(result.isSuccess());
        assertEquals(2, result.getBlocksProcessed());
        assertEquals(2, result.getTransactionsSaved());
        assertEquals(1, result.getLogsSaved());
        assertEquals(1, result.getTokenTransfersSaved());
        assertEquals(0, result.getBlocksRolledBack());
        assertEquals(0, result.getReorganizationsDetected());
        assertEquals(2L, result.getLastProcessedBlock());

        assertEquals(2L, blockProvider.count());
        assertEquals(2L, transactionProvider.count());
        assertEquals(1L, logProvider.count());
        assertEquals(1L, transferProvider.count());

        Transaction tx1 = transactionProvider.findOneBy("txHash", "0xtx1").get();
        assertEquals(Boolean.TRUE, tx1.getStatus());
        assertEquals(Long.valueOf(1L), tx1.getBlockNumber());
        assertEquals(0, new BigDecimal("16").compareTo(tx1.getValue()));
        assertEquals(LocalDateTime.ofEpochSecond(1_700_000_000L, 0, ZoneOffset.UTC),
                tx1.getTimestamp());

        Transaction tx2 = transactionProvider.findOneBy("txHash", "0xtx2").get();
        assertEquals(Boolean.FALSE, tx2.getStatus());

        LogEvent event = logProvider.findAll().get(0);
        assertEquals("0xtx1", event.getTxHash());
        assertEquals(ADDRESS_CONTRACT, event.getContractAddress());
        assertEquals(EthereumMapper.ERC20_TRANSFER_TOPIC, event.getEventSignature());

        TokenTransfer transfer = transferProvider.findAll().get(0);
        assertEquals("0xtx1", transfer.getTxHash());
        assertEquals(ADDRESS_FROM, transfer.getFromAddress());
        assertEquals(ADDRESS_TO, transfer.getToAddress());
        assertEquals(ADDRESS_CONTRACT, transfer.getContractAddress());
        assertEquals(0, BigDecimal.TEN.compareTo(transfer.getAmount()));
        assertNotNull(transfer.getTokenId());
        assertEquals(Long.valueOf(1L), transfer.getTokenId());
        assertEquals(1L, tokenProvider.count());
        assertEquals(ADDRESS_CONTRACT,
                tokenProvider.findAll().get(0).getContractAddress());
        assertTrue(addressProvider.existsBy("address", ADDRESS_CONTRACT));
        assertEquals(Boolean.TRUE,
                addressProvider.findOneBy("address", ADDRESS_CONTRACT).get().isContract());
        assertTrue(addressProvider.existsBy("address", ADDRESS_FROM));
        assertEquals(Boolean.FALSE,
                addressProvider.findOneBy("address", ADDRESS_FROM).get().isContract());

        Optional<IndexerStatus> status = stateStore.load();
        assertTrue(status.isPresent());
        assertEquals(Long.valueOf(2L), status.get().getLastProcessedBlock());
        assertEquals(IndexerState.SYNCING, status.get().getStatus());
        System.out.println("Результат индексации: " + result);
    }

    @Test
    public void testSyncEmptyRange() {
        IndexingResult result = indexer.sync(5, 4);

        assertTrue(result.isSuccess());
        assertEquals(0, result.getBlocksProcessed());
        assertEquals(0, result.getTransactionsSaved());
        assertEquals(0, result.getLogsSaved());
        assertEquals(0, result.getTokenTransfersSaved());
        assertTrue(result.getMessage().contains("empty"));
        assertEquals(0, rpc.blockCalls.get());
        assertFalse(stateStore.load().isPresent());
    }

    @Test
    public void testSyncNegativeRangeReturnsFailure() {
        IndexingResult result = indexer.sync(-1, 2);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("negative"));
        assertEquals(0, rpc.blockCalls.get());
    }

    @Test
    public void testRepeatedSyncIsIdempotent() throws Exception {
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putBlock(block(2, "0xb2", "0xb1", 1_700_000_012L, "0xtx2"));
        rpc.putReceipt(receipt("0xtx1", true,
                transferLog("0xtx1", ADDRESS_CONTRACT, 10)));
        rpc.putReceipt(receipt("0xtx2", true));

        IndexingResult first = indexer.sync(1, 2);
        IndexingResult second = indexer.sync(1, 2);

        assertTrue(first.isSuccess());
        assertEquals(2, first.getBlocksProcessed());
        assertTrue(second.isSuccess());
        assertEquals(0, second.getBlocksProcessed());
        assertEquals(0, second.getTransactionsSaved());
        assertEquals(0, second.getLogsSaved());
        assertEquals(0, second.getTokenTransfersSaved());
        assertEquals(2L, second.getLastProcessedBlock());
        assertEquals(2L, blockProvider.count());
        assertEquals(2L, transactionProvider.count());
        assertEquals(1L, logProvider.count());
        assertEquals(1L, transferProvider.count());
        assertEquals(IndexerState.SYNCING, stateStore.state(IndexerState.ERROR));
    }

    @Test
    public void testReorganizationAtTipRollsBackAndReindexes() throws Exception {
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putBlock(block(2, "0xb2", "0xb1", 1_700_000_012L, "0xtx2"));
        rpc.putBlock(block(3, "0xb3", "0xb2", 1_700_000_024L, "0xtx3"));
        rpc.putReceipt(receipt("0xtx1", true));
        rpc.putReceipt(receipt("0xtx2", true,
                transferLog("0xtx2", ADDRESS_CONTRACT, 5)));
        rpc.putReceipt(receipt("0xtx3", true,
                transferLog("0xtx3", ADDRESS_CONTRACT, 7)));
        IndexingResult initial = indexer.sync(1, 3);
        assertTrue(initial.isSuccess());
        assertEquals(3L, transactionProvider.count());
        assertEquals(2L, transferProvider.count());

        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putBlock(block(2, "0xb2n", "0xb1", 1_700_000_030L, "0xtx2n"));
        rpc.putBlock(block(3, "0xb3n", "0xb2n", 1_700_000_040L, "0xtx3n"));
        rpc.putBlock(block(4, "0xb4", "0xb3n", 1_700_000_050L, "0xtx4"));
        rpc.putReceipt(receipt("0xtx1", true));
        rpc.putReceipt(receipt("0xtx2n", true,
                transferLog("0xtx2n", ADDRESS_CONTRACT, 15)));
        rpc.putReceipt(receipt("0xtx3n", false));
        rpc.putReceipt(receipt("0xtx4", true));

        IndexingResult result = indexer.syncFromLast();

        assertTrue(result.isSuccess());
        assertEquals(2, result.getBlocksRolledBack());
        assertEquals(2, result.getReorganizationsDetected());
        assertEquals(3, result.getBlocksProcessed());
        assertEquals(3, result.getTransactionsSaved());
        assertEquals(1, result.getLogsSaved());
        assertEquals(1, result.getTokenTransfersSaved());
        assertEquals(4L, result.getLastProcessedBlock());

        List<Block> blocks = blockProvider.findAll();
        assertEquals(4, blocks.size());
        assertEquals("0xb2n", blockProvider.findOneBy("blockNumber", 2L).get().getBlockHash());
        assertEquals("0xb3n", blockProvider.findOneBy("blockNumber", 3L).get().getBlockHash());
        assertEquals(4L, blockProvider.count());
        assertEquals("0xb1", blockProvider.findOneBy("blockNumber", 1L).get().getBlockHash());

        assertEquals(4L, transactionProvider.count());
        assertFalse(transactionProvider.existsBy("txHash", "0xtx2"));
        assertFalse(transactionProvider.existsBy("txHash", "0xtx3"));
        assertTrue(transactionProvider.existsBy("txHash", "0xtx2n"));
        assertTrue(transactionProvider.existsBy("txHash", "0xtx3n"));
        assertTrue(transactionProvider.existsBy("txHash", "0xtx4"));
        assertEquals("0xtx1", transactionProvider.findOneBy("txHash", "0xtx1").get().getTxHash());

        assertEquals(1L, transferProvider.count());
        assertEquals("0xtx2n", transferProvider.findAll().get(0).getTxHash());
        assertEquals(1L, logProvider.count());
        assertEquals("0xtx2n", logProvider.findAll().get(0).getTxHash());

        List<Reorganization> reorgs = reorganizationProvider.findAll();
        assertEquals(2, reorgs.size());
        assertEquals(Long.valueOf(2L), reorgs.get(0).getBlockNumber());
        assertEquals("0xb2", reorgs.get(0).getOldHash());
        assertEquals("0xb2n", reorgs.get(0).getNewHash());
        assertEquals(Long.valueOf(3L), reorgs.get(1).getBlockNumber());
        assertEquals("0xb3", reorgs.get(1).getOldHash());
        assertEquals("0xb3n", reorgs.get(1).getNewHash());
        assertEquals(Long.valueOf(4L), stateStore.load().get().getLastProcessedBlock());
    }

    @Test
    public void testReorganizationDetectedByParentHashOnExplicitSync() throws Exception {
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putBlock(block(2, "0xb2", "0xb1", 1_700_000_012L, "0xtx2"));
        rpc.putReceipt(receipt("0xtx1", true));
        rpc.putReceipt(receipt("0xtx2", true));
        assertTrue(indexer.sync(1, 2).isSuccess());

        rpc.putBlock(block(2, "0xb2n", "0xb1", 1_700_000_030L, "0xtx2n"));
        rpc.putBlock(block(3, "0xb3", "0xb2n", 1_700_000_040L, "0xtx3"));
        rpc.putReceipt(receipt("0xtx2n", true));
        rpc.putReceipt(receipt("0xtx3", true));

        IndexingResult result = indexer.sync(3, 3);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getBlocksRolledBack());
        assertEquals(1, result.getReorganizationsDetected());
        assertEquals(2, result.getBlocksProcessed());
        assertEquals(3L, result.getLastProcessedBlock());
        assertEquals("0xb1", blockProvider.findOneBy("blockNumber", 1L).get().getBlockHash());
        assertEquals("0xb2n", blockProvider.findOneBy("blockNumber", 2L).get().getBlockHash());
        assertEquals("0xb3", blockProvider.findOneBy("blockNumber", 3L).get().getBlockHash());
        assertFalse(transactionProvider.existsBy("txHash", "0xtx2"));
        assertTrue(transactionProvider.existsBy("txHash", "0xtx2n"));
        assertTrue(transactionProvider.existsBy("txHash", "0xtx3"));
        assertEquals(1L, reorganizationProvider.count());
        assertEquals(Long.valueOf(2L),
                reorganizationProvider.findAll().get(0).getBlockNumber());
    }

    @Test
    public void testNodeFailureReturnsFailureAfterRetries() {
        rpc.failBlockCallsAlways("node is unavailable");

        IndexingResult result = indexer.sync(1, 1);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("node is unavailable"));
        assertEquals(3, rpc.blockCalls.get());
        assertEquals(IndexerState.ERROR, stateStore.state(IndexerState.SYNCING));
        assertEquals(-1L, stateStore.lastProcessedBlock(-99L));
        assertEquals(null, stateStore.load().get().getLastProcessedBlock());
        assertEquals(0L, blockProvider.count());
    }

    @Test
    public void testTransientFailureIsRetriedSuccessfully() throws Exception {
        rpc.failNextBlockCalls(2);
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true));

        IndexingResult result = indexer.sync(1, 1);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getBlocksProcessed());
        assertEquals(3, rpc.blockCalls.get());
        assertEquals(1L, blockProvider.count());
        assertEquals(IndexerState.SYNCING, stateStore.state(IndexerState.ERROR));
    }

    @Test
    public void testChainHeadFailureInSyncFromLast() {
        rpc.failChainHeadAlways("head unavailable");

        IndexingResult result = indexer.syncFromLast();

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("head unavailable"));
        assertEquals(3, rpc.blockNumberCalls.get());
        assertEquals(IndexerState.ERROR, stateStore.state(IndexerState.SYNCING));
    }

    @Test
    public void testSyncFromLastSuccessAndEmpty() throws Exception {
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true));

        IndexingResult first = indexer.syncFromLast();
        IndexingResult second = indexer.syncFromLast();

        assertTrue(first.isSuccess());
        assertEquals(1, first.getBlocksProcessed());
        assertTrue(second.isSuccess());
        assertEquals(0, second.getBlocksProcessed());
        assertTrue(second.getMessage().contains("No new blocks"));
        assertEquals(1L, blockProvider.count());
    }

    @Test
    public void testReceiptsDisabledUsesGetLogs() throws Exception {
        EthereumConfig disabledConfig = new EthereumConfig(
                "http://localhost:8545", 1, 1, 10, 5, false, 3, 0L, 25L);
        IndexerService disabledIndexer = createIndexer(disabledConfig);
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.logs = Collections.singletonList(
                transferLog("0xtx1", ADDRESS_CONTRACT, 8));

        IndexingResult result = disabledIndexer.sync(1, 1);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getTransactionsSaved());
        assertEquals(1, result.getLogsSaved());
        assertEquals(1, result.getTokenTransfersSaved());
        assertEquals(0, rpc.receiptCalls.get());
        assertEquals(1, rpc.logCalls.get());
        Transaction tx = transactionProvider.findOneBy("txHash", "0xtx1").get();
        assertEquals(null, tx.getStatus());
        assertEquals(1L, logProvider.count());
        assertEquals(1L, transferProvider.count());
    }

    @Test
    public void testSyncStoresLongLogData() throws Exception {
        String longData = "0x" + "ab".repeat(2500);
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true,
                rawLog("0xtx1", ADDRESS_CONTRACT, longData)));

        IndexingResult result = indexer.sync(1, 1);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getLogsSaved());
        LogEvent event = logProvider.findAll().get(0);
        assertEquals(longData, event.getData());
        assertEquals(Long.valueOf(1L), stateStore.load().get().getLastProcessedBlock());
        assertEquals(IndexerState.SYNCING, stateStore.load().get().getStatus());
    }

    @Test
    public void testStartAndStopBackgroundIndexing() throws Exception {
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true));

        assertTrue(indexer.start());
        assertTrue(indexer.isRunning());
        assertFalse(indexer.start());

        long deadline = System.currentTimeMillis() + 5000L;
        while (System.currentTimeMillis() < deadline && stateStore.lastProcessedBlock(-1L) < 1L) {
            Thread.sleep(20L);
        }
        assertEquals(1L, blockProvider.count());
        assertTrue(stateStore.load().isPresent());
        assertEquals(Long.valueOf(1L), stateStore.load().get().getLastProcessedBlock());

        indexer.stop();
        assertFalse(indexer.isRunning());
        assertEquals(1L, blockProvider.count());
        assertTrue(rpc.blockNumberCalls.get() >= 1);
    }

    @Test
    public void testSyncAfterStopCanContinue() throws Exception {
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true));
        assertTrue(indexer.start());
        long deadline = System.currentTimeMillis() + 5000L;
        while (System.currentTimeMillis() < deadline && stateStore.lastProcessedBlock(-1L) < 1L) {
            Thread.sleep(20L);
        }
        indexer.stop();
        assertTrue(rpc.latestBlock.get() >= 1L);

        rpc.putBlock(block(2, "0xb2", "0xb1", 1_700_000_012L, "0xtx2"));
        rpc.putReceipt(receipt("0xtx2", true));
        IndexingResult result = indexer.syncFromLast();

        assertTrue(result.isSuccess());
        assertEquals(2L, blockProvider.count());
        assertEquals(2L, stateStore.lastProcessedBlock(-1L));
    }

    @Test
    public void testFactoryCreatesH2Indexer() {
        EthereumConfig ethConfig = new EthereumConfig(
                "http://localhost:8545", 1, 1, 10, 5, true, 2, 0L, 50L);
        try (IndexerService created = IndexerService.create(ethConfig, dbConfig)) {
            assertNotNull(created);
            IndexingResult result = created.sync(-1, 0);
            assertFalse(result.isSuccess());
            assertTrue(result.getMessage().contains("negative"));
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFactoryRejectsNullEthereumConfig() {
        IndexerService.create(null, dbConfig);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFactoryRejectsNullDatabaseConfig() {
        IndexerService.create(config, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testStateStoreRejectsNullProvider() {
        new IndexerStateStore(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testStateStoreRejectsNullState() {
        stateStore.save(1L, null);
    }

    @Test
    public void testChainIdMismatchRejected() throws Exception {
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true));
        rpc.chainId = 5L;

        IndexingResult rangeResult = indexer.sync(1, 1);
        IndexingResult headResult = indexer.syncFromLast();

        assertFalse(rangeResult.isSuccess());
        assertTrue(rangeResult.getMessage().contains("chain id mismatch"));
        assertEquals(0, blockProvider.count());
        assertFalse(headResult.isSuccess());
        assertTrue(headResult.getMessage().contains("chain id mismatch"));
        assertEquals(0, blockProvider.count());
        assertEquals(IndexerState.ERROR, stateStore.state(IndexerState.SYNCING));
    }

    @Test
    public void testMissingCanonicalBlockDoesNotTriggerRollback() throws Exception {
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putBlock(block(2, "0xb2", "0xb1", 1_700_000_012L, "0xtx2"));
        rpc.putReceipt(receipt("0xtx1", true));
        rpc.putReceipt(receipt("0xtx2", true));
        assertTrue(indexer.sync(1, 2).isSuccess());
        rpc.removeBlock(2L);

        IndexingResult result = indexer.syncFromLast();

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("Canonical block not found"));
        assertEquals(2L, blockProvider.count());
        assertEquals(2L, transactionProvider.count());
        assertEquals(0L, reorganizationProvider.count());
        assertEquals(IndexerState.ERROR, stateStore.state(IndexerState.SYNCING));
    }

    @Test
    public void testSyncFromLastUsesBatchAndSetsLagState() throws Exception {
        config.setBatchSize(1);
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putBlock(block(2, "0xb2", "0xb1", 1_700_000_012L, "0xtx2"));
        rpc.putBlock(block(3, "0xb3", "0xb2", 1_700_000_024L, "0xtx3"));
        rpc.putReceipt(receipt("0xtx1", true));
        rpc.putReceipt(receipt("0xtx2", true));
        rpc.putReceipt(receipt("0xtx3", true));

        IndexingResult first = indexer.syncFromLast();
        assertTrue(first.isSuccess());
        assertEquals(1L, first.getLastProcessedBlock());
        assertTrue(first.getMessage().contains("lagging"));
        assertEquals(IndexerState.LAG, stateStore.state(IndexerState.SYNCING));

        IndexingResult second = indexer.syncFromLast();
        assertTrue(second.isSuccess());
        assertEquals(2L, second.getLastProcessedBlock());
        assertEquals(IndexerState.LAG, stateStore.state(IndexerState.SYNCING));

        IndexingResult third = indexer.syncFromLast();
        assertTrue(third.isSuccess());
        assertEquals(3L, third.getLastProcessedBlock());
        assertTrue(third.getMessage().contains("Sync completed"));
        assertEquals(IndexerState.SYNCING, stateStore.state(IndexerState.ERROR));
        assertEquals(3L, blockProvider.count());
    }

    @Test
    public void testErc721TransferIsIndexed() throws Exception {
        String tokenContract = "0x" + "1".repeat(40);
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true,
                erc721TransferLog("0xtx1", tokenContract, 42L)));

        IndexingResult result = indexer.sync(1, 1);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getTokenTransfersSaved());
        TokenTransfer transfer = transferProvider.findAll().get(0);
        assertEquals(ADDRESS_FROM, transfer.getFromAddress());
        assertEquals(ADDRESS_TO, transfer.getToAddress());
        assertEquals(tokenContract, transfer.getContractAddress());
        assertEquals(0, BigDecimal.ONE.compareTo(transfer.getAmount()));
        assertNotNull(transfer.getTokenId());
        assertEquals(1L, tokenProvider.count());
        assertEquals(tokenContract, tokenProvider.findAll().get(0).getContractAddress());
    }

    @Test
    public void testReorgCleansOrphanTokenAndAnomalies() throws Exception {
        String tokenContract = "0x" + "9".repeat(40);
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true,
                transferLog("0xtx1", tokenContract, 10)));
        anomalyProvider.saveRecord(new Anomaly(EntityType.TRANSACTION, "0xtx1",
                AnomalyType.SUSPICIOUS_VOLUME, "tx anomaly"));
        anomalyProvider.saveRecord(new Anomaly(EntityType.ADDRESS, ADDRESS_FROM,
                AnomalyType.HIGH_FREQUENCY, "address anomaly"));
        assertTrue(indexer.sync(1, 1).isSuccess());
        assertEquals(1L, tokenProvider.count());
        assertEquals(2L, anomalyProvider.count());

        rpc.putBlock(block(1, "0xb1n", "0xgenesis", 1_700_000_010L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true));

        IndexingResult result = indexer.syncFromLast();

        assertTrue(result.isSuccess());
        assertEquals(1, result.getBlocksRolledBack());
        assertEquals(0L, tokenProvider.count());
        assertEquals(0L, anomalyProvider.count());
        assertEquals(1L, blockProvider.count());
        assertEquals("0xb1n", blockProvider.findAll().get(0).getBlockHash());
        assertFalse(transferProvider.existsBy("contractAddress", tokenContract));
    }

    @Test
    public void testIndexingResultGetters() {
        IndexingResult result = new IndexingResult(false, "oops", 1L, 2L, 3L,
                4, 5, 6, 7, 8, 9);

        assertFalse(result.isSuccess());
        assertEquals("oops", result.getMessage());
        assertEquals(1L, result.getFromBlock());
        assertEquals(2L, result.getToBlock());
        assertEquals(3L, result.getLastProcessedBlock());
        assertEquals(4, result.getBlocksProcessed());
        assertEquals(5, result.getTransactionsSaved());
        assertEquals(6, result.getLogsSaved());
        assertEquals(7, result.getTokenTransfersSaved());
        assertEquals(8, result.getBlocksRolledBack());
        assertEquals(9, result.getReorganizationsDetected());
        assertTrue(result.toString().contains("blocksProcessed=4"));
        assertTrue(IndexingResult.failure(1, 2, 3, "x").getMessage().contains("x"));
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
            transaction.put("from", ADDRESS_FROM);
            transaction.put("to", ADDRESS_TO);
            transaction.put("value", "0x10");
        }
        return node;
    }

    private JsonNode receipt(String txHash, boolean success, JsonNode... logs) {
        ObjectNode receipt = JSON.createObjectNode();
        receipt.put("transactionHash", txHash);
        receipt.put("status", success ? "0x1" : "0x0");
        ArrayNode logArray = receipt.putArray("logs");
        for (JsonNode log : logs) {
            logArray.add(log);
        }
        return receipt;
    }

    private JsonNode erc721TransferLog(String txHash, String contractAddress, long tokenId) {
        ObjectNode log = JSON.createObjectNode();
        log.put("transactionHash", txHash);
        log.put("address", contractAddress);
        ArrayNode topics = log.putArray("topics");
        topics.add(EthereumMapper.ERC20_TRANSFER_TOPIC);
        topics.add("0x" + "0".repeat(24) + ADDRESS_FROM.substring(2));
        topics.add("0x" + "0".repeat(24) + ADDRESS_TO.substring(2));
        topics.add("0x" + "0".repeat(64 - Long.toHexString(tokenId).length())
                + Long.toHexString(tokenId));
        log.put("data", "0x");
        return log;
    }

    private JsonNode rawLog(String txHash, String contractAddress, String data) {
        ObjectNode log = JSON.createObjectNode();
        log.put("transactionHash", txHash);
        log.put("address", contractAddress);
        ArrayNode topics = log.putArray("topics");
        topics.add("0x" + "f".repeat(64));
        log.put("data", data);
        return log;
    }

    private JsonNode transferLog(String txHash, String contractAddress, long amount) {
        ObjectNode log = JSON.createObjectNode();
        log.put("transactionHash", txHash);
        log.put("address", contractAddress);
        ArrayNode topics = log.putArray("topics");
        topics.add(EthereumMapper.ERC20_TRANSFER_TOPIC);
        topics.add("0x" + "0".repeat(24) + ADDRESS_FROM.substring(2));
        topics.add("0x" + "0".repeat(24) + ADDRESS_TO.substring(2));
        log.put("data", "0x" + "0".repeat(64 - Long.toHexString(amount).length())
                + Long.toHexString(amount));
        return log;
    }

    private static class StubRpcClient implements IEthereumRpcClient {

        private final Map<Long, JsonNode> blocks = new ConcurrentHashMap<>();
        private final Map<String, JsonNode> receipts = new ConcurrentHashMap<>();
        private final Queue<RpcException> nextBlockFailures = new ConcurrentLinkedQueue<>();
        private final AtomicLong latestBlock = new AtomicLong(0L);
        private final AtomicInteger blockCalls = new AtomicInteger();
        private final AtomicInteger blockNumberCalls = new AtomicInteger();
        private final AtomicInteger receiptCalls = new AtomicInteger();
        private final AtomicInteger logCalls = new AtomicInteger();
        private volatile RpcException persistentBlockFailure;
        private volatile RpcException persistentHeadFailure;
        private volatile List<JsonNode> logs = Collections.emptyList();
        private volatile long chainId = 1L;

        private void putBlock(JsonNode block) {
            String hexNumber = block.get("number").asText();
            long number = EthereumHex.toLong(hexNumber);
            blocks.put(number, block);
            latestBlock.accumulateAndGet(number, Math::max);
        }

        private void putReceipt(JsonNode receipt) {
            receipts.put(receipt.get("transactionHash").asText(), receipt);
        }

        private void removeBlock(long number) {
            blocks.remove(number);
        }

        private void failNextBlockCalls(int count) {
            for (int i = 0; i < count; i++) {
                nextBlockFailures.add(new RpcException("temporary block failure"));
            }
        }

        private void failBlockCallsAlways(String message) {
            persistentBlockFailure = new RpcException(message);
        }

        private void failChainHeadAlways(String message) {
            persistentHeadFailure = new RpcException(message);
        }

        @Override
        public long getChainId() {
            return chainId;
        }

        @Override
        public long getBlockNumber() {
            blockNumberCalls.incrementAndGet();
            if (persistentHeadFailure != null) {
                throw persistentHeadFailure;
            }
            return latestBlock.get();
        }

        @Override
        public Optional<JsonNode> getBlockByNumber(long blockNumber, boolean fullTransactions) {
            blockCalls.incrementAndGet();
            RpcException failure = nextBlockFailures.poll();
            if (failure == null) {
                failure = persistentBlockFailure;
            }
            if (failure != null) {
                throw failure;
            }
            return Optional.ofNullable(blocks.get(blockNumber));
        }

        @Override
        public Optional<JsonNode> getBlockByHash(String blockHash, boolean fullTransactions) {
            for (JsonNode block : blocks.values()) {
                if (blockHash.equals(block.get("hash").asText())) {
                    return Optional.of(block);
                }
            }
            return Optional.empty();
        }

        @Override
        public Optional<JsonNode> getTransactionReceipt(String transactionHash) {
            receiptCalls.incrementAndGet();
            return Optional.ofNullable(receipts.get(transactionHash));
        }

        @Override
        public List<JsonNode> getLogs(long fromBlock, long toBlock, String address) {
            logCalls.incrementAndGet();
            return new ArrayList<>(logs);
        }
    }
}
