package ru.sfedu.blockchain;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.history.HistoryException;
import ru.sfedu.blockchain.history.HistoryRecorder;
import ru.sfedu.blockchain.history.IHistoryRepository;
import ru.sfedu.blockchain.history.MongoHistoryRepository;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HistoryRecorderTest {

    private MongoServer server;
    private MongoHistoryRepository repository;

    @Before
    public void setUp() {
        server = new MongoServer(new MemoryBackend());
        repository = new MongoHistoryRepository(
                server.bindAndGetConnectionString(), "blockchain_test", Constants.HISTORY_COLLECTION);
        repository.init();
    }

    @After
    public void tearDown() {
        if (repository != null) {
            repository.close();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    @Test
    public void testRecordUsesDefaultActor() {
        HistoryRecorder recorder = new HistoryRecorder(repository, null);

        HistoryContent content = recorder.record("saveBlock", Status.SUCCESS, new Block(1L, "0xhash")).get();

        assertEquals(Constants.DEFAULT_ACTOR, content.getActor());
        assertEquals("Block", content.getClassName());
        assertEquals("saveBlock", content.getMethodName());
        assertEquals(Status.SUCCESS, content.getStatus());
        assertEquals("0xhash", content.getObject().get("blockHash"));
        assertTrue(repository.findById(content.getId()).isPresent());
    }

    @Test
    public void testRecordUsesExplicitActor() {
        HistoryRecorder recorder = new HistoryRecorder(repository, "alice");

        HistoryContent content = recorder.record("saveBlock", Status.FAULT, new Block(2L, "0xother")).get();

        assertEquals("alice", content.getActor());
        assertEquals(Status.FAULT, content.getStatus());
        assertEquals(1, repository.count());
    }

    @Test
    public void testUnavailableHistoryDoesNotBreakOperation() {
        HistoryRecorder recorder = new HistoryRecorder(new FailingHistoryRepository(), "system");

        Optional<HistoryContent> result = recorder.record(
                "saveBlock", Status.SUCCESS, new Block(3L, "0xfail"));

        assertFalse(result.isPresent());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullRepository() {
        new HistoryRecorder(null, "system");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullObject() {
        new HistoryRecorder(repository, "system").record("saveBlock", Status.SUCCESS, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBlankMethodName() {
        new HistoryRecorder(repository, "system").record("  ", Status.SUCCESS, new Block(1L, "0xhash"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullStatus() {
        new HistoryRecorder(repository, "system").record("saveBlock", null, new Block(1L, "0xhash"));
    }

    private static class FailingHistoryRepository implements IHistoryRepository {

        @Override
        public void init() {
        }

        @Override
        public HistoryContent save(HistoryContent content) {
            throw new HistoryException("MongoDB is unavailable");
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
            return 0;
        }

        @Override
        public void close() {
        }
    }
}
