package ru.sfedu.blockchain;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.dataprovider.DataProviderException;
import ru.sfedu.blockchain.dataprovider.DataProviderFactory;
import ru.sfedu.blockchain.dataprovider.HistoryAwareDataProvider;
import ru.sfedu.blockchain.dataprovider.IDataProvider;
import ru.sfedu.blockchain.dataprovider.ProviderType;
import ru.sfedu.blockchain.history.HistoryException;
import ru.sfedu.blockchain.history.HistoryRecorder;
import ru.sfedu.blockchain.history.IHistoryRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class HistoryAwareDataProviderTest extends TestBase {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private CapturingHistoryRepository repository;
    private HistoryRecorder recorder;
    private IDataProvider<Block> provider;

    @Before
    public void setUp() throws Exception {
        repository = new CapturingHistoryRepository();
        recorder = new HistoryRecorder(repository, "tester");
        provider = DataProviderFactory.create(
                ProviderType.CSV, Block.class, temporaryFolder.newFolder("data").toPath(), recorder);
        provider.initDataSource();
    }

    @Test
    public void testSaveRecordWritesHistory() {
        Block block = createBlock();

        Block saved = provider.saveRecord(block);

        assertNotNull(saved.getId());
        assertEquals(1, repository.saved.size());
        HistoryContent content = repository.saved.get(0);
        assertEquals("saveRecord", content.getMethodName());
        assertEquals(Status.SUCCESS, content.getStatus());
        assertEquals("Block", content.getClassName());
        assertEquals("tester", content.getActor());
        assertEquals("0xhash1", content.getObject().get("blockHash"));
        System.out.println("История сохранения: " + content);
    }

    @Test
    public void testDeleteRecordWritesHistory() {
        Block saved = provider.saveRecord(createBlock());

        assertTrue(provider.deleteRecord(saved));

        assertEquals(2, repository.saved.size());
        HistoryContent content = repository.saved.get(1);
        assertEquals("deleteRecord", content.getMethodName());
        assertEquals(Status.SUCCESS, content.getStatus());
    }

    @Test
    public void testDeleteMissingRecordWritesFault() {
        Block block = createBlock();
        block.setId(999L);

        assertFalse(provider.deleteRecord(block));

        assertEquals(1, repository.saved.size());
        assertEquals(Status.FAULT, repository.saved.get(0).getStatus());
    }

    @Test
    public void testReadOperationsDelegate() {
        Block saved = provider.saveRecord(createBlock());

        Optional<Block> found = provider.getRecordById(saved.getId());

        assertTrue(found.isPresent());
        assertEquals("0xhash1", found.get().getBlockHash());
        assertEquals(1, provider.findAll().size());
    }

    @Test
    public void testHistoryFailureDoesNotBreakSave() throws Exception {
        HistoryRecorder failing = new HistoryRecorder(new FailingHistoryRepository(), "system");
        IDataProvider<Block> decorated = new HistoryAwareDataProvider<>(
                DataProviderFactory.create(ProviderType.CSV, Block.class,
                        temporaryFolder.newFolder("fallback").toPath()), failing);
        decorated.initDataSource();

        Block saved = decorated.saveRecord(createBlock());

        assertNotNull(saved.getId());
        assertEquals(1, decorated.findAll().size());
    }

    @Test
    public void testDelegateFailureIsRecordedAndRethrown() {
        HistoryAwareDataProvider<Block> decorated = new HistoryAwareDataProvider<>(
                new FailingDataProvider(), recorder);

        try {
            decorated.saveRecord(createBlock());
        } catch (DataProviderException ex) {
            assertEquals(1, repository.saved.size());
            assertEquals(Status.FAULT, repository.saved.get(0).getStatus());
            return;
        }
        throw new AssertionError("DataProviderException expected");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullDelegate() {
        new HistoryAwareDataProvider<>(null, recorder);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullRecorder() {
        new HistoryAwareDataProvider<>(provider, null);
    }

    private static class CapturingHistoryRepository implements IHistoryRepository {

        private final List<HistoryContent> saved = new ArrayList<>();

        @Override
        public void init() {
        }

        @Override
        public HistoryContent save(HistoryContent content) {
            saved.add(content);
            return content;
        }

        @Override
        public Optional<HistoryContent> findById(String id) {
            return saved.stream().filter(item -> id.equals(item.getId())).findFirst();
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
            return saved;
        }

        @Override
        public boolean deleteById(String id) {
            return saved.removeIf(item -> id.equals(item.getId()));
        }

        @Override
        public long count() {
            return saved.size();
        }

        @Override
        public void close() {
        }
    }

    private static class FailingHistoryRepository extends CapturingHistoryRepository {

        @Override
        public HistoryContent save(HistoryContent content) {
            throw new HistoryException("MongoDB is unavailable");
        }
    }

    private static class FailingDataProvider implements IDataProvider<Block> {

        @Override
        public void initDataSource() {
        }

        @Override
        public Block saveRecord(Block record) {
            throw new DataProviderException("Cannot save record");
        }

        @Override
        public boolean deleteRecord(Block record) {
            return false;
        }

        @Override
        public Optional<Block> getRecordById(long id) {
            return Optional.empty();
        }

        @Override
        public List<Block> findAll() {
            return Collections.emptyList();
        }

        @Override
        public void close() {
        }
    }
}
