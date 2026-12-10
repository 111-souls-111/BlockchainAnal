package ru.sfedu.blockchain;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.dataprovider.DataProviderFactory;
import ru.sfedu.blockchain.dataprovider.IDataProvider;
import ru.sfedu.blockchain.dataprovider.ProviderType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DataProviderFactoryTest extends TestBase {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void testCreateCsvProvider() throws IOException {
        Path directory = temporaryFolder.newFolder("csv").toPath();

        IDataProvider<Block> provider = DataProviderFactory.create(ProviderType.CSV, Block.class, directory);
        provider.initDataSource();
        try {
            provider.saveRecord(createBlock());

            assertEquals(1, provider.findAll().size());
            assertTrue(Files.exists(directory.resolve("block.csv")));
        } finally {
            provider.close();
        }
    }

    @Test
    public void testCreateXmlProvider() throws IOException {
        Path directory = temporaryFolder.newFolder("xml").toPath();

        IDataProvider<Block> provider = DataProviderFactory.create(ProviderType.XML, Block.class, directory);
        provider.initDataSource();
        try {
            provider.saveRecord(createBlock());

            assertEquals(1, provider.findAll().size());
            assertTrue(Files.exists(directory.resolve("block.xml")));
        } finally {
            provider.close();
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullType() {
        DataProviderFactory.create(null, Block.class, temporaryFolder.getRoot().toPath());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullEntityClass() {
        DataProviderFactory.create(ProviderType.CSV, null, temporaryFolder.getRoot().toPath());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullDirectory() {
        DataProviderFactory.create(ProviderType.CSV, Block.class, (Path) null);
    }
}
