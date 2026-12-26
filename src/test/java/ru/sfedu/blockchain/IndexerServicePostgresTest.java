package ru.sfedu.blockchain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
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
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DatabaseProviderFactory;
import ru.sfedu.blockchain.db.DbConnectionFactory;
import ru.sfedu.blockchain.db.DbPlatform;
import ru.sfedu.blockchain.db.IQueryProvider;
import ru.sfedu.blockchain.eth.EthereumConfig;
import ru.sfedu.blockchain.eth.EthereumHex;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.indexer.IndexerService;
import ru.sfedu.blockchain.indexer.IndexerStateStore;
import ru.sfedu.blockchain.indexer.IndexingResult;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class IndexerServicePostgresTest extends TestBase {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String[] TABLES = {
            "tokentransfer", "logevent", "token", "transaction", "address", "block",
            "anomaly", "reorganization", "indexerstatus"
    };
    private static final String ADDRESS_FROM = "0x" + "1".repeat(40);
    private static final String ADDRESS_TO = "0x" + "2".repeat(40);
    private static final String ADDRESS_CONTRACT = "0x" + "a".repeat(40);
    private static final String ADDRESS_CONTRACT_NEW = "0x" + "b".repeat(40);

    private static EmbeddedPostgres postgres;

    private DatabaseConfig dbConfig;
    private StubRpcClient rpc;
    private EthereumConfig config;
    private IndexerStateStore stateStore;
    private IndexerService indexer;
    private IQueryProvider<Block> blockProvider;
    private IQueryProvider<Transaction> transactionProvider;
    private IQueryProvider<LogEvent> logProvider;
    private IQueryProvider<TokenTransfer> transferProvider;
    private IQueryProvider<Reorganization> reorganizationProvider;
    private IQueryProvider<Address> addressProvider;
    private IQueryProvider<Token> tokenProvider;
    private IQueryProvider<Anomaly> anomalyProvider;

    @BeforeClass
    public static void startPostgres() throws IOException {
        postgres = EmbeddedPostgres.builder().start();
    }

    @AfterClass
    public static void stopPostgres() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }

    @Before
    public void setUp() throws SQLException {
        dbConfig = new DatabaseConfig(DbPlatform.POSTGRES,
                postgres.getJdbcUrl("postgres", "postgres"), "postgres", "postgres");
        try (Connection connection = DbConnectionFactory.open(dbConfig);
             Statement statement = connection.createStatement()) {
            for (String table : TABLES) {
                statement.execute("DROP TABLE IF EXISTS \"" + table + "\" CASCADE");
            }
        }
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
        indexer = new IndexerService(rpc, new EthereumMapper(), blockProvider,
                transactionProvider, logProvider, transferProvider,
                reorganizationProvider, stateStore, config,
                addressProvider, tokenProvider, anomalyProvider);
    }

    @After
    public void tearDown() {
        if (indexer != null) {
            indexer.close();
        }
    }

    @Test
    public void testSyncWithForeignKeysPersistsGraph() {
        rpc.putBlock(block(1, "0xb1", "0xgenesis", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true, transferLog("0xtx1", ADDRESS_CONTRACT, 10)));

        IndexingResult result = indexer.sync(1, 1);

        assertTrue(result.isSuccess());
        assertEquals(1, result.getBlocksProcessed());
        assertEquals(1, result.getTransactionsSaved());
        assertEquals(1, result.getLogsSaved());
        assertEquals(1, result.getTokenTransfersSaved());
        assertEquals(1L, blockProvider.count());
        assertEquals(1L, transactionProvider.count());
        assertEquals(1L, logProvider.count());
        assertEquals(1L, tokenProvider.count());
        assertEquals(1L, transferProvider.count());

        Token token = tokenProvider.findAll().get(0);
        TokenTransfer transfer = transferProvider.findAll().get(0);
        assertEquals(ADDRESS_CONTRACT, token.getContractAddress());
        assertEquals(token.getId(), transfer.getTokenId());
        assertEquals(ADDRESS_CONTRACT, transfer.getContractAddress());
        assertEquals(ADDRESS_FROM, transfer.getFromAddress());
        assertEquals(ADDRESS_TO, transfer.getToAddress());
        assertEquals("0xtx1", transfer.getTxHash());
        LogEvent event = logProvider.findAll().get(0);
        assertEquals("0xtx1", event.getTxHash());
        assertEquals(ADDRESS_CONTRACT, event.getContractAddress());
        Transaction transaction = transactionProvider.findAll().get(0);
        assertEquals(Long.valueOf(1L), transaction.getBlockNumber());
        assertEquals(Boolean.TRUE, transaction.getStatus());
        assertEquals(ADDRESS_FROM, transaction.getFromAddress());
        assertEquals(ADDRESS_TO, transaction.getToAddress());
        assertEquals(3L, addressProvider.count());
        assertEquals(Boolean.TRUE,
                addressProvider.findOneBy("address", ADDRESS_CONTRACT).get().getContract());
        assertFalse(addressProvider.findOneBy("address", ADDRESS_FROM).get().isContract());
        assertTrue(addressProvider.existsBy("address", ADDRESS_TO));

        IndexingResult second = indexer.syncFromLast();

        assertTrue(second.isSuccess());
        assertTrue(second.getMessage().contains("No new blocks"));
        assertEquals(1L, blockProvider.count());
        assertEquals(1L, transferProvider.count());
    }

    @Test
    public void testReorgCleansDependentRowsUnderForeignKeys() {
        rpc.putBlock(block(0, "0xb0", "0xgenesis", 1_699_999_988L));
        rpc.putBlock(block(1, "0xb1", "0xb0", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true, transferLog("0xtx1", ADDRESS_CONTRACT, 10)));
        assertTrue(indexer.sync(0, 1).isSuccess());
        assertEquals(2L, blockProvider.count());
        assertEquals(1L, tokenProvider.count());
        assertEquals(1L, transferProvider.count());
        assertTrue(addressProvider.existsBy("address", ADDRESS_CONTRACT));
        anomalyProvider.saveRecord(new Anomaly(
                EntityType.TRANSACTION, "0xtx1",
                AnomalyType.SUSPICIOUS_VOLUME, "tx anomaly"));
        assertEquals(1L, anomalyProvider.count());

        rpc.putBlock(block(1, "0xb1-new", "0xb0", 1_700_000_012L, "0xtx2"));
        rpc.putReceipt(receipt("0xtx2", true,
                transferLog("0xtx2", ADDRESS_CONTRACT_NEW, 20)));

        IndexingResult result = indexer.syncFromLast();

        assertTrue(result.isSuccess());
        assertEquals(1, result.getBlocksRolledBack());
        assertEquals(1, result.getReorganizationsDetected());
        assertEquals(1L, result.getLastProcessedBlock());
        assertEquals(2L, blockProvider.count());
        assertEquals("0xb1-new", blockProvider.findOneBy("blockNumber", 1L).get().getBlockHash());
        assertEquals(1L, transactionProvider.count());
        assertEquals("0xtx2", transactionProvider.findAll().get(0).getTxHash());
        assertEquals(1L, tokenProvider.count());
        assertEquals(ADDRESS_CONTRACT_NEW, tokenProvider.findAll().get(0).getContractAddress());
        assertEquals(1L, transferProvider.count());
        assertEquals(ADDRESS_CONTRACT_NEW, transferProvider.findAll().get(0).getContractAddress());
        assertEquals(1L, logProvider.count());
        assertEquals(0L, anomalyProvider.count());
        assertEquals(1L, reorganizationProvider.count());
        Reorganization reorganization = reorganizationProvider.findAll().get(0);
        assertEquals(Long.valueOf(1L), reorganization.getBlockNumber());
        assertEquals("0xb1", reorganization.getOldHash());
        assertEquals("0xb1-new", reorganization.getNewHash());
        assertEquals(1L, stateStore.lastProcessedBlock(-1L));
        assertFalse(tokenProvider.existsBy("contractAddress", ADDRESS_CONTRACT));
        assertFalse(addressProvider.existsBy("address", ADDRESS_CONTRACT));
        assertTrue(addressProvider.existsBy("address", ADDRESS_CONTRACT_NEW));
        assertEquals(3L, addressProvider.count());
    }

    @Test
    public void testRepeatedReorgAtSameHeightSucceedsUnderForeignKeys() {
        rpc.putBlock(block(0, "0xb0", "0xgenesis", 1_699_999_988L));
        rpc.putBlock(block(1, "0xb1", "0xb0", 1_700_000_000L, "0xtx1"));
        rpc.putReceipt(receipt("0xtx1", true));
        assertTrue(indexer.sync(0, 1).isSuccess());
        rpc.putBlock(block(1, "0xb1-new", "0xb0", 1_700_000_012L, "0xtx2"));
        rpc.putReceipt(receipt("0xtx2", true));
        assertTrue(indexer.syncFromLast().isSuccess());

        rpc.putBlock(block(1, "0xb1-newer", "0xb0", 1_700_000_024L, "0xtx3"));
        rpc.putReceipt(receipt("0xtx3", true));
        IndexingResult result = indexer.syncFromLast();

        assertTrue(result.isSuccess());
        assertEquals(1, result.getBlocksRolledBack());
        assertEquals("0xb1-newer",
                blockProvider.findOneBy("blockNumber", 1L).get().getBlockHash());
        assertEquals("0xtx3", transactionProvider.findAll().get(0).getTxHash());
        assertEquals(1L, reorganizationProvider.count());
        Reorganization reorganization = reorganizationProvider.findAll().get(0);
        assertEquals("0xb1-new", reorganization.getOldHash());
        assertEquals("0xb1-newer", reorganization.getNewHash());
        assertEquals(1L, stateStore.lastProcessedBlock(-1L));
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

    private JsonNode transferLog(String txHash, String contractAddress, long amount) {
        ObjectNode log = JSON.createObjectNode();
        log.put("transactionHash", txHash);
        log.put("address", contractAddress);
        ArrayNode topics = log.putArray("topics");
        topics.add(EthereumMapper.ERC20_TRANSFER_TOPIC);
        topics.add("0x" + "0".repeat(24) + ADDRESS_FROM.substring(2));
        topics.add("0x" + "0".repeat(24) + ADDRESS_TO.substring(2));
        String hexAmount = Long.toHexString(amount);
        log.put("data", "0x" + "0".repeat(64 - hexAmount.length()) + hexAmount);
        return log;
    }

    private static class StubRpcClient implements IEthereumRpcClient {

        private final Map<Long, JsonNode> blocks = new ConcurrentHashMap<>();
        private final Map<String, JsonNode> receipts = new ConcurrentHashMap<>();
        private final AtomicLong latestBlock = new AtomicLong(0L);

        private void putBlock(JsonNode block) {
            long number = EthereumHex.toLong(block.get("number").asText());
            blocks.put(number, block);
            latestBlock.accumulateAndGet(number, Math::max);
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
            return latestBlock.get();
        }

        @Override
        public Optional<JsonNode> getBlockByNumber(long blockNumber, boolean fullTransactions) {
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
            return Optional.ofNullable(receipts.get(transactionHash));
        }

        @Override
        public List<JsonNode> getLogs(long fromBlock, long toBlock, String address) {
            return Collections.emptyList();
        }
    }
}
