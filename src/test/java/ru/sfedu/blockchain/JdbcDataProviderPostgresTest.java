package ru.sfedu.blockchain;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DbConnectionFactory;
import ru.sfedu.blockchain.db.DbPlatform;
import ru.sfedu.blockchain.db.JdbcDataProvider;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class JdbcDataProviderPostgresTest extends TestBase {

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
        dropTable("block");
        dropTable("transaction");
        provider = new JdbcDataProvider<>(Block.class, connection);
        provider.initDataSource();
    }

    @After
    public void tearDown() {
        provider.close();
    }

    private void dropTable(String table) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS \"" + table + "\"");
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
        } finally {
            transactionProvider.close();
        }
    }
}
