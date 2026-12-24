package ru.sfedu.blockchain;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.log4j.AppenderSkeleton;
import org.apache.log4j.Logger;
import org.apache.log4j.spi.LoggingEvent;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Reorganization;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;
import ru.sfedu.blockchain.beans.enums.IndexerState;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.dataprovider.IDataProvider;
import ru.sfedu.blockchain.dataprovider.DataProviderFactory;
import ru.sfedu.blockchain.dataprovider.ProviderType;
import ru.sfedu.blockchain.eth.EthereumConfig;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.eth.RpcException;
import ru.sfedu.blockchain.history.MongoHistoryRepository;
import ru.sfedu.blockchain.indexer.IndexingResult;
import ru.sfedu.blockchain.service.AddressSummary;
import ru.sfedu.blockchain.service.BlockRange;
import ru.sfedu.blockchain.service.IBlockchainService;
import ru.sfedu.blockchain.service.IndexerSpeed;
import ru.sfedu.blockchain.service.TimeRange;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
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

public class AppTest extends TestBase {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ADDR_A = "0x" + "a".repeat(40);
    private static final String ADDR_B = "0x" + "b".repeat(40);
    private static final String ADDR_CONTRACT = "0x" + "c".repeat(40);
    private static final String HASH_BLOCK = "0x" + "1".repeat(64);
    private static final String HASH_PARENT = "0x" + "0".repeat(64);
    private static final String HASH_TX = "0x" + "2".repeat(64);

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private StubService service;
    private StubRpc rpc;
    private EthereumConfig ethConfig;
    private App app;

    @Before
    public void setUp() {
        service = new StubService();
        rpc = new StubRpc();
        ethConfig = new EthereumConfig("http://localhost:8545", 1L, 1L, 10,
                5, true, 1, 0L, 1L);
        app = new App(service, rpc, new EthereumMapper(), ethConfig);
    }

    @After
    public void tearDown() {
        System.clearProperty(Constants.DATA_DIR_PROPERTY);
        System.clearProperty(Constants.DB_PLATFORM_PROPERTY);
        System.clearProperty(Constants.DB_URL_PROPERTY);
        System.clearProperty(Constants.DB_USER_PROPERTY);
        System.clearProperty(Constants.DB_PASSWORD_PROPERTY);
        System.clearProperty(Constants.MONGO_URI_PROPERTY);
        System.clearProperty(Constants.MONGO_DATABASE_PROPERTY);
        System.clearProperty(Constants.MONGO_COLLECTION_PROPERTY);
        System.clearProperty(Constants.ACTOR_PROPERTY);
    }

    @Test
    public void testHelpAndVersion() {
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{"--help"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{"help"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{"--version"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{"-h"}));
    }

    @Test
    public void testUsageErrors() {
        assertEquals(App.EXIT_USAGE, app.run(new String[0]));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{"--provider", "csv"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{"--provider", "unknown", "--command", "list"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{"--provider", "service", "--command", "unknown"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{"--provider", "csv", "--command", "list", "--bad", "x"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{"--provider", "csv", "--command", "list", "extra"}));
    }

    @Test
    public void testOutputFormatTableByDefault() {
        CapturingAppender appender = attachAppender();
        try {
            assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                    "--provider", "service", "--command", "block", "--number", "5"}));

            String data = appender.lastMessage("Data:");
            assertNotNull(data);
            assertTrue(data.contains("+---"));
            assertTrue(data.contains("| blockNumber"));
            assertTrue(data.contains("| 5 "));
        } finally {
            detachAppender(appender);
        }
    }

    @Test
    public void testOutputFormatJsonAndAlias() {
        CapturingAppender appender = attachAppender();
        try {
            assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                    "--provider", "service", "--command", "address", "--address", ADDR_A,
                    "--format", "json"}));

            String data = appender.lastMessage("Data:");
            assertNotNull(data);
            assertTrue(data.startsWith("Data: {"));
            assertTrue(data.contains("\"firstSeen\":\"2026-01-01T10:00:00\""));
            assertTrue(data.contains("\"lastActive\":\"2026-01-01T11:00:00\""));
            assertFalse(data.contains("AddressSummary{"));

            assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                    "--provider", "service", "--command", "block", "--number", "5",
                    "-f", "TABLE"}));
            String table = appender.lastMessage("Data:");
            assertNotNull(table);
            assertTrue(table.contains("+---"));
        } finally {
            detachAppender(appender);
        }
    }

    @Test
    public void testOutputFormatInvalidNegative() {
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "block", "--number", "5",
                "--format", "yaml"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{"--format"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "block", "--number", "5",
                "-f"}));
    }

    @Test
    public void testEthReceiptFormattedAsTable() {
        rpc.putReceipt(HASH_TX, JSON.createObjectNode().put("transactionHash", HASH_TX)
                .put("status", "0x1"));
        CapturingAppender appender = attachAppender();
        try {
            assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                    "--provider", "eth", "--command", "tx", "--hash", HASH_TX,
                    "--format", "table"}));

            String receipt = appender.lastMessage("Receipt:");
            assertNotNull(receipt);
            assertTrue(receipt.contains("| transactionHash"));
            assertTrue(receipt.contains(HASH_TX));
            assertTrue(receipt.contains("status"));
        } finally {
            detachAppender(appender);
        }
    }

    private static CapturingAppender attachAppender() {
        CapturingAppender appender = new CapturingAppender();
        Logger.getLogger(App.class).addAppender(appender);
        return appender;
    }

    private static void detachAppender(CapturingAppender appender) {
        Logger.getLogger(App.class).removeAppender(appender);
    }

    @Test
    public void testCsvCrudLifecycle() throws IOException {
        Path directory = temporaryFolder.newFolder("csv-data").toPath();
        System.setProperty(Constants.DATA_DIR_PROPERTY, directory.toString());

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "csv", "--command", "create", "--entity", "Block",
                "--args", "blockNumber=7,blockHash=" + HASH_BLOCK
                        + ",parentHash=" + HASH_PARENT
                        + ",timestamp=2026-01-01T10:00:00,txCount=2"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "csv", "--command", "list", "--entity", "Block"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "csv", "--command", "read", "--entity", "Block", "--id", "1"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "csv", "--command", "update", "--entity", "Block",
                "--id", "1", "--args", "txCount=9"}));

        IDataProvider<Block> provider = DataProviderFactory.create(ProviderType.CSV, Block.class);
        try {
            Block stored = provider.getRecordById(1L).get();
            assertEquals(Long.valueOf(7L), stored.getBlockNumber());
            assertEquals(HASH_BLOCK, stored.getBlockHash());
            assertEquals(Integer.valueOf(9), stored.getTxCount());
            assertEquals(LocalDateTime.of(2026, 1, 1, 10, 0), stored.getTimestamp());
        } finally {
            provider.close();
        }

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "csv", "--command", "delete", "--entity", "Block", "--id", "1"}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "csv", "--command", "read", "--entity", "Block", "--id", "1"}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "csv", "--command", "delete", "--entity", "Block", "--id", "1"}));
    }

    @Test
    public void testXmlCrudWithEnumAddressAndErrors() throws IOException {
        Path directory = temporaryFolder.newFolder("xml-data").toPath();
        System.setProperty(Constants.DATA_DIR_PROPERTY, directory.toString());

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "xml", "--command", "create", "--entity", "Address",
                "--args", "address=" + ADDR_A + ",contract=true,balance=12.5"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "xml", "--command", "create", "--entity", "Anomaly",
                "--args", "entityType=TRANSACTION,entityId=" + HASH_TX
                        + ",anomalyType=HIGH_FREQUENCY,description=test anomaly"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "xml", "--command", "list", "--entity", "Anomaly"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "xml", "--command", "read", "--entity", "Address", "--id", "1"}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "xml", "--command", "read", "--entity", "Address", "--id", "99"}));

        IDataProvider<Address> provider = DataProviderFactory.create(ProviderType.XML, Address.class);
        try {
            Address stored = provider.findAll().get(0);
            assertEquals(ADDR_A, stored.getAddress());
            assertEquals(Boolean.TRUE, stored.getContract());
            assertEquals(0, new BigDecimal("12.5").compareTo(stored.getBalance()));
        } finally {
            provider.close();
        }

        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "xml", "--command", "create", "--entity", "Address",
                "--args", "unknownField=1"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "xml", "--command", "create", "--entity", "Address",
                "--args", "balance=not-a-number"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "xml", "--command", "create", "--entity", "Unknown",
                "--args", "x=1"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "xml", "--command", "create", "--entity", "Address"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "xml", "--command", "create", "--entity", "Address",
                "--args", "id=5"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "xml", "--command", "read", "--entity", "Address", "--id", "0"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "xml", "--command", "read", "--entity", "Address", "--id", "abc"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "xml", "--command", "update", "--entity", "Anomaly", "--id", "1",
                "--args", "anomalyType=WRONG"}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "xml", "--command", "update", "--entity", "Address",
                "--id", "77", "--args", "balance=1"}));
    }

    @Test
    public void testDbCrudLifecycle() throws IOException {
        String url = "jdbc:h2:mem:cli_db_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        System.setProperty(Constants.DB_PLATFORM_PROPERTY, "h2");
        System.setProperty(Constants.DB_URL_PROPERTY, url);
        System.setProperty(Constants.DB_USER_PROPERTY, "blockchain");
        System.setProperty(Constants.DB_PASSWORD_PROPERTY, "blockchain");

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "db", "--command", "create", "--entity", "Address",
                "--args", "address=" + ADDR_B + ",contract=false,balance=100"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "db", "--command", "list", "--entity", "Address"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "db", "--command", "update", "--entity", "Address",
                "--id", "1", "--args", "balance=250,contract=true"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "db", "--command", "read", "--entity", "Address", "--id", "1"}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "db", "--command", "read", "--entity", "Address", "--id", "100"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "db", "--command", "delete", "--entity", "Address", "--id", "1"}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "db", "--command", "read", "--entity", "Address", "--id", "1"}));
    }

    @Test
    public void testDbCrudConnectionFailureReturnsFailure() {
        System.setProperty(Constants.DB_PLATFORM_PROPERTY, "h2");
        System.setProperty(Constants.DB_URL_PROPERTY, "jdbc:h2:tcp://127.0.0.1:1/blockchain");
        System.setProperty(Constants.DB_USER_PROPERTY, "blockchain");
        System.setProperty(Constants.DB_PASSWORD_PROPERTY, "blockchain");

        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "db", "--command", "list", "--entity", "Block"}));
    }

    @Test
    public void testHistoryRecordingAndCommands() throws IOException {
        MongoServer server = new MongoServer(new MemoryBackend());
        try {
            System.setProperty(Constants.MONGO_URI_PROPERTY, server.bindAndGetConnectionString());
            Path directory = temporaryFolder.newFolder("history-data").toPath();
            System.setProperty(Constants.DATA_DIR_PROPERTY, directory.toString());

            assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                    "--provider", "csv", "--command", "create", "--entity", "Block",
                    "--args", "blockNumber=1,blockHash=" + HASH_BLOCK, "--history"}));
            assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                    "--provider", "csv", "--command", "update", "--entity", "Block",
                    "--id", "1", "--args", "txCount=4", "--history"}));
            assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                    "--provider", "csv", "--command", "delete", "--entity", "Block",
                    "--id", "1", "--history"}));

            String historyId;
            try (MongoHistoryRepository repository = new MongoHistoryRepository(
                    System.getProperty(Constants.MONGO_URI_PROPERTY),
                    Constants.DEFAULT_MONGO_DATABASE, Constants.DEFAULT_MONGO_COLLECTION)) {
                repository.init();
                List<HistoryContent> records = repository.findAll();
                assertEquals(3, records.size());
                assertTrue(records.stream().allMatch(item -> "Block".equals(item.getClassName())));
                assertTrue(records.stream().allMatch(
                        item -> Constants.DEFAULT_ACTOR.equals(item.getActor())));
                assertTrue(records.stream().allMatch(item -> Status.SUCCESS == item.getStatus()));
                assertTrue(records.stream().anyMatch(
                        item -> "deleteRecord".equals(item.getMethodName())));
                assertTrue(records.stream().anyMatch(item -> item.getObject() != null
                        && ((Number) item.getObject().get("id")).longValue() == 1L));
                historyId = records.get(0).getId();
            }

            CapturingAppender appender = attachAppender();
            try {
                assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                        "--provider", "history", "--command", "list", "--entity", "Block",
                        "--actor", "system", "--status", "SUCCESS"}));
                String list = appender.lastMessage("History (3):");
                assertNotNull(list);
                assertTrue(list.contains(historyId));

                assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                        "--provider", "history", "--command", "read", "--id", historyId,
                        "--format", "json"}));
                String record = appender.lastMessage("History record:");
                assertNotNull(record);
                assertTrue(record.contains("\"methodName\""));

                assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                        "--provider", "history", "--command", "count"}));
                assertNotNull(appender.lastMessage("History records: 3"));
            } finally {
                detachAppender(appender);
            }

            assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                    "--provider", "history", "--command", "read", "--id", "missing"}));
            assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                    "--provider", "history", "--command", "delete", "--id", "missing"}));
            assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                    "--provider", "history", "--command", "delete", "--id", historyId}));

            try (MongoHistoryRepository repository = new MongoHistoryRepository(
                    System.getProperty(Constants.MONGO_URI_PROPERTY),
                    Constants.DEFAULT_MONGO_DATABASE, Constants.DEFAULT_MONGO_COLLECTION)) {
                repository.init();
                assertEquals(2, repository.count());
            }

            assertEquals(App.EXIT_USAGE, app.run(new String[]{
                    "--provider", "history", "--command", "list", "--status", "INVALID"}));
            assertEquals(App.EXIT_USAGE, app.run(new String[]{
                    "--provider", "history", "--command", "read"}));
            assertEquals(App.EXIT_USAGE, app.run(new String[]{
                    "--provider", "history", "--command", "unknown"}));
            assertEquals(App.EXIT_USAGE, app.run(new String[]{
                    "--provider", "history", "--command", "list", "--entity", "Unknown"}));
            assertEquals(App.EXIT_USAGE, app.run(new String[]{
                    "--provider", "csv", "--command", "list", "--entity", "Block", "--history"}));
        } finally {
            server.shutdownNow();
        }
    }

    @Test
    public void testServiceSyncPositiveAndNegative() {
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "sync"}));
        assertEquals(1, service.syncFromLastCalls);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--from", "10", "--to", "20"}));
        assertNotNull(service.lastRange);
        assertEquals(10L, service.lastRange.getFromBlock());
        assertEquals(20L, service.lastRange.getToBlock());

        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--from", "10"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--to", "20"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--from", "20", "--to", "10"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--from", "-1", "--to", "5"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--iterations", "2"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--follow", "--from", "1", "--to", "2"}));

        service.syncFromLastResult = OperationResult.notFound("nothing to sync");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "sync"}));
        service.syncFromLastResult = OperationResult.success(syncResult());
        service.syncResult = OperationResult.error("range sync failed");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--from", "1", "--to", "2"}));
    }

    @Test
    public void testServiceFollowMode() {
        int before = service.syncFromLastCalls;

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--follow", "--iterations", "2"}));
        assertEquals(before + 2, service.syncFromLastCalls);

        service.syncFromLastResult = OperationResult.error("rpc failed");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "sync", "--follow", "--iterations", "2"}));
    }

    @Test
    public void testServiceLifecycleAndStatus() {
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "start"}));
        assertEquals(1, service.startCalls);
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "stop"}));
        assertEquals(1, service.stopCalls);
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "status"}));

        service.statusResult = OperationResult.notFound("no status");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "status"}));

        service.startResult = OperationResult.error("start failed");
        service.stopResult = OperationResult.error("stop failed");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "start"}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "stop"}));
    }

    @Test
    public void testServiceQueryCommandsPositive() {
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "block", "--number", "5"}));
        assertEquals(Long.valueOf(5L), service.lastBlockNumber);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "block", "--hash", HASH_BLOCK}));
        assertEquals(HASH_BLOCK, service.lastBlockHash);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "tx", "--hash", HASH_TX}));
        assertEquals(HASH_TX, service.lastTxHash);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "address", "--address", ADDR_A}));
        assertEquals(ADDR_A, service.lastSummaryAddress);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "address", "--top", "3"}));
        assertEquals(Integer.valueOf(3), service.lastTopLimit);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "top", "--limit", "2"}));
        assertEquals(Integer.valueOf(2), service.lastTopLimit);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "transactions", "--address", ADDR_A}));
        assertEquals(ADDR_A, service.lastTransactionsAddress);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "tokens"}));
        assertEquals(1, service.tokensCalls);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "transfers", "--address", ADDR_A}));
        assertEquals(ADDR_A, service.lastTransfersAddress);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "logs", "--contract", ADDR_CONTRACT}));
        assertEquals(ADDR_CONTRACT, service.lastLogsContract);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "anomalies"}));
        assertEquals(1, service.anomaliesCalls);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "anomalies", "--detect"}));
        assertEquals(1, service.detectCalls);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "reorgs"}));
        assertEquals(1, service.reorgsCalls);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "service", "--command", "speed",
                "--from", "2026-01-01T10:00:00", "--to", "2026-01-01T11:00:00"}));
        assertNotNull(service.lastTimeRange);
        assertEquals(LocalDateTime.of(2026, 1, 1, 10, 0), service.lastTimeRange.getFrom());
        assertEquals(LocalDateTime.of(2026, 1, 1, 11, 0), service.lastTimeRange.getTo());
    }

    @Test
    public void testServiceQueryCommandsNegative() {
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "block"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "block", "--number", "1", "--hash", HASH_BLOCK}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "block", "--number", "-1"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "block", "--number", "abc"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "block", "--hash", "0x123"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "tx", "--hash", "bad"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "transactions", "--address", "bad"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "transfers", "--address", "bad"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "logs", "--contract", "bad"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "address", "--address", ADDR_A, "--top", "1"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "address"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "address", "--top", "0"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "speed", "--from", "bad", "--to", "bad"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "speed",
                "--from", "2026-01-01T12:00:00", "--to", "2026-01-01T11:00:00"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "service", "--command", "speed", "--from", "2026-01-01T10:00:00"}));

        service.blockResult = OperationResult.notFound("block not found");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "block", "--number", "5"}));
        service.blockResult = OperationResult.success(block());
        service.findBlockResult = OperationResult.notFound("hash not found");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "block", "--hash", HASH_BLOCK}));
        service.txResult = OperationResult.notFound("tx not found");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "tx", "--hash", HASH_TX}));
        service.summaryResult = OperationResult.notFound("address not found");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "address", "--address", ADDR_A}));
        service.topResult = OperationResult.error("top failed");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "address", "--top", "3"}));
        service.tokensResult = OperationResult.error("tokens failed");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "tokens"}));
        service.anomaliesResult = OperationResult.error("anomalies failed");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "anomalies"}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "anomalies", "--detect"}));
        service.reorgsResult = OperationResult.error("reorgs failed");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "reorgs"}));
        service.speedResult = OperationResult.error("speed failed");
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "speed",
                "--from", "2026-01-01T10:00:00", "--to", "2026-01-01T11:00:00"}));
    }

    @Test
    public void testServiceRuntimeFailure() {
        service.failStatus = true;

        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "service", "--command", "status"}));
    }

    @Test
    public void testEthPositiveCommands() {
        rpc.head = 123L;
        rpc.chainId = 1L;
        rpc.putBlock(5L, blockJson(5L, HASH_BLOCK, HASH_PARENT, 1_700_000_000L));
        rpc.putReceipt(HASH_TX, JSON.createObjectNode().put("transactionHash", HASH_TX)
                .put("status", "0x1"));
        ObjectNode log = JSON.createObjectNode();
        log.put("transactionHash", HASH_TX);
        log.put("address", ADDR_CONTRACT);
        ArrayNode topics = log.putArray("topics");
        topics.add(EthereumMapper.ERC20_TRANSFER_TOPIC);
        topics.add("0x" + "0".repeat(24) + ADDR_A.substring(2));
        topics.add("0x" + "0".repeat(24) + ADDR_B.substring(2));
        log.put("data", "0x000000000000000000000000000000000000000000000000000000000000000a");
        rpc.logs = Collections.singletonList(log);

        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "eth", "--command", "head"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "eth", "--command", "chain-id"}));
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "eth", "--command", "block", "--number", "5"}));
        assertEquals(Long.valueOf(5L), rpc.lastBlockNumber);
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "eth", "--command", "block", "--hash", HASH_BLOCK}));
        assertEquals(HASH_BLOCK, rpc.lastBlockHash);
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "eth", "--command", "tx", "--hash", HASH_TX}));
        assertEquals(HASH_TX, rpc.lastReceiptHash);
        assertEquals(App.EXIT_SUCCESS, app.run(new String[]{
                "--provider", "eth", "--command", "logs", "--from", "1", "--to", "5",
                "--contract", ADDR_CONTRACT}));
        assertEquals(1L, rpc.lastLogsFrom);
        assertEquals(5L, rpc.lastLogsTo);
        assertEquals(ADDR_CONTRACT, rpc.lastLogsAddress);
    }

    @Test
    public void testEthNegativeCommands() {
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "eth", "--command", "block"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "eth", "--command", "block", "--number", "1", "--hash", HASH_BLOCK}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "eth", "--command", "block", "--hash", "bad"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "eth", "--command", "block", "--number", "-1"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "eth", "--command", "tx", "--hash", "bad"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "eth", "--command", "logs", "--from", "5", "--to", "1"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "eth", "--command", "logs", "--from", "1", "--to", "5",
                "--contract", "bad"}));
        assertEquals(App.EXIT_USAGE, app.run(new String[]{
                "--provider", "eth", "--command", "unknown"}));

        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "eth", "--command", "block", "--number", "99"}));
        rpc.putBlock(5L, blockJson(5L, HASH_BLOCK, HASH_PARENT, 1_700_000_000L));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "eth", "--command", "block", "--hash", HASH_TX}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "eth", "--command", "tx", "--hash", HASH_TX}));
        rpc.fail = true;
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "eth", "--command", "head"}));
        assertEquals(App.EXIT_FAILURE, app.run(new String[]{
                "--provider", "eth", "--command", "logs", "--from", "1", "--to", "2"}));
    }

    private static IndexingResult syncResult() {
        return new IndexingResult(true, "Sync completed", 1L, 2L, 2L,
                2, 3, 4, 1, 0, 0);
    }

    private static Block block() {
        return new Block(5L, HASH_BLOCK, HASH_PARENT,
                LocalDateTime.of(2026, 1, 1, 10, 0), 2);
    }

    private static Transaction transaction() {
        return new Transaction(HASH_TX, 5L, ADDR_A, ADDR_B,
                BigDecimal.TEN, LocalDateTime.of(2026, 1, 1, 10, 0), Boolean.TRUE);
    }

    private static AddressSummary summary() {
        return new AddressSummary(ADDR_A, 2, 1, 1, new BigDecimal("10"),
                new BigDecimal("4"), new BigDecimal("-6"), 1, true,
                LocalDateTime.of(2026, 1, 1, 10, 0),
                LocalDateTime.of(2026, 1, 1, 11, 0));
    }

    private static IndexerSpeed speed() {
        return new IndexerSpeed(10, 20, 30, 1000, 10.0, 5, 15, 10, 1);
    }

    private static ObjectNode blockJson(long number, String hash, String parentHash,
                                        long timestampSeconds) {
        ObjectNode node = JSON.createObjectNode();
        node.put("number", "0x" + Long.toHexString(number));
        node.put("hash", hash);
        node.put("parentHash", parentHash);
        node.put("timestamp", "0x" + Long.toHexString(timestampSeconds));
        node.putArray("transactions");
        return node;
    }

    private static class StubRpc implements IEthereumRpcClient {

        private final Map<Long, JsonNode> blocks = new HashMap<>();
        private final Map<String, JsonNode> blocksByHash = new HashMap<>();
        private final Map<String, JsonNode> receipts = new HashMap<>();
        private List<JsonNode> logs = new ArrayList<>();
        private long head = 100L;
        private long chainId = 1L;
        private boolean fail;
        private Long lastBlockNumber;
        private String lastBlockHash;
        private String lastReceiptHash;
        private long lastLogsFrom = -1;
        private long lastLogsTo = -1;
        private String lastLogsAddress;

        private void putBlock(long number, JsonNode block) {
            blocks.put(number, block);
            blocksByHash.put(block.get("hash").asText(), block);
        }

        private void putReceipt(String hash, JsonNode receipt) {
            receipts.put(hash, receipt);
        }

        @Override
        public long getChainId() {
            if (fail) {
                throw new RpcException("chain id unavailable");
            }
            return chainId;
        }

        @Override
        public long getBlockNumber() {
            if (fail) {
                throw new RpcException("head unavailable");
            }
            return head;
        }

        @Override
        public Optional<JsonNode> getBlockByNumber(long blockNumber, boolean fullTransactions) {
            if (fail) {
                throw new RpcException("blocks unavailable");
            }
            lastBlockNumber = blockNumber;
            return Optional.ofNullable(blocks.get(blockNumber));
        }

        @Override
        public Optional<JsonNode> getBlockByHash(String blockHash, boolean fullTransactions) {
            if (fail) {
                throw new RpcException("blocks unavailable");
            }
            lastBlockHash = blockHash;
            return Optional.ofNullable(blocksByHash.get(blockHash));
        }

        @Override
        public Optional<JsonNode> getTransactionReceipt(String transactionHash) {
            lastReceiptHash = transactionHash;
            return Optional.ofNullable(receipts.get(transactionHash));
        }

        @Override
        public List<JsonNode> getLogs(long fromBlock, long toBlock, String address) {
            if (fail) {
                throw new RpcException("logs unavailable");
            }
            lastLogsFrom = fromBlock;
            lastLogsTo = toBlock;
            lastLogsAddress = address;
            return logs;
        }
    }

    private static class CapturingAppender extends AppenderSkeleton {

        private final List<String> messages = new ArrayList<>();

        @Override
        protected void append(LoggingEvent event) {
            messages.add(event.getRenderedMessage());
        }

        private String lastMessage(String prefix) {
            for (int i = messages.size() - 1; i >= 0; i--) {
                String message = messages.get(i);
                if (message != null && message.startsWith(prefix)) {
                    return message;
                }
            }
            return null;
        }

        @Override
        public void close() {
        }

        @Override
        public boolean requiresLayout() {
            return false;
        }
    }

    private static class StubService implements IBlockchainService {

        private OperationResult<IndexingResult> syncResult =
                OperationResult.success(syncResult());
        private OperationResult<IndexingResult> syncFromLastResult =
                OperationResult.success(syncResult());
        private OperationResult<Boolean> startResult = OperationResult.success(Boolean.TRUE);
        private OperationResult<Boolean> stopResult = OperationResult.success(Boolean.TRUE);
        private OperationResult<IndexerStatus> statusResult =
                OperationResult.success(new IndexerStatus(42L, IndexerState.SYNCING));
        private OperationResult<IndexerSpeed> speedResult = OperationResult.success(speed());
        private OperationResult<Block> blockResult = OperationResult.success(block());
        private OperationResult<Block> findBlockResult = OperationResult.success(block());
        private OperationResult<Transaction> txResult = OperationResult.success(transaction());
        private OperationResult<List<Transaction>> transactionsResult =
                OperationResult.success(Collections.singletonList(transaction()));
        private OperationResult<AddressSummary> summaryResult = OperationResult.success(summary());
        private OperationResult<List<AddressSummary>> topResult =
                OperationResult.success(Collections.singletonList(summary()));
        private OperationResult<List<Token>> tokensResult = OperationResult.success(
                Collections.singletonList(new Token(1L, ADDR_CONTRACT, "TKN", "Token", 18)));
        private OperationResult<List<TokenTransfer>> transfersResult = OperationResult.success(
                Collections.singletonList(new TokenTransfer(HASH_TX, 1L, ADDR_CONTRACT,
                        ADDR_A, ADDR_B, BigDecimal.TEN)));
        private OperationResult<List<LogEvent>> logsResult = OperationResult.success(
                Collections.singletonList(new LogEvent(HASH_TX, ADDR_CONTRACT,
                        EthereumMapper.ERC20_TRANSFER_TOPIC, "0x01")));
        private OperationResult<List<Anomaly>> anomaliesResult = OperationResult.success(
                Collections.singletonList(new Anomaly(EntityType.TRANSACTION, HASH_TX,
                        AnomalyType.HIGH_FREQUENCY, "high frequency")));
        private OperationResult<List<Reorganization>> reorgsResult = OperationResult.success(
                Collections.singletonList(new Reorganization(5L, HASH_PARENT, HASH_BLOCK)));
        private boolean failStatus;
        private int syncFromLastCalls;
        private int startCalls;
        private int stopCalls;
        private int tokensCalls;
        private int anomaliesCalls;
        private int detectCalls;
        private int reorgsCalls;
        private BlockRange lastRange;
        private TimeRange lastTimeRange;
        private Long lastBlockNumber;
        private String lastBlockHash;
        private String lastTxHash;
        private String lastSummaryAddress;
        private Integer lastTopLimit;
        private String lastTransactionsAddress;
        private String lastTransfersAddress;
        private String lastLogsContract;

        @Override
        public OperationResult<IndexingResult> sync(BlockRange range) {
            lastRange = range;
            return syncResult;
        }

        @Override
        public OperationResult<IndexingResult> syncFromLast() {
            syncFromLastCalls++;
            return syncFromLastResult;
        }

        @Override
        public OperationResult<Boolean> startIndexing() {
            startCalls++;
            return startResult;
        }

        @Override
        public OperationResult<Boolean> stopIndexing() {
            stopCalls++;
            return stopResult;
        }

        @Override
        public OperationResult<IndexerStatus> getIndexerStatus() {
            if (failStatus) {
                throw new IllegalStateException("status store unavailable");
            }
            return statusResult;
        }

        @Override
        public OperationResult<IndexerSpeed> getIndexerSpeed(TimeRange range) {
            lastTimeRange = range;
            return speedResult;
        }

        @Override
        public OperationResult<Block> getBlock(long blockNumber) {
            lastBlockNumber = blockNumber;
            return blockResult;
        }

        @Override
        public OperationResult<Block> findBlockByHash(String blockHash) {
            lastBlockHash = blockHash;
            return findBlockResult;
        }

        @Override
        public OperationResult<Transaction> getTransaction(String txHash) {
            lastTxHash = txHash;
            return txResult;
        }

        @Override
        public OperationResult<List<Transaction>> getTransactionsByAddress(String address) {
            lastTransactionsAddress = address;
            return transactionsResult;
        }

        @Override
        public OperationResult<AddressSummary> getAddressSummary(String address) {
            lastSummaryAddress = address;
            return summaryResult;
        }

        @Override
        public OperationResult<List<AddressSummary>> getTopAddresses(int limit) {
            lastTopLimit = limit;
            return topResult;
        }

        @Override
        public OperationResult<List<Token>> getTokens() {
            tokensCalls++;
            return tokensResult;
        }

        @Override
        public OperationResult<List<TokenTransfer>> getTokenTransfers(String address) {
            lastTransfersAddress = address;
            return transfersResult;
        }

        @Override
        public OperationResult<List<LogEvent>> getLogsByContract(String contractAddress) {
            lastLogsContract = contractAddress;
            return logsResult;
        }

        @Override
        public OperationResult<List<Anomaly>> getAnomalies() {
            anomaliesCalls++;
            return anomaliesResult;
        }

        @Override
        public OperationResult<List<Anomaly>> detectAnomalies() {
            detectCalls++;
            return anomaliesResult;
        }

        @Override
        public OperationResult<List<Reorganization>> getReorganizations() {
            reorgsCalls++;
            return reorgsResult;
        }

        @Override
        public void close() {
        }
    }
}
