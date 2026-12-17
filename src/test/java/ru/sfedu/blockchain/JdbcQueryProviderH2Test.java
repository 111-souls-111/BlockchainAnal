package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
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
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DbConnectionFactory;
import ru.sfedu.blockchain.db.DbPlatform;
import ru.sfedu.blockchain.db.JdbcDataProvider;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class JdbcQueryProviderH2Test extends TestBase {

    private Connection connection;
    private JdbcDataProvider<Block> provider;

    @Before
    public void setUp() throws SQLException {
        String url = "jdbc:h2:mem:query_" + UUID.randomUUID()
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
    public void testFindBy() {
        provider.saveRecord(createBlock());
        provider.saveRecord(createSecondBlock());

        List<Block> blocks = provider.findBy("blockHash", "0xhash2");

        assertEquals(1, blocks.size());
        assertEquals(Long.valueOf(2L), blocks.get(0).getBlockNumber());
    }

    @Test
    public void testFindByNullValue() {
        Block block = new Block(3L, "0xhash3", null, null, 0);
        provider.saveRecord(block);

        List<Block> blocks = provider.findBy("parentHash", null);

        assertEquals(1, blocks.size());
        assertEquals("0xhash3", blocks.get(0).getBlockHash());
        assertEquals(1L, provider.count("parentHash", null));
    }

    @Test
    public void testFindByMissingValueReturnsEmptyList() {
        provider.saveRecord(createBlock());

        assertTrue(provider.findBy("blockHash", "0xmissing").isEmpty());
    }

    @Test
    public void testFindOneBy() {
        provider.saveRecord(createBlock());
        provider.saveRecord(createSecondBlock());

        Optional<Block> found = provider.findOneBy("blockNumber", 2L);
        Optional<Block> missing = provider.findOneBy("blockNumber", 99L);

        assertTrue(found.isPresent());
        assertEquals("0xhash2", found.get().getBlockHash());
        assertFalse(missing.isPresent());
    }

    @Test
    public void testFindBetweenNumbers() {
        provider.saveRecord(createBlock());
        provider.saveRecord(createSecondBlock());
        provider.saveRecord(new Block(3L, "0xhash3", "0xparent3",
                LocalDateTime.of(2026, 1, 3, 12, 0), 1));

        List<Block> blocks = provider.findBetween("blockNumber", 1L, 2L);
        List<Block> none = provider.findBetween("blockNumber", 10L, 20L);

        assertEquals(2, blocks.size());
        assertEquals(Long.valueOf(1L), blocks.get(0).getBlockNumber());
        assertEquals(Long.valueOf(2L), blocks.get(1).getBlockNumber());
        assertTrue(none.isEmpty());
    }

    @Test
    public void testFindBetweenTimestamps() {
        provider.saveRecord(createBlock());
        provider.saveRecord(createSecondBlock());

        List<Block> blocks = provider.findBetween("timestamp",
                LocalDateTime.of(2026, 1, 2, 0, 0),
                LocalDateTime.of(2026, 1, 3, 0, 0));

        assertEquals(1, blocks.size());
        assertEquals("0xhash2", blocks.get(0).getBlockHash());
    }

    @Test
    public void testExistsBy() {
        provider.saveRecord(createBlock());

        assertTrue(provider.existsBy("blockHash", "0xhash1"));
        assertFalse(provider.existsBy("blockHash", "0xmissing"));
    }

    @Test
    public void testCountAndMax() {
        assertFalse(provider.max("blockNumber").isPresent());
        assertEquals(0L, provider.count());

        provider.saveRecord(createBlock());
        provider.saveRecord(createSecondBlock());

        assertEquals(2L, provider.count());
        assertEquals(1L, provider.count("txCount", 2));
        assertEquals(1L, provider.count("blockHash", "0xhash2"));
        Optional<Object> max = provider.max("blockNumber");
        assertTrue(max.isPresent());
        assertEquals(2L, ((Number) max.get()).longValue());
    }

    @Test
    public void testFindByEnumField() {
        JdbcDataProvider<Anomaly> anomalyProvider =
                new JdbcDataProvider<>(Anomaly.class, connection, false);
        anomalyProvider.initDataSource();
        anomalyProvider.saveRecord(new Anomaly(EntityType.ADDRESS, "0xaddr",
                AnomalyType.HIGH_FREQUENCY, "too many"));
        anomalyProvider.saveRecord(new Anomaly(EntityType.BLOCK, "0xblock",
                AnomalyType.SUSPICIOUS_VOLUME, "too big"));

        List<Anomaly> found = anomalyProvider.findBy("anomalyType", AnomalyType.HIGH_FREQUENCY);
        List<Anomaly> none = anomalyProvider.findBy("entityType", EntityType.TRANSACTION);

        assertEquals(1, found.size());
        assertEquals("0xaddr", found.get(0).getEntityId());
        assertTrue(none.isEmpty());
    }

    @Test
    public void testInheritedEntitiesPersistAndQuery() {
        JdbcDataProvider<Token> tokenProvider = new JdbcDataProvider<>(Token.class, connection, false);
        tokenProvider.initDataSource();
        Token token = new Token(7L, "0xtoken", "USDT", "Tether", 6);
        tokenProvider.saveRecord(token);
        assertTrue(token.getId() != null);
        assertEquals("USDT", tokenProvider.findOneBy("symbol", "USDT").get().getSymbol());

        JdbcDataProvider<IndexerStatus> statusProvider =
                new JdbcDataProvider<>(IndexerStatus.class, connection, false);
        statusProvider.initDataSource();
        statusProvider.saveRecord(new IndexerStatus(100L, IndexerState.SYNCING));
        assertEquals(IndexerState.SYNCING,
                statusProvider.findOneBy("status", IndexerState.SYNCING).get().getStatus());

        JdbcDataProvider<Reorganization> reorgProvider =
                new JdbcDataProvider<>(Reorganization.class, connection, false);
        reorgProvider.initDataSource();
        reorgProvider.saveRecord(new Reorganization(10L, "0xold", "0xnew"));
        assertEquals("0xnew", reorgProvider.findOneBy("oldHash", "0xold").get().getNewHash());

        assertTrue(token instanceof BaseEntity);
        assertTrue(new IndexerStatus() instanceof BaseEntity);
        assertTrue(new Reorganization() instanceof BaseEntity);
        assertTrue(new Anomaly() instanceof BaseEntity);
    }

    @Test
    public void testIndexesAreCreated() throws SQLException {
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
    public void testFindByNullColumn() {
        provider.findBy(null, "value");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByBlankColumn() {
        provider.findBy("  ", "value");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByUnknownColumn() {
        provider.findBy("unknown", "value");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByInjectionColumn() {
        provider.findBy("blockHash\" = 'x' OR 1=1 --", "value");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindOneByUnknownColumn() {
        provider.findOneBy("drop table block", "x");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindBetweenNullColumn() {
        provider.findBetween(null, 1L, 2L);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindBetweenNullFrom() {
        provider.findBetween("blockNumber", null, 2L);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindBetweenNullTo() {
        provider.findBetween("blockNumber", 1L, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testExistsByUnknownColumn() {
        provider.existsBy("unknown", "x");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testCountByUnknownColumn() {
        provider.count("unknown", "x");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testMaxUnknownColumn() {
        provider.max("unknown");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testMaxNullColumn() {
        provider.max(null);
    }

    private Set<String> indexNames(String table) throws SQLException {
        Set<String> names = new HashSet<>();
        try (ResultSet resultSet = connection.getMetaData()
                .getIndexInfo(null, null, table, false, false)) {
            while (resultSet.next()) {
                String name = resultSet.getString("INDEX_NAME");
                if (name != null) {
                    names.add(name.toLowerCase(Locale.ROOT));
                }
            }
        }
        return names;
    }
}
