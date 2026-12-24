package ru.sfedu.blockchain;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class JdbcDataProviderPostgresTest extends TestBase {

    private static final String[] TABLES = {
            "tokentransfer", "logevent", "token", "transaction", "address", "block",
            "anomaly", "reorganization", "indexerstatus"
    };

    private static EmbeddedPostgres postgres;

    private Connection connection;
    private JdbcDataProvider<Block> provider;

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
        provider = new JdbcDataProvider<>(Block.class, connection);
        provider.initDataSource();
    }

    @After
    public void tearDown() {
        provider.close();
    }

    private void dropTable(String table) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS \"" + table + "\" CASCADE");
        }
    }

    private void ensureBlock(long blockNumber, String blockHash) {
        if (!provider.existsBy("blockNumber", blockNumber)) {
            provider.saveRecord(new Block(blockNumber, blockHash, null,
                    LocalDateTime.of(2026, 1, 1, 12, 0), 2));
        }
    }

    private Address ensureAddress(String address, boolean contract) {
        JdbcDataProvider<Address> addressProvider =
                new JdbcDataProvider<>(Address.class, connection, false);
        addressProvider.initDataSource();
        try {
            Optional<Address> existing = addressProvider.findOneBy("address", address);
            if (existing.isPresent()) {
                return existing.get();
            }
            return addressProvider.saveRecord(new Address(address, contract));
        } finally {
            addressProvider.close();
        }
    }

    private Transaction ensureTransaction(String txHash) {
        ensureBlock(1L, "0xhash1");
        ensureAddress("0xfrom", false);
        ensureAddress("0xto", false);
        JdbcDataProvider<Transaction> transactionProvider =
                new JdbcDataProvider<>(Transaction.class, connection, false);
        transactionProvider.initDataSource();
        try {
            Optional<Transaction> existing = transactionProvider.findOneBy("txHash", txHash);
            if (existing.isPresent()) {
                return existing.get();
            }
            Transaction transaction = new Transaction(txHash, new BigDecimal("10.50"));
            transaction.setTimestamp(LocalDateTime.of(2026, 2, 3, 10, 15));
            transaction.setBlockNumber(1L);
            transaction.setFromAddress("0xfrom");
            transaction.setToAddress("0xto");
            transaction.setStatus(Boolean.TRUE);
            return transactionProvider.saveRecord(transaction);
        } finally {
            transactionProvider.close();
        }
    }

    private Token ensureToken(String contractAddress) {
        ensureAddress(contractAddress, true);
        JdbcDataProvider<Token> tokenProvider =
                new JdbcDataProvider<>(Token.class, connection, false);
        tokenProvider.initDataSource();
        try {
            Optional<Token> existing = tokenProvider.findOneBy("contractAddress", contractAddress);
            if (existing.isPresent()) {
                return existing.get();
            }
            return tokenProvider.saveRecord(new Token(null, contractAddress, "TKN", "Token", 18));
        } finally {
            tokenProvider.close();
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
        System.out.println("Найден из PostgreSQL: " + found.get());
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
        assertEquals(Long.valueOf(2L), blocks.get(1).getId());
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
        assertEquals(0, provider.findAll().size());
    }

    @Test
    public void testDeleteRecordWithoutId() {
        assertFalse(provider.deleteRecord(new Block()));
    }

    @Test
    public void testFindByAndFindOneBy() {
        provider.saveRecord(createBlock());
        provider.saveRecord(createSecondBlock());

        List<Block> byHash = provider.findBy("blockHash", "0xhash2");
        Optional<Block> byNumber = provider.findOneBy("blockNumber", 1L);

        assertEquals(1, byHash.size());
        assertEquals(Long.valueOf(2L), byHash.get(0).getBlockNumber());
        assertTrue(byNumber.isPresent());
        assertEquals("0xhash1", byNumber.get().getBlockHash());
        assertFalse(provider.findOneBy("blockNumber", 99L).isPresent());
        assertTrue(provider.findBy("blockHash", null).isEmpty());
    }

    @Test
    public void testFindBetweenExistsCountAndMax() {
        Block third = new Block(3L, "0xhash3", null,
                LocalDateTime.of(2026, 1, 3, 12, 0), 2);
        provider.saveRecord(createBlock());
        provider.saveRecord(createSecondBlock());
        provider.saveRecord(third);

        List<Block> range = provider.findBetween("blockNumber", 1L, 2L);
        List<Block> nullParents = provider.findBy("parentHash", null);

        assertEquals(2, range.size());
        assertEquals(Long.valueOf(1L), range.get(0).getBlockNumber());
        assertEquals(1, nullParents.size());
        assertEquals("0xhash3", nullParents.get(0).getBlockHash());
        assertTrue(provider.findBetween("blockNumber", 10L, 20L).isEmpty());
        assertTrue(provider.existsBy("blockHash", "0xhash3"));
        assertFalse(provider.existsBy("blockHash", "0xmissing"));
        assertEquals(3L, provider.count());
        assertEquals(2L, provider.count("txCount", 2));
        assertEquals(3L, ((Number) provider.max("blockNumber").get()).longValue());
    }

    @Test
    public void testQueryOnTransactions() {
        ensureBlock(1L, "0xhash1");
        ensureBlock(2L, "0xhash2");
        ensureAddress("0xfrom", false);
        ensureAddress("0xto", false);
        JdbcDataProvider<Transaction> transactionProvider =
                new JdbcDataProvider<>(Transaction.class, connection, false);
        transactionProvider.initDataSource();
        try {
            Transaction saved = transactionProvider.saveRecord(createTransaction());
            Transaction second = createTransaction();
            second.setTxHash("0xtx2");
            second.setBlockNumber(2L);
            transactionProvider.saveRecord(second);

            List<Transaction> byFrom = transactionProvider.findBy("fromAddress", "0xfrom");
            List<Transaction> byBlock = transactionProvider.findBetween("blockNumber", 1L, 1L);
            Optional<Object> maxBlock = transactionProvider.max("blockNumber");
            boolean exists = transactionProvider.existsBy("txHash", "0xtx2");
            long count = transactionProvider.count("toAddress", "0xto");

            assertEquals(2, byFrom.size());
            assertEquals(1, byBlock.size());
            assertEquals(saved.getTxHash(), byBlock.get(0).getTxHash());
            assertEquals(2L, ((Number) maxBlock.get()).longValue());
            assertTrue(exists);
            assertEquals(2L, count);
        } finally {
            transactionProvider.close();
        }
    }

    @Test
    public void testIndexesCreated() throws SQLException {
        dropTable("logevent");
        dropTable("tokentransfer");
        JdbcDataProvider<Transaction> transactionProvider =
                new JdbcDataProvider<>(Transaction.class, connection, false);
        transactionProvider.initDataSource();
        JdbcDataProvider<LogEvent> logProvider =
                new JdbcDataProvider<>(LogEvent.class, connection, false);
        logProvider.initDataSource();
        JdbcDataProvider<TokenTransfer> transferProvider =
                new JdbcDataProvider<>(TokenTransfer.class, connection, false);
        transferProvider.initDataSource();

        Set<String> blockIndexes = indexNames("block");
        assertTrue(blockIndexes.contains("idx_block_blocknumber"));
        assertTrue(blockIndexes.contains("idx_block_blockhash"));
        assertTrue(blockIndexes.contains("idx_block_timestamp"));

        Set<String> transactionIndexes = indexNames("transaction");
        assertTrue(transactionIndexes.contains("idx_transaction_txhash"));
        assertTrue(transactionIndexes.contains("idx_transaction_fromaddress"));
        assertTrue(transactionIndexes.contains("idx_transaction_toaddress"));

        assertTrue(indexNames("logevent").contains("idx_logevent_contractaddress"));
        assertTrue(indexNames("tokentransfer").contains("idx_tokentransfer_contractaddress"));
        assertTrue(indexNames("tokentransfer").contains("idx_tokentransfer_fromaddress"));
        assertTrue(indexNames("tokentransfer").contains("idx_tokentransfer_toaddress"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testUnknownColumnRejected() {
        provider.findBy("unknownColumn", "x");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullColumnRejected() {
        provider.findBetween(null, 1L, 2L);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullRangeBoundaryRejected() {
        provider.findBetween("blockNumber", 1L, null);
    }

    @Test
    public void testLargeTokenAmountRoundtrip() {
        Transaction transaction = ensureTransaction("0xtxlarge");
        Token token = ensureToken("0xcontract");
        JdbcDataProvider<TokenTransfer> transferProvider =
                new JdbcDataProvider<>(TokenTransfer.class, connection, false);
        transferProvider.initDataSource();
        try {
            BigDecimal amount = new BigDecimal(
                    "115792089237316195423570985008687907853269984665640564039457584007913129639935");
            TokenTransfer saved = transferProvider.saveRecord(new TokenTransfer(
                    transaction.getTxHash(), token.getId(), "0xcontract",
                    "0xfrom", "0xto", amount));

            TokenTransfer found = transferProvider.getRecordById(saved.getId()).get();

            assertEquals(0, amount.compareTo(found.getAmount()));
            assertEquals("0xtxlarge", found.getTxHash());
        } finally {
            transferProvider.close();
        }
    }

    private Set<String> indexNames(String table) throws SQLException {
        Set<String> names = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT indexname FROM pg_indexes WHERE tablename = ?")) {
            statement.setString(1, table);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    names.add(resultSet.getString(1).toLowerCase(Locale.ROOT));
                }
            }
        }
        return names;
    }

    @Test
    public void testLogEventLongDataRoundtrip() throws SQLException {
        ensureTransaction("0xtxlong");
        ensureAddress("0xcontract", true);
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
            assertEquals("text", columnType("logevent", "data"));
        } finally {
            logProvider.close();
        }
    }

    @Test
    public void testLogEventMigratesLegacyVarcharDataColumn() throws SQLException {
        ensureTransaction("0xtxlegacy");
        ensureAddress("0xcontract", true);
        dropTable("logevent");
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
            assertEquals("text", columnType("logevent", "data"));
        } finally {
            logProvider.close();
        }
    }

    private String columnType(String table, String column) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT data_type FROM information_schema.columns "
                        + "WHERE table_name = ? AND column_name = ?")) {
            statement.setString(1, table);
            statement.setString(2, column);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
    }

    @Test
    public void testTransactionRoundtrip() {
        ensureTransaction("0xtx1");
        JdbcDataProvider<Transaction> transactionProvider =
                new JdbcDataProvider<>(Transaction.class, connection, false);
        transactionProvider.initDataSource();
        try {
            Transaction saved = transactionProvider.findOneBy("txHash", "0xtx1").get();

            Transaction found = transactionProvider.getRecordById(saved.getId()).get();

            assertEquals("0xtx1", found.getTxHash());
            assertEquals(0, new BigDecimal("10.50").compareTo(found.getValue()));
            assertEquals(Boolean.TRUE, found.getStatus());
            assertEquals("0xfrom", found.getFromAddress());
        } finally {
            transactionProvider.close();
        }
    }
}
