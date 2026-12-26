package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;
import ru.sfedu.blockchain.dataprovider.DataProviderException;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DbConnectionFactory;
import ru.sfedu.blockchain.db.DbPlatform;
import ru.sfedu.blockchain.db.JdbcDataProvider;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class JdbcDataProviderH2Test extends TestBase {

    private Connection connection;
    private JdbcDataProvider<Block> provider;

    @Before
    public void setUp() throws SQLException {
        String url = "jdbc:h2:mem:block_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        DatabaseConfig config = new DatabaseConfig(DbPlatform.H2, url, "blockchain", "blockchain");
        connection = DbConnectionFactory.open(config);
        provider = new JdbcDataProvider<>(Block.class, connection);
        provider.initDataSource();
    }

    @After
    public void tearDown() {
        provider.close();
    }

    @Test
    public void testSaveAssignsId() {
        Block block = createBlock();
        block.setId(null);

        provider.saveRecord(block);

        assertNotNull(block.getId());
        assertEquals(Long.valueOf(1L), block.getId());
    }

    @Test
    public void testSaveAssignsSequentialIds() {
        Block first = createBlock();
        first.setId(null);
        Block second = createSecondBlock();
        second.setId(null);

        provider.saveRecord(first);
        provider.saveRecord(second);

        assertEquals(Long.valueOf(1L), first.getId());
        assertEquals(Long.valueOf(2L), second.getId());
    }

    @Test
    public void testExplicitIdIsPreserved() {
        Block block = createBlock();
        block.setId(50L);

        provider.saveRecord(block);

        assertEquals(Long.valueOf(50L), block.getId());
        assertTrue(provider.getRecordById(50L).isPresent());
    }

    @Test
    public void testGeneratedIdAfterExplicitFirstIdDoesNotConflict() {
        Block explicit = createBlock();
        explicit.setId(1L);
        provider.saveRecord(explicit);
        Block generated = createSecondBlock();
        generated.setId(null);

        provider.saveRecord(generated);

        assertEquals(Long.valueOf(2L), generated.getId());
    }

    @Test
    public void testGeneratedIdAfterExplicitHighIdUsesNextValue() {
        Block explicit = createBlock();
        explicit.setId(50L);
        provider.saveRecord(explicit);
        Block generated = createSecondBlock();
        generated.setId(null);

        provider.saveRecord(generated);

        assertEquals(Long.valueOf(51L), generated.getId());
    }

    @Test
    public void testPrimaryKeyRejectsDuplicateId() throws SQLException {
        Block block = createBlock();
        block.setId(7L);
        provider.saveRecord(block);

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO \"block\" (\"id\") VALUES (7)");
            fail("Duplicate id must be rejected by PRIMARY KEY");
        } catch (SQLException expected) {
            assertTrue(expected.getMessage().toLowerCase().contains("primary key")
                    || expected.getMessage().toLowerCase().contains("unique"));
        }
    }

    @Test
    public void testSaveAndFindById() {
        Block saved = provider.saveRecord(createBlock());

        Optional<Block> found = provider.getRecordById(saved.getId());

        assertTrue(found.isPresent());
        assertEquals("0xhash1", found.get().getBlockHash());
        assertEquals("0xparent1", found.get().getParentHash());
        assertEquals(Integer.valueOf(2), found.get().getTxCount());
        assertEquals(saved.getTimestamp(), found.get().getTimestamp());
        System.out.println("Найден из H2: " + found.get());
    }

    @Test
    public void testSaveExistingRecordUpdates() {
        Block block = provider.saveRecord(createBlock());
        block.setBlockHash("0xupdated");

        provider.saveRecord(block);

        assertEquals(1, provider.findAll().size());
        assertEquals("0xupdated", provider.getRecordById(block.getId()).get().getBlockHash());
    }

    @Test
    public void testFindAll() {
        provider.saveRecord(createBlock());
        provider.saveRecord(createSecondBlock());

        List<Block> blocks = provider.findAll();

        assertEquals(2, blocks.size());
        assertEquals(Long.valueOf(1L), blocks.get(0).getId());
    }

    @Test
    public void testFindByIdMissing() {
        assertFalse(provider.getRecordById(99L).isPresent());
    }

    @Test
    public void testDeleteRecord() {
        Block saved = provider.saveRecord(createBlock());

        assertTrue(provider.deleteRecord(saved));
        assertFalse(provider.deleteRecord(saved));
        assertFalse(provider.getRecordById(saved.getId()).isPresent());
        assertEquals(0, provider.findAll().size());
    }

    @Test
    public void testDeleteRecordWithoutId() {
        assertFalse(provider.deleteRecord(new Block()));
    }

    @Test
    public void testTransactionRoundtrip() {
        JdbcDataProvider<Transaction> transactionProvider =
                new JdbcDataProvider<>(Transaction.class, connection, false);
        transactionProvider.initDataSource();
        try {
            Transaction saved = transactionProvider.saveRecord(createTransaction());

            Transaction found = transactionProvider.getRecordById(saved.getId()).get();

            assertEquals("0xtx1", found.getTxHash());
            assertEquals(0, new BigDecimal("10.50").compareTo(found.getValue()));
            assertEquals(Boolean.TRUE, found.getStatus());
            assertEquals("0xfrom", found.getFromAddress());
            assertEquals("0xto", found.getToAddress());
            assertEquals(saved.getTimestamp(), found.getTimestamp());
        } finally {
            transactionProvider.close();
        }
    }

    @Test
    public void testLargeTokenAmountRoundtripMigratesLegacyColumn() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE \"tokentransfer\" ("
                    + "\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                    + "\"createdDate\" TIMESTAMP, \"txHash\" VARCHAR(2048), "
                    + "\"tokenId\" BIGINT, \"contractAddress\" VARCHAR(2048), "
                    + "\"fromAddress\" VARCHAR(2048), \"toAddress\" VARCHAR(2048), "
                    + "\"amount\" NUMERIC(30,10))");
        }
        JdbcDataProvider<TokenTransfer> transferProvider =
                new JdbcDataProvider<>(TokenTransfer.class, connection, false);
        transferProvider.initDataSource();
        try {
            BigDecimal amount = new BigDecimal(
                    "115792089237316195423570985008687907853269984665640564039457584007913129639935");
            TokenTransfer saved = transferProvider.saveRecord(new TokenTransfer(
                    "0xtxlarge", null, "0xcontract", "0xfrom", "0xto", amount));

            TokenTransfer found = transferProvider.getRecordById(saved.getId()).get();

            assertEquals(0, amount.compareTo(found.getAmount()));
        } finally {
            transferProvider.close();
        }
    }

    @Test
    public void testLogEventLongDataRoundtrip() {
        JdbcDataProvider<LogEvent> logProvider =
                new JdbcDataProvider<>(LogEvent.class, connection, false);
        logProvider.initDataSource();
        try {
            String longData = "0x" + "ab".repeat(4096);
            LogEvent saved = logProvider.saveRecord(new LogEvent(
                    "0xtxlong", "0xcontract", "0xevent", longData));

            LogEvent found = logProvider.getRecordById(saved.getId()).get();

            assertEquals(longData, found.getData());
            assertEquals(1, logProvider.findBy("data", longData).size());
        } finally {
            logProvider.close();
        }
    }

    @Test
    public void testLogEventMigratesLegacyVarcharDataColumn() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE \"logevent\" ("
                    + "\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                    + "\"createdDate\" TIMESTAMP, \"txHash\" VARCHAR(2048), "
                    + "\"contractAddress\" VARCHAR(2048), "
                    + "\"eventSignature\" VARCHAR(2048), \"data\" VARCHAR(2048))");
        }
        JdbcDataProvider<LogEvent> logProvider =
                new JdbcDataProvider<>(LogEvent.class, connection, false);
        logProvider.initDataSource();
        try {
            String longData = "0x" + "cd".repeat(4096);
            LogEvent saved = logProvider.saveRecord(new LogEvent(
                    "0xtxlegacy", "0xcontract", "0xevent", longData));

            LogEvent found = logProvider.getRecordById(saved.getId()).get();

            assertEquals(longData, found.getData());
        } finally {
            logProvider.close();
        }
    }

    @Test
    public void testAnomalyMigratesLegacyTableWithoutTransactionTxHash() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE \"anomaly\" ("
                    + "\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                    + "\"createdDate\" TIMESTAMP, \"entityType\" VARCHAR(2048), "
                    + "\"entityId\" VARCHAR(2048), \"anomalyType\" VARCHAR(2048), "
                    + "\"description\" VARCHAR(2048))");
            statement.executeUpdate("INSERT INTO \"anomaly\" (\"entityType\", \"entityId\", "
                    + "\"anomalyType\", \"description\") VALUES ('ADDRESS', '0xaddr', "
                    + "'HIGH_FREQUENCY', 'legacy')");
        }
        JdbcDataProvider<Anomaly> anomalyProvider =
                new JdbcDataProvider<>(Anomaly.class, connection, false);
        anomalyProvider.initDataSource();
        try {
            List<Anomaly> legacy = anomalyProvider.findAll();
            assertEquals(1, legacy.size());
            assertNull(legacy.get(0).getTransactionTxHash());

            Anomaly saved = anomalyProvider.saveRecord(new Anomaly(EntityType.TRANSACTION,
                    "0xtx", AnomalyType.SUSPICIOUS_VOLUME, "transaction"));
            assertEquals("0xtx", anomalyProvider.getRecordById(saved.getId())
                    .get().getTransactionTxHash());
        } finally {
            anomalyProvider.close();
        }
    }

    @Test
    public void testAddressContractRoundtrip() {
        JdbcDataProvider<Address> addressProvider =
                new JdbcDataProvider<>(Address.class, connection, false);
        addressProvider.initDataSource();
        try {
            Address saved = addressProvider.saveRecord(new Address("0xaddr", Boolean.TRUE));

            Address found = addressProvider.getRecordById(saved.getId()).get();

            assertEquals("0xaddr", found.getAddress());
            assertEquals(Boolean.TRUE, found.isContract());
            assertEquals(Boolean.TRUE, found.getContract());
        } finally {
            addressProvider.close();
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSaveNull() {
        provider.saveRecord(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDeleteNull() {
        provider.deleteRecord(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullEntityClass() {
        new JdbcDataProvider<>(null, connection);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullConnection() {
        new JdbcDataProvider<>(Block.class, null);
    }

    @Test(expected = DataProviderException.class)
    public void testUnsupportedColumnType() {
        new JdbcDataProvider<>(UnsupportedEntity.class, connection, false);
    }

    @Test(expected = DataProviderException.class)
    public void testFindAllWithoutInitializedTable() {
        new JdbcDataProvider<>(Token.class, connection, false).findAll();
    }

    @Test(expected = DataProviderException.class)
    public void testInitDataSourceFailureOnClosedConnection() throws SQLException {
        String url = "jdbc:h2:mem:closed_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        Connection closed = DbConnectionFactory.open(
                new DatabaseConfig(DbPlatform.H2, url, "blockchain", "blockchain"));
        closed.close();
        JdbcDataProvider<Block> broken = new JdbcDataProvider<>(Block.class, closed, false);

        broken.initDataSource();
    }

    @Test
    public void testCloseKeepsExternalConnectionOpen() throws SQLException {
        JdbcDataProvider<Block> external = new JdbcDataProvider<>(Block.class, connection, false);
        external.initDataSource();

        external.close();

        assertFalse(connection.isClosed());
        assertTrue(external.findAll().isEmpty());
    }

    public static class UnsupportedEntity extends BaseEntity {

        private Map<String, Object> payload;

        public Map<String, Object> getPayload() {
            return payload;
        }

        public void setPayload(Map<String, Object> payload) {
            this.payload = payload;
        }
    }
}
