package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.dataprovider.IDataProvider;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DatabaseProviderFactory;
import ru.sfedu.blockchain.db.DbPlatform;
import ru.sfedu.blockchain.db.IQueryProvider;

import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DatabaseProviderFactoryTest extends TestBase {

    private DatabaseConfig h2Config() {
        String url = "jdbc:h2:mem:factory_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        return new DatabaseConfig(DbPlatform.H2, url, "blockchain", "blockchain");
    }

    @Test
    public void testCreateH2Provider() {
        try (IDataProvider<Block> provider = DatabaseProviderFactory.create(h2Config(), Block.class)) {
            provider.initDataSource();
            Block saved = provider.saveRecord(createBlock());

            assertEquals(1, provider.findAll().size());
            assertEquals("0xhash1", provider.getRecordById(saved.getId()).get().getBlockHash());
        }
    }

    @Test
    public void testCreateProviderWithJvmConfig() {
        DatabaseConfig config = h2Config();
        System.setProperty(Constants.DB_PLATFORM_PROPERTY, config.getPlatform().name());
        System.setProperty(Constants.DB_URL_PROPERTY, config.getUrl());
        try (IDataProvider<Block> provider = DatabaseProviderFactory.create(Block.class)) {
            provider.initDataSource();

            assertFalse(provider.getRecordById(1L).isPresent());
        } finally {
            System.clearProperty(Constants.DB_PLATFORM_PROPERTY);
            System.clearProperty(Constants.DB_URL_PROPERTY);
        }
    }

    @Test
    public void testCreateQueryProvider() {
        try (IQueryProvider<Block> provider = DatabaseProviderFactory.createQuery(h2Config(), Block.class)) {
            provider.initDataSource();
            provider.saveRecord(createBlock());
            provider.saveRecord(createSecondBlock());

            assertEquals(2L, provider.count());
            assertEquals("0xhash2", provider.findOneBy("blockNumber", 2L).get().getBlockHash());
            assertEquals(1, provider.findBetween("blockNumber", 1L, 1L).size());
            assertTrue(provider.existsBy("blockHash", "0xhash1"));
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void testCreateQueryNullConfig() {
        DatabaseProviderFactory.createQuery(null, Block.class);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testCreateQueryNullEntityClass() {
        DatabaseProviderFactory.createQuery(h2Config(), null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullConfig() {
        DatabaseProviderFactory.create(null, Block.class);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullEntityClass() {
        DatabaseProviderFactory.create(h2Config(), null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testUrlDoesNotMatchPlatform() {
        DatabaseConfig config = new DatabaseConfig(
                DbPlatform.POSTGRES, "jdbc:h2:mem:wrong", "blockchain", "blockchain");

        DatabaseProviderFactory.create(config, Block.class);
    }
}
