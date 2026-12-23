package ru.sfedu.blockchain;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.dataprovider.DataProviderFactory;
import ru.sfedu.blockchain.dataprovider.HistoryAwareDataProvider;
import ru.sfedu.blockchain.dataprovider.IDataProvider;
import ru.sfedu.blockchain.dataprovider.ProviderType;
import ru.sfedu.blockchain.history.HistoryRecorder;
import ru.sfedu.blockchain.history.IHistoryRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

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

    @Test
    public void testCreateCsvProviderUsesDataDirProperty() throws IOException {
        Path directory = temporaryFolder.newFolder("default-dir").toPath();
        System.setProperty(Constants.DATA_DIR_PROPERTY, directory.toString());
        IDataProvider<Block> provider = DataProviderFactory.create(ProviderType.CSV, Block.class);
        try {
            provider.initDataSource();
            provider.saveRecord(createBlock());

            assertTrue(Files.exists(directory.resolve("block.csv")));
            assertEquals(1, provider.findAll().size());
        } finally {
            provider.close();
            System.clearProperty(Constants.DATA_DIR_PROPERTY);
        }
    }

    @Test
    public void testCreateXmlProviderWithRecorder() throws IOException {
        Path directory = temporaryFolder.newFolder("recorded").toPath();
        HistoryRecorder recorder = new HistoryRecorder(new NoOpHistoryRepository(), "tester");

        IDataProvider<Block> provider = DataProviderFactory.create(
                ProviderType.XML, Block.class, directory, recorder);
        provider.initDataSource();
        try {
            provider.saveRecord(createBlock());

            assertTrue(provider instanceof HistoryAwareDataProvider);
            assertEquals(1, provider.findAll().size());
        } finally {
            provider.close();
        }
    }

    @Test
    public void testCreateXmlProviderWithRecorderAndDataDirProperty() throws IOException {
        Path directory = temporaryFolder.newFolder("recorded-default").toPath();
        System.setProperty(Constants.DATA_DIR_PROPERTY, directory.toString());
        HistoryRecorder recorder = new HistoryRecorder(new NoOpHistoryRepository(), "tester");
        IDataProvider<Block> provider = DataProviderFactory.create(
                ProviderType.XML, Block.class, recorder);
        try {
            provider.initDataSource();
            provider.saveRecord(createBlock());

            assertTrue(Files.exists(directory.resolve("block.xml")));
            assertEquals(1, provider.findAll().size());
        } finally {
            provider.close();
            System.clearProperty(Constants.DATA_DIR_PROPERTY);
        }
    }

    private static class NoOpHistoryRepository implements IHistoryRepository {

        @Override
        public void init() {
        }

        @Override
        public HistoryContent save(HistoryContent content) {
            return content;
        }

        @Override
        public Optional<HistoryContent> findById(String id) {
            return Optional.empty();
        }

        @Override
        public List<HistoryContent> findByClassName(String className) {
            return Collections.emptyList();
        }

        @Override
        public List<HistoryContent> findByActor(String actor) {
            return Collections.emptyList();
        }

        @Override
        public List<HistoryContent> findByStatus(Status status) {
            return Collections.emptyList();
        }

        @Override
        public List<HistoryContent> findAll() {
            return Collections.emptyList();
        }

        @Override
        public boolean deleteById(String id) {
            return false;
        }

        @Override
        public long count() {
            return 0L;
        }

        @Override
        public void close() {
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
