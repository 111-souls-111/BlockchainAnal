package ru.sfedu.blockchain;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.BaseEntity;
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
import ru.sfedu.blockchain.dataprovider.DataProviderException;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DbConnectionFactory;
import ru.sfedu.blockchain.db.DbPlatform;
import ru.sfedu.blockchain.db.JdbcDataProvider;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class RelationalSchemaPostgresTest extends TestBase {

    private static final String[] TABLES = {
            "tokentransfer", "logevent", "token", "transaction", "address", "block",
            "anomaly", "reorganization", "indexerstatus"
    };

    private static final String[] EXPECTED_FOREIGN_KEYS = {
            "transaction.fk_transaction_block",
            "transaction.fk_transaction_from_address",
            "transaction.fk_transaction_to_address",
            "token.fk_token_contract_address",
            "logevent.fk_logevent_transaction",
            "logevent.fk_logevent_contract_address",
            "tokentransfer.fk_tokentransfer_transaction",
            "tokentransfer.fk_tokentransfer_token_id",
            "tokentransfer.fk_tokentransfer_token_contract",
            "tokentransfer.fk_tokentransfer_from_address",
            "tokentransfer.fk_tokentransfer_to_address",
            "anomaly.fk_anomaly_transaction",
            "reorganization.fk_reorganization_block",
            "indexerstatus.fk_indexerstatus_block"
    };

    private static final String[] EXPECTED_UNIQUE_CONSTRAINTS = {
            "address.uq_address_address",
            "block.uq_block_block_number",
            "block.uq_block_block_hash",
            "transaction.uq_transaction_tx_hash",
            "token.uq_token_contract_address"
    };

    private static EmbeddedPostgres postgres;

    private Connection connection;
    private JdbcDataProvider<Block> blockProvider;
    private JdbcDataProvider<Address> addressProvider;
    private JdbcDataProvider<Transaction> transactionProvider;
    private JdbcDataProvider<Token> tokenProvider;
    private JdbcDataProvider<LogEvent> logProvider;
    private JdbcDataProvider<TokenTransfer> transferProvider;
    private JdbcDataProvider<Anomaly> anomalyProvider;
    private JdbcDataProvider<Reorganization> reorganizationProvider;
    private JdbcDataProvider<IndexerStatus> indexerStatusProvider;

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
        DatabaseConfig config = new DatabaseConfig(DbPlatform.POSTGRES,
                postgres.getJdbcUrl("postgres", "postgres"), "postgres", "postgres");
        connection = DbConnectionFactory.open(config);
        for (String table : TABLES) {
            dropTable(table);
        }
    }

    @After
    public void tearDown() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    public void testRelationalConstraintsAndIndexesCreated() throws SQLException {
        initAllProviders();

        Set<String> foreignKeys = constraintsByType("FOREIGN KEY");
        for (String expected : EXPECTED_FOREIGN_KEYS) {
            assertTrue("Missing foreign key " + expected + " in " + foreignKeys,
                    foreignKeys.contains(expected));
        }
        Set<String> uniqueConstraints = constraintsByType("UNIQUE");
        for (String expected : EXPECTED_UNIQUE_CONSTRAINTS) {
            assertTrue("Missing unique constraint " + expected + " in " + uniqueConstraints,
                    uniqueConstraints.contains(expected));
        }

        Map<String, String> deleteRules = deleteRules();
        assertEquals("CASCADE", deleteRules.get("fk_transaction_block"));
        assertEquals("RESTRICT", deleteRules.get("fk_transaction_from_address"));
        assertEquals("RESTRICT", deleteRules.get("fk_transaction_to_address"));
        assertEquals("RESTRICT", deleteRules.get("fk_token_contract_address"));
        assertEquals("CASCADE", deleteRules.get("fk_logevent_transaction"));
        assertEquals("RESTRICT", deleteRules.get("fk_logevent_contract_address"));
        assertEquals("CASCADE", deleteRules.get("fk_tokentransfer_transaction"));
        assertEquals("RESTRICT", deleteRules.get("fk_tokentransfer_token_id"));
        assertEquals("RESTRICT", deleteRules.get("fk_tokentransfer_token_contract"));
        assertEquals("RESTRICT", deleteRules.get("fk_tokentransfer_from_address"));
        assertEquals("RESTRICT", deleteRules.get("fk_tokentransfer_to_address"));
        assertEquals("CASCADE", deleteRules.get("fk_anomaly_transaction"));
        assertEquals("CASCADE", deleteRules.get("fk_reorganization_block"));
        assertEquals("SET NULL", deleteRules.get("fk_indexerstatus_block"));

        assertEquals("NO", columnIsNullable("address", "address"));
        assertEquals("NO", columnIsNullable("block", "blockNumber"));
        assertEquals("NO", columnIsNullable("block", "blockHash"));
        assertEquals("NO", columnIsNullable("transaction", "txHash"));
        assertEquals("NO", columnIsNullable("transaction", "blockNumber"));
        assertEquals("NO", columnIsNullable("transaction", "fromAddress"));
        assertEquals("YES", columnIsNullable("transaction", "toAddress"));
        assertEquals("NO", columnIsNullable("token", "contractAddress"));
        assertEquals("NO", columnIsNullable("logevent", "txHash"));
        assertEquals("NO", columnIsNullable("logevent", "contractAddress"));
        assertEquals("NO", columnIsNullable("tokentransfer", "tokenId"));
        assertEquals("NO", columnIsNullable("tokentransfer", "contractAddress"));
        assertEquals("NO", columnIsNullable("tokentransfer", "fromAddress"));
        assertEquals("NO", columnIsNullable("tokentransfer", "toAddress"));
        assertEquals("NO", columnIsNullable("tokentransfer", "amount"));
        assertEquals("YES", columnIsNullable("anomaly", "transactionTxHash"));
        assertEquals("YES", columnIsNullable("indexerstatus", "lastProcessedBlock"));

        Set<String> transferIndexes = indexNames("tokentransfer");
        assertTrue(transferIndexes.contains("idx_tokentransfer_token_id"));
        assertTrue(transferIndexes.contains("idx_tokentransfer_txhash"));
        assertTrue(constraintsByType("CHECK").contains(
                "tokentransfer.ck_tokentransfer_amount_non_negative"));
        assertTrue(constraintsByType("CHECK").contains("anomaly.ck_anomaly_entity_type"));
        assertTrue(constraintsByType("CHECK").contains("anomaly.ck_anomaly_transaction_reference"));
        assertTrue(constraintsByType("CHECK").contains("indexerstatus.ck_indexerstatus_state"));
        assertTrue(constraintsByType("CHECK").contains("indexerstatus.ck_indexerstatus_block_non_negative"));
        assertTrue(indexNames("anomaly").contains("idx_anomaly_transaction"));
        assertTrue(indexNames("reorganization").contains("idx_reorganization_new_hash"));
        assertTrue(indexNames("indexerstatus").contains("idx_indexerstatus_last_processed_block"));
    }

    @Test
    public void testSemanticForeignKeysCascadeAndSetNull() {
        initAllProviders();
        seedGraph();
        anomalyProvider.saveRecord(new Anomaly(EntityType.TRANSACTION, "0xtx1",
                AnomalyType.SUSPICIOUS_VOLUME, "tx anomaly"));
        reorganizationProvider.saveRecord(new Reorganization(1L, "0xblock1", "0xnew"));
        indexerStatusProvider.saveRecord(new IndexerStatus(1L, IndexerState.SYNCING));

        Block block = blockProvider.findOneBy("blockNumber", 1L).get();
        assertTrue(blockProvider.deleteRecord(block));

        assertEquals(0L, transactionProvider.count());
        assertEquals(0L, anomalyProvider.count());
        assertEquals(0L, reorganizationProvider.count());
        assertEquals(1L, indexerStatusProvider.count());
        assertEquals(null, indexerStatusProvider.findAll().get(0).getLastProcessedBlock());
    }

    @Test
    public void testAnomalyTransactionForeignKeyRejectsMissingTransaction() {
        initAllProviders();
        seedGraph();

        Anomaly stored = anomalyProvider.saveRecord(new Anomaly(EntityType.TRANSACTION, "0xtx1",
                AnomalyType.HIGH_FREQUENCY, "high frequency"));
        assertEquals("0xtx1", stored.getTransactionTxHash());
        assertFailure("fk_anomaly_transaction", () -> anomalyProvider.saveRecord(new Anomaly(
                EntityType.TRANSACTION, "0xmissing",
                AnomalyType.HIGH_FREQUENCY, "missing")));
        assertEquals(1L, anomalyProvider.count());
    }

    @Test
    public void testUniqueConstraintsRejectDuplicates() {
        initAllProviders();
        blockProvider.saveRecord(new Block(1L, "0xhash1", "0xparent", null, 1));
        addressProvider.saveRecord(new Address("0xfrom", false));
        addressProvider.saveRecord(new Address("0xto", false));
        addressProvider.saveRecord(new Address("0xcontract", true));
        Transaction transaction = new Transaction("0xtx1", 1L, "0xfrom", "0xto",
                BigDecimal.ONE, null, Boolean.TRUE);
        transactionProvider.saveRecord(transaction);
        tokenProvider.saveRecord(new Token(null, "0xcontract", "TKN", "Token", 18));

        assertFailure("uq_block_block_number", () ->
                blockProvider.saveRecord(new Block(1L, "0xhash-other", "0xparent", null, 1)));
        assertFailure("uq_block_block_hash", () ->
                blockProvider.saveRecord(new Block(2L, "0xhash1", "0xparent", null, 1)));
        assertFailure("uq_address_address", () ->
                addressProvider.saveRecord(new Address("0xfrom", false)));
        assertFailure("uq_transaction_tx_hash", () -> transactionProvider.saveRecord(
                new Transaction("0xtx1", 1L, "0xfrom", "0xto", BigDecimal.TEN, null, true)));
        assertFailure("uq_token_contract_address", () ->
                tokenProvider.saveRecord(new Token(null, "0xcontract", "TKN2", "Token 2", 6)));

        assertEquals(1L, blockProvider.count());
        assertEquals(3L, addressProvider.count());
        assertEquals(1L, transactionProvider.count());
        assertEquals(1L, tokenProvider.count());
    }

    @Test
    public void testCascadeDeleteBlockRemovesDependentEntities() {
        initAllProviders();
        Token token = seedGraph();

        Block block = blockProvider.findOneBy("blockNumber", 1L).get();
        assertTrue(blockProvider.deleteRecord(block));

        assertEquals(0L, transactionProvider.count());
        assertEquals(0L, logProvider.count());
        assertEquals(0L, transferProvider.count());
        assertEquals(1L, tokenProvider.count());
        assertEquals(3L, addressProvider.count());
        assertTrue(tokenProvider.getRecordById(token.getId()).isPresent());
    }

    @Test
    public void testRestrictDeleteReferencedAddressesAndTokens() {
        initAllProviders();
        Token token = seedGraph();

        Address from = addressProvider.findOneBy("address", "0xfrom").get();
        Address contract = addressProvider.findOneBy("address", "0xcontract").get();
        assertFailure("fk_transaction_from_address", () -> addressProvider.deleteRecord(from));
        assertFailure(new String[]{
                "fk_token_contract_address",
                "fk_logevent_contract_address",
                "fk_tokentransfer_token_contract",
                "fk_tokentransfer_from_address"
        }, () -> addressProvider.deleteRecord(contract));
        assertFailure(new String[]{
                "fk_tokentransfer_token_id",
                "fk_tokentransfer_token_contract"
        }, () -> tokenProvider.deleteRecord(token));
        assertTrue(addressProvider.getRecordById(from.getId()).isPresent());
        assertTrue(addressProvider.getRecordById(contract.getId()).isPresent());
        assertTrue(tokenProvider.getRecordById(token.getId()).isPresent());
        assertEquals(1L, transactionProvider.count());
    }

    @Test
    public void testCheckConstraintsRejectInvalidValues() {
        initAllProviders();
        Token token = seedGraph();

        assertFailure("ck_tokentransfer_amount_non_negative", () ->
                transferProvider.saveRecord(new TokenTransfer("0xtx1", token.getId(),
                        "0xcontract", "0xfrom", "0xto", new BigDecimal("-1"))));
        assertFailure("ck_transaction_value_non_negative", () ->
                transactionProvider.saveRecord(new Transaction("0xnegative", 1L,
                        "0xfrom", "0xto", new BigDecimal("-5"), null, Boolean.TRUE)));
        assertFailure("ck_block_block_number_non_negative", () ->
                blockProvider.saveRecord(new Block(-1L, "0xnegativeblock", null, null, 0)));
        assertSqlFailure("ck_anomaly_entity_type",
                "INSERT INTO \"anomaly\" (\"entityType\", \"entityId\", \"anomalyType\", "
                        + "\"description\") VALUES ('INVALID', 'x', 'HIGH_FREQUENCY', 'invalid')");
        assertSqlFailure("ck_anomaly_transaction_reference",
                "INSERT INTO \"anomaly\" (\"entityType\", \"entityId\", \"anomalyType\", "
                        + "\"description\", \"transactionTxHash\") "
                        + "VALUES ('TRANSACTION', '0xtx1', 'HIGH_FREQUENCY', 'missing link', NULL)");
        assertSqlFailure("ck_anomaly_transaction_reference",
                "INSERT INTO \"anomaly\" (\"entityType\", \"entityId\", \"anomalyType\", "
                        + "\"description\", \"transactionTxHash\") "
                        + "VALUES ('ADDRESS', '0xaddr', 'HIGH_FREQUENCY', 'wrong link', '0xtx1')");
        assertSqlFailure("ck_indexerstatus_block_non_negative",
                "INSERT INTO \"indexerstatus\" (\"lastProcessedBlock\", \"status\") "
                        + "VALUES (-1, 'SYNCING')");
        assertSqlFailure("ck_indexerstatus_state",
                "INSERT INTO \"indexerstatus\" (\"lastProcessedBlock\", \"status\") "
                        + "VALUES (1, 'INVALID')");

        assertEquals(1L, transferProvider.count());
        assertEquals(1L, transactionProvider.count());
        assertEquals(1L, blockProvider.count());
        assertEquals(0L, anomalyProvider.count());
        assertEquals(0L, indexerStatusProvider.count());
    }

    @Test
    public void testLegacyDataIsBackfilledBeforeConstraintsAreAdded() throws SQLException {
        createLegacyTables();
        executeUpdate("INSERT INTO \"block\" (\"blockNumber\", \"blockHash\", \"parentHash\", \"txCount\") "
                + "VALUES (10, '0xblock10', '0xparent10', 1)");
        executeUpdate("INSERT INTO \"transaction\" (\"txHash\", \"blockNumber\", \"fromAddress\", "
                + "\"toAddress\", \"value\", \"status\") VALUES ('0xtxlegacy', 10, '0xfromLegacy', "
                + "'0xtoLegacy', 1.5, TRUE)");
        executeUpdate("INSERT INTO \"token\" (\"contractAddress\") VALUES ('0xtokenExisting')");
        executeUpdate("INSERT INTO \"logevent\" (\"txHash\", \"contractAddress\", \"eventSignature\", "
                + "\"data\") VALUES ('0xtxlegacy', '0xlogContract', '0xsig', 'legacy-data')");
        executeUpdate("INSERT INTO \"tokentransfer\" (\"txHash\", \"tokenId\", \"contractAddress\", "
                + "\"fromAddress\", \"toAddress\", \"amount\") VALUES ('0xtxlegacy', NULL, "
                + "'0xtokenLegacy', '0xtransferFrom', '0xtransferTo', 5)");
        executeUpdate("INSERT INTO \"tokentransfer\" (\"txHash\", \"tokenId\", \"contractAddress\", "
                + "\"fromAddress\", \"toAddress\", \"amount\") VALUES ('0xtxlegacy', "
                + "(SELECT \"id\" FROM \"token\" WHERE \"contractAddress\" = '0xtokenExisting'), "
                + "NULL, '0xtransferFrom', '0xtransferTo', 7)");

        initAllProviders();

        assertEquals(1L, blockProvider.count());
        assertEquals(1L, transactionProvider.count());
        assertEquals(1L, logProvider.count());
        assertEquals(2L, transferProvider.count());
        assertEquals(2L, tokenProvider.count());

        Optional<Address> from = addressProvider.findOneBy("address", "0xfromLegacy");
        Optional<Address> to = addressProvider.findOneBy("address", "0xtoLegacy");
        Optional<Address> logContract = addressProvider.findOneBy("address", "0xlogContract");
        Optional<Address> tokenContract = addressProvider.findOneBy("address", "0xtokenLegacy");
        assertTrue(from.isPresent());
        assertFalse(Boolean.TRUE.equals(from.get().getContract()));
        assertTrue(to.isPresent());
        assertTrue(logContract.isPresent());
        assertEquals(Boolean.TRUE, logContract.get().getContract());
        assertTrue(tokenContract.isPresent());
        assertEquals(Boolean.TRUE, tokenContract.get().getContract());
        assertTrue(addressProvider.existsBy("address", "0xtransferFrom"));
        assertTrue(addressProvider.existsBy("address", "0xtransferTo"));

        Token legacyToken = tokenProvider.findOneBy("contractAddress", "0xtokenLegacy").get();
        Token existingToken = tokenProvider.findOneBy("contractAddress", "0xtokenExisting").get();
        assertNotNull(legacyToken.getId());
        List<TokenTransfer> transfers = transferProvider.findAll();
        Map<String, TokenTransfer> byContract = new HashMap<>();
        for (TokenTransfer transfer : transfers) {
            byContract.put(transfer.getContractAddress(), transfer);
        }
        assertEquals(legacyToken.getId(), byContract.get("0xtokenLegacy").getTokenId());
        assertEquals(existingToken.getId(), byContract.get("0xtokenExisting").getTokenId());

        assertEquals("text", columnType("logevent", "data"));
        assertTrue(constraintsByType("FOREIGN KEY").containsAll(
                Arrays.asList(EXPECTED_FOREIGN_KEYS)));
        assertTrue(constraintsByType("UNIQUE").containsAll(
                Arrays.asList(EXPECTED_UNIQUE_CONSTRAINTS)));

        assertFailure("fk_transaction_block", () -> transactionProvider.saveRecord(
                new Transaction("0xorphan", 999L, "0xfromLegacy", "0xtoLegacy",
                        BigDecimal.ONE, null, true)));
        assertFailure("fk_transaction_from_address", () -> transactionProvider.saveRecord(
                new Transaction("0xorphanaddr", 10L, "0xmissing", "0xtoLegacy",
                        BigDecimal.ONE, null, true)));
        assertEquals(1L, transactionProvider.count());
    }

    @Test
    public void testFailedMigrationRollsBackAndCanBeRetried() throws SQLException {
        createLegacyTables();
        executeUpdate("INSERT INTO \"block\" (\"blockNumber\", \"blockHash\") "
                + "VALUES (1, '0xblock1')");
        executeUpdate("INSERT INTO \"transaction\" (\"txHash\", \"blockNumber\", \"fromAddress\", "
                + "\"toAddress\", \"value\") VALUES ('0xtxbroken', 2, '0xmissingFrom', "
                + "'0xmissingTo', 1)");

        JdbcDataProvider<Transaction> brokenProvider =
                new JdbcDataProvider<>(Transaction.class, connection, false);
        assertFailure("fk_transaction_block", brokenProvider::initDataSource);

        assertTrue(connection.getAutoCommit());
        assertFalse(constraintsByType("FOREIGN KEY").contains("transaction.fk_transaction_block"));
        assertFalse(constraintsByType("UNIQUE").contains("block.uq_block_block_number"));
        assertFalse(constraintsByType("UNIQUE").contains("address.uq_address_address"));
        assertEquals(0L, countRows("address"));
        assertEquals(1L, countRows("transaction"));

        executeUpdate("INSERT INTO \"block\" (\"blockNumber\", \"blockHash\") "
                + "VALUES (2, '0xblock2')");
        JdbcDataProvider<Transaction> retryProvider =
                new JdbcDataProvider<>(Transaction.class, connection, false);
        retryProvider.initDataSource();

        assertEquals(1L, countRows("transaction"));
        assertEquals(2L, countRows("address"));
        assertTrue(constraintsByType("FOREIGN KEY").contains("transaction.fk_transaction_block"));
        assertTrue(constraintsByType("UNIQUE").contains("block.uq_block_block_number"));
        assertTrue(addressExists("0xmissingFrom"));
        assertTrue(addressExists("0xmissingTo"));
    }

    @Test
    public void testDuplicateLegacyKeysFailExplicitlyAndKeepData() throws SQLException {
        createLegacyTables();
        executeUpdate("INSERT INTO \"block\" (\"blockNumber\", \"blockHash\") "
                + "VALUES (1, '0xblock1')");
        executeUpdate("INSERT INTO \"block\" (\"blockNumber\", \"blockHash\") "
                + "VALUES (1, '0xblock1-duplicate')");

        JdbcDataProvider<Block> provider =
                new JdbcDataProvider<>(Block.class, connection, false);
        assertFailure("uq_block_block_number", provider::initDataSource);

        assertEquals(2L, countRows("block"));
        assertFalse(constraintsByType("UNIQUE").contains("block.uq_block_block_number"));
    }

    @Test
    public void testRepeatedInitializationIsIdempotent() {
        initAllProviders();
        seedGraph();
        initAllProviders();

        assertEquals(1L, blockProvider.count());
        assertEquals(1L, transactionProvider.count());
        assertEquals(1L, tokenProvider.count());
        assertEquals(1L, transferProvider.count());
        assertEquals(1L, logProvider.count());
        assertEquals(3L, addressProvider.count());
        assertEquals(EXPECTED_FOREIGN_KEYS.length,
                countConstraintsContaining("FOREIGN KEY", "fk_"));
        assertEquals(EXPECTED_UNIQUE_CONSTRAINTS.length,
                countConstraintsContaining("UNIQUE", "uq_"));

        blockProvider.saveRecord(new Block(2L, "0xblock2", "0xblock1", null, 0));
        assertEquals(2L, blockProvider.count());
    }

    @Test
    public void testLegacySemanticTablesMigrateAndNormalizeIndexerStatus() throws SQLException {
        createLegacyTables();
        createLegacySemanticTables();
        executeUpdate("INSERT INTO \"block\" (\"blockNumber\", \"blockHash\") "
                + "VALUES (10, '0xblock10')");
        executeUpdate("INSERT INTO \"transaction\" (\"txHash\", \"blockNumber\", \"fromAddress\", "
                + "\"toAddress\", \"value\") VALUES ('0xtxlegacy', 10, '0xfromLegacy', "
                + "'0xtoLegacy', 1.5)");
        executeUpdate("INSERT INTO \"anomaly\" (\"entityType\", \"entityId\", \"anomalyType\", "
                + "\"description\") VALUES ('ADDRESS', '0xaddr', 'HIGH_FREQUENCY', 'address')");
        executeUpdate("INSERT INTO \"anomaly\" (\"entityType\", \"entityId\", \"anomalyType\", "
                + "\"description\") VALUES ('TRANSACTION', '0xtxlegacy', "
                + "'SUSPICIOUS_VOLUME', 'transaction')");
        executeUpdate("INSERT INTO \"reorganization\" (\"blockNumber\", \"oldHash\", \"newHash\") "
                + "VALUES (10, '0xold', '0xblock10')");
        executeUpdate("INSERT INTO \"indexerstatus\" (\"lastProcessedBlock\", \"status\") "
                + "VALUES (-1, 'SYNCING')");

        initAllProviders();

        assertEquals(2L, anomalyProvider.count());
        Anomaly transactionAnomaly = anomalyProvider.findOneBy("entityId", "0xtxlegacy").get();
        assertEquals("0xtxlegacy", transactionAnomaly.getTransactionTxHash());
        Anomaly addressAnomaly = anomalyProvider.findOneBy("entityId", "0xaddr").get();
        assertEquals(null, addressAnomaly.getTransactionTxHash());
        assertEquals(1L, reorganizationProvider.count());
        assertEquals(1L, indexerStatusProvider.count());
        assertEquals(null, indexerStatusProvider.findAll().get(0).getLastProcessedBlock());
        assertEquals("YES", columnIsNullable("anomaly", "transactionTxHash"));
        assertEquals("YES", columnIsNullable("indexerstatus", "lastProcessedBlock"));

        String blockCheck = constraintDefinition("indexerstatus",
                "ck_indexerstatus_block_non_negative");
        assertNotNull(blockCheck);
        assertTrue(blockCheck.contains("IS NULL"));
        assertTrue(blockCheck.contains(">= 0"));
        assertFalse(blockCheck.contains(">= -1"));
        assertTrue(constraintsByType("FOREIGN KEY").containsAll(
                Arrays.asList(EXPECTED_FOREIGN_KEYS)));

        assertFailure("fk_reorganization_block", () -> reorganizationProvider.saveRecord(
                new Reorganization(999L, "0xold2", null)));
        assertFailure("fk_indexerstatus_block", () -> indexerStatusProvider.saveRecord(
                new IndexerStatus(999L, IndexerState.SYNCING)));
    }

    @Test
    public void testLegacyOrphanTransactionAnomalyFailsExplicitlyAndRollsBackColumnAddition()
            throws SQLException {
        createLegacyTables();
        createLegacySemanticTables();
        executeUpdate("INSERT INTO \"anomaly\" (\"entityType\", \"entityId\", \"anomalyType\", "
                + "\"description\") VALUES ('TRANSACTION', '0xmissing', "
                + "'SUSPICIOUS_VOLUME', 'orphan')");
        JdbcDataProvider<Block> blockInit = init(Block.class);
        JdbcDataProvider<Address> addressInit = init(Address.class);
        JdbcDataProvider<Transaction> transactionInit = init(Transaction.class);

        JdbcDataProvider<Anomaly> brokenAnomalyProvider =
                new JdbcDataProvider<>(Anomaly.class, connection, false);
        assertFailure("Cannot migrate anomaly", brokenAnomalyProvider::initDataSource);

        assertEquals(null, columnIsNullable("anomaly", "transactionTxHash"));
        assertFalse(constraintsByType("FOREIGN KEY").contains("anomaly.fk_anomaly_transaction"));
        assertNotNull(blockInit);
        assertNotNull(addressInit);
        assertNotNull(transactionInit);
    }

    @Test
    public void testLegacyTablesWithoutReferencesAllowNullToAddressTransaction() {
        initAllProviders();
        blockProvider.saveRecord(new Block(1L, "0xblock1", null, null, 1));
        addressProvider.saveRecord(new Address("0xfrom", false));

        Transaction contractCreation = new Transaction("0xcreate", 1L, "0xfrom", null,
                BigDecimal.ZERO, LocalDateTime.of(2026, 1, 1, 12, 0), Boolean.TRUE);
        Transaction saved = transactionProvider.saveRecord(contractCreation);

        assertTrue(transactionProvider.getRecordById(saved.getId()).isPresent());
        Optional<Transaction> found = transactionProvider.findOneBy("txHash", "0xcreate");
        assertTrue(found.isPresent());
        assertEquals(null, found.get().getToAddress());
    }

    private void initAllProviders() {
        blockProvider = init(Block.class);
        addressProvider = init(Address.class);
        transactionProvider = init(Transaction.class);
        tokenProvider = init(Token.class);
        logProvider = init(LogEvent.class);
        transferProvider = init(TokenTransfer.class);
        anomalyProvider = init(Anomaly.class);
        reorganizationProvider = init(Reorganization.class);
        indexerStatusProvider = init(IndexerStatus.class);
    }

    private <T extends BaseEntity> JdbcDataProvider<T> init(Class<T> entityClass) {
        JdbcDataProvider<T> provider = new JdbcDataProvider<>(entityClass, connection, false);
        provider.initDataSource();
        return provider;
    }

    private Token seedGraph() {
        blockProvider.saveRecord(new Block(1L, "0xblock1", "0xparent", null, 1));
        addressProvider.saveRecord(new Address("0xfrom", false));
        addressProvider.saveRecord(new Address("0xto", false));
        addressProvider.saveRecord(new Address("0xcontract", true));
        transactionProvider.saveRecord(new Transaction("0xtx1", 1L, "0xfrom", "0xto",
                BigDecimal.TEN, LocalDateTime.of(2026, 1, 1, 12, 0), Boolean.TRUE));
        Token token = tokenProvider.saveRecord(new Token(null, "0xcontract", "TKN", "Token", 18));
        logProvider.saveRecord(new LogEvent("0xtx1", "0xcontract", "0xsig", "0xdata"));
        transferProvider.saveRecord(new TokenTransfer("0xtx1", token.getId(), "0xcontract",
                "0xfrom", "0xto", BigDecimal.ONE));
        return token;
    }

    private void createLegacyTables() throws SQLException {
        execute("CREATE TABLE \"block\" (\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                + "\"createdDate\" TIMESTAMP, \"blockNumber\" BIGINT, \"blockHash\" VARCHAR(2048), "
                + "\"parentHash\" VARCHAR(2048), \"timestamp\" TIMESTAMP, \"txCount\" INTEGER)");
        execute("CREATE TABLE \"address\" (\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                + "\"createdDate\" TIMESTAMP, \"address\" VARCHAR(2048), \"contract\" BOOLEAN, "
                + "\"balance\" NUMERIC, \"firstSeen\" TIMESTAMP, \"lastActive\" TIMESTAMP)");
        execute("CREATE TABLE \"transaction\" (\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                + "\"createdDate\" TIMESTAMP, \"txHash\" VARCHAR(2048), \"blockNumber\" BIGINT, "
                + "\"fromAddress\" VARCHAR(2048), \"toAddress\" VARCHAR(2048), \"value\" NUMERIC, "
                + "\"timestamp\" TIMESTAMP, \"status\" BOOLEAN)");
        execute("CREATE TABLE \"token\" (\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                + "\"createdDate\" TIMESTAMP, \"tokenId\" BIGINT, \"contractAddress\" VARCHAR(2048), "
                + "\"symbol\" VARCHAR(2048), \"name\" VARCHAR(2048), \"decimals\" INTEGER)");
        execute("CREATE TABLE \"logevent\" (\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                + "\"createdDate\" TIMESTAMP, \"txHash\" VARCHAR(2048), "
                + "\"contractAddress\" VARCHAR(2048), \"eventSignature\" VARCHAR(2048), "
                + "\"data\" VARCHAR(2048))");
        execute("CREATE TABLE \"tokentransfer\" (\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                + "\"createdDate\" TIMESTAMP, \"txHash\" VARCHAR(2048), \"tokenId\" BIGINT, "
                + "\"contractAddress\" VARCHAR(2048), \"fromAddress\" VARCHAR(2048), "
                + "\"toAddress\" VARCHAR(2048), \"amount\" NUMERIC(30,10))");
    }

    private void createLegacySemanticTables() throws SQLException {
        execute("CREATE TABLE \"anomaly\" (\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                + "\"createdDate\" TIMESTAMP, \"entityType\" VARCHAR(2048), "
                + "\"entityId\" VARCHAR(2048), \"anomalyType\" VARCHAR(2048), "
                + "\"description\" VARCHAR(2048))");
        execute("CREATE TABLE \"reorganization\" (\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY "
                + "PRIMARY KEY, \"createdDate\" TIMESTAMP, \"blockNumber\" BIGINT, "
                + "\"oldHash\" VARCHAR(2048), \"newHash\" VARCHAR(2048))");
        execute("CREATE TABLE \"indexerstatus\" (\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY "
                + "PRIMARY KEY, \"createdDate\" TIMESTAMP, \"lastProcessedBlock\" BIGINT NOT NULL, "
                + "\"status\" VARCHAR(2048) NOT NULL, "
                + "CONSTRAINT \"ck_indexerstatus_block_non_negative\" "
                + "CHECK (\"lastProcessedBlock\" >= -1), "
                + "CONSTRAINT \"ck_indexerstatus_state\" "
                + "CHECK (\"status\" IN ('SYNCING', 'LAG', 'ERROR')))");
    }

    private String constraintDefinition(String table, String constraintName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT pg_get_constraintdef(c.oid) FROM pg_constraint c "
                        + "JOIN pg_class t ON t.oid = c.conrelid "
                        + "JOIN pg_namespace n ON n.oid = t.relnamespace "
                        + "WHERE n.nspname = current_schema() AND t.relname = ? "
                        + "AND c.conname = ?")) {
            statement.setString(1, table);
            statement.setString(2, constraintName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
    }

    private void assertSqlFailure(String expectedFragment, String sql) {
        try {
            executeUpdate(sql);
            fail("Expected SQLException containing " + expectedFragment);
        } catch (SQLException ex) {
            assertTrue("Expected " + expectedFragment + " in " + ex.getMessage(),
                    String.valueOf(ex.getMessage()).contains(expectedFragment));
        }
    }

    private void assertFailure(String expectedConstraint, Runnable action) {
        assertFailure(new String[]{expectedConstraint}, action);
    }

    private void assertFailure(String[] expectedFragments, Runnable action) {
        try {
            action.run();
            fail("Expected DataProviderException containing " + Arrays.toString(expectedFragments));
        } catch (DataProviderException ex) {
            String message = String.valueOf(ex.getMessage()) + " "
                    + (ex.getCause() == null ? "" : String.valueOf(ex.getCause().getMessage()));
            boolean matched = false;
            for (String expected : expectedFragments) {
                if (message.contains(expected)) {
                    matched = true;
                    break;
                }
            }
            assertTrue("Expected one of " + Arrays.toString(expectedFragments)
                    + " in error message: " + message, matched);
        }
    }

    private void dropTable(String table) throws SQLException {
        execute("DROP TABLE IF EXISTS \"" + table + "\" CASCADE");
    }

    private void execute(String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private void executeUpdate(String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private long countRows(String table) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT COUNT(*) FROM \"" + table + "\"")) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        }
    }

    private boolean addressExists(String address) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM \"address\" WHERE \"address\" = ?")) {
            statement.setString(1, address);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private Set<String> constraintsByType(String type) throws SQLException {
        Set<String> constraints = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT table_name, constraint_name FROM information_schema.table_constraints "
                        + "WHERE table_schema = current_schema() AND constraint_type = ?")) {
            statement.setString(1, type);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    constraints.add(resultSet.getString(1) + "." + resultSet.getString(2));
                }
            }
        }
        return constraints;
    }

    private long countConstraintsContaining(String type, String fragment) {
        try {
            long count = 0L;
            for (String constraint : constraintsByType(type)) {
                if (constraint.contains(fragment)) {
                    count++;
                }
            }
            return count;
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private Map<String, String> deleteRules() throws SQLException {
        Map<String, String> rules = new HashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT constraint_name, delete_rule FROM information_schema.referential_constraints "
                             + "WHERE constraint_schema = current_schema()")) {
            while (resultSet.next()) {
                rules.put(resultSet.getString(1), resultSet.getString(2));
            }
        }
        return rules;
    }

    private String columnIsNullable(String table, String column) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT is_nullable FROM information_schema.columns "
                        + "WHERE table_schema = current_schema() AND table_name = ? "
                        + "AND column_name = ?")) {
            statement.setString(1, table);
            statement.setString(2, column);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
    }

    private String columnType(String table, String column) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT data_type FROM information_schema.columns "
                        + "WHERE table_schema = current_schema() AND table_name = ? "
                        + "AND column_name = ?")) {
            statement.setString(1, table);
            statement.setString(2, column);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
    }

    private Set<String> indexNames(String table) throws SQLException {
        Set<String> names = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT indexname FROM pg_indexes WHERE schemaname = current_schema() "
                        + "AND tablename = ?")) {
            statement.setString(1, table);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    names.add(resultSet.getString(1).toLowerCase(Locale.ROOT));
                }
            }
        }
        return names;
    }
}
