package ru.sfedu.blockchain;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.history.HistoryRecorder;
import ru.sfedu.blockchain.history.MongoHistoryRepository;

import static org.junit.Assert.assertEquals;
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

        HistoryContent content = recorder.record("saveBlock", Status.SUCCESS, new Block(1L, "0xhash"));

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

        HistoryContent content = recorder.record("saveBlock", Status.FAULT, new Block(2L, "0xother"));

        assertEquals("alice", content.getActor());
        assertEquals(Status.FAULT, content.getStatus());
        assertEquals(1, repository.count());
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
}
