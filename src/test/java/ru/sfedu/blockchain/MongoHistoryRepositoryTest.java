package ru.sfedu.blockchain;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.history.MongoHistoryRepository;
import ru.sfedu.blockchain.util.JsonConverter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class MongoHistoryRepositoryTest {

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

    private HistoryContent blockHistory(String actor, Status status) {
        Block block = new Block(1L, "0xhash");
        return new HistoryContent(null, Block.class.getSimpleName(), actor, "saveBlock",
                JsonConverter.objectToMap(block), status);
    }

    private HistoryContent transactionHistory(String actor, Status status) {
        Transaction transaction = new Transaction("0xtx", new BigDecimal("10.5"));
        return new HistoryContent(null, Transaction.class.getSimpleName(), actor, "saveTransaction",
                JsonConverter.objectToMap(transaction), status);
    }

    @Test
    public void testSaveAssignsIdAndFindById() {
        HistoryContent saved = repository.save(blockHistory("system", Status.SUCCESS));

        assertNotNull(saved.getId());

        Optional<HistoryContent> found = repository.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Block", found.get().getClassName());
        assertEquals("system", found.get().getActor());
        assertEquals("saveBlock", found.get().getMethodName());
        assertEquals(Status.SUCCESS, found.get().getStatus());
        assertEquals("0xhash", found.get().getObject().get("blockHash"));
        System.out.println("Сохранено и найдено: " + found.get());
    }

    @Test
    public void testSaveKeepsProvidedId() {
        HistoryContent content = blockHistory("system", Status.SUCCESS);
        content.setId("fixed-id");

        repository.save(content);

        assertEquals("fixed-id", content.getId());
        assertTrue(repository.findById("fixed-id").isPresent());
    }

    @Test
    public void testFindByClassName() {
        repository.save(blockHistory("system", Status.SUCCESS));
        repository.save(blockHistory("system", Status.FAULT));
        repository.save(transactionHistory("system", Status.SUCCESS));

        List<HistoryContent> blocks = repository.findByClassName("Block");
        List<HistoryContent> transactions = repository.findByClassName("Transaction");

        assertEquals(2, blocks.size());
        assertEquals(1, transactions.size());
        assertTrue(blocks.stream().allMatch(item -> "Block".equals(item.getClassName())));
    }

    @Test
    public void testFindByActor() {
        repository.save(blockHistory("alice", Status.SUCCESS));
        repository.save(blockHistory("bob", Status.SUCCESS));

        List<HistoryContent> aliceRecords = repository.findByActor("alice");

        assertEquals(1, aliceRecords.size());
        assertEquals("alice", aliceRecords.get(0).getActor());
    }

    @Test
    public void testFindByStatus() {
        repository.save(blockHistory("system", Status.SUCCESS));
        repository.save(blockHistory("system", Status.FAULT));

        List<HistoryContent> faults = repository.findByStatus(Status.FAULT);

        assertEquals(1, faults.size());
        assertEquals(Status.FAULT, faults.get(0).getStatus());
    }

    @Test
    public void testFindAllAndCount() {
        repository.save(blockHistory("system", Status.SUCCESS));
        repository.save(transactionHistory("system", Status.SUCCESS));

        assertEquals(2, repository.count());
        assertEquals(2, repository.findAll().size());
    }

    @Test
    public void testDeleteById() {
        HistoryContent saved = repository.save(blockHistory("system", Status.SUCCESS));

        assertTrue(repository.deleteById(saved.getId()));
        assertFalse(repository.deleteById(saved.getId()));
        assertFalse(repository.findById(saved.getId()).isPresent());
    }

    @Test
    public void testFindByIdMissing() {
        assertFalse(repository.findById("missing").isPresent());
    }

    @Test
    public void testEmptyRepository() {
        assertEquals(0, repository.count());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSaveNull() {
        repository.save(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByIdNull() {
        repository.findById(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByIdBlank() {
        repository.findById("   ");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByStatusNull() {
        repository.findByStatus(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByClassNameNull() {
        repository.findByClassName(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByClassNameBlank() {
        repository.findByClassName("  ");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByActorNull() {
        repository.findByActor(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindByActorBlank() {
        repository.findByActor("  ");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDeleteByIdNull() {
        repository.deleteById(null);
    }
}
