package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.dataprovider.CsvDataProvider;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CsvDataProviderTest extends TestBase {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private CsvDataProvider<Block> provider;
    private Path file;

    @Before
    public void setUp() throws IOException {
        file = temporaryFolder.newFolder("data").toPath().resolve("block.csv");
        provider = new CsvDataProvider<>(Block.class, file);
        provider.initDataSource();
    }

    @After
    public void tearDown() {
        provider.close();
    }

    @Test
    public void testInitCreatesFileWithHeader() throws IOException {
        assertTrue(Files.exists(file));
        String header = Files.readAllLines(file).get(0);
        assertTrue(header.contains("blockHash"));
        assertTrue(header.contains("id"));
        System.out.println("CSV header: " + header);
    }

    @Test
    public void testSaveAssignsId() {
        Block block = createBlock();
        block.setId(null);

        provider.saveRecord(block);

        assertNotNull(block.getId());
        assertEquals(Long.valueOf(1L), block.getId());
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
    public void testSaveAndFindById() {
        Block saved = provider.saveRecord(createBlock());

        Optional<Block> found = provider.getRecordById(saved.getId());

        assertTrue(found.isPresent());
        assertEquals("0xhash1", found.get().getBlockHash());
        assertEquals("0xparent1", found.get().getParentHash());
        assertEquals(Integer.valueOf(2), found.get().getTxCount());
        assertEquals(saved.getTimestamp(), found.get().getTimestamp());
        System.out.println("Найден из CSV: " + found.get());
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
        assertFalse(provider.getRecordById(saved.getId()).isPresent());
        assertEquals(0, provider.findAll().size());
    }

    @Test
    public void testDeleteRecordWithoutId() {
        assertFalse(provider.deleteRecord(new Block()));
    }

    @Test
    public void testTransactionRoundtrip() throws IOException {
        Path transactionFile = temporaryFolder.newFolder("tx").toPath().resolve("transaction.csv");
        CsvDataProvider<Transaction> transactionProvider = new CsvDataProvider<>(Transaction.class, transactionFile);
        transactionProvider.initDataSource();
        try {
            Transaction saved = transactionProvider.saveRecord(createTransaction());

            Transaction found = transactionProvider.getRecordById(saved.getId()).get();

            assertEquals("0xtx1", found.getTxHash());
            assertEquals(0, new BigDecimal("10.50").compareTo(found.getValue()));
            assertEquals(Boolean.TRUE, found.getStatus());
            assertEquals("0xfrom", found.getFromAddress());
            assertEquals(saved.getTimestamp(), found.getTimestamp());
        } finally {
            transactionProvider.close();
        }
    }

    @Test
    public void testInitCreatesDirectories() throws IOException {
        Path nested = temporaryFolder.getRoot().toPath().resolve("nested/dir/block.csv");
        CsvDataProvider<Block> nestedProvider = new CsvDataProvider<>(Block.class, nested);
        nestedProvider.initDataSource();

        assertTrue(Files.exists(nested));
        nestedProvider.close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSaveNull() {
        provider.saveRecord(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDeleteNull() {
        provider.deleteRecord(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullEntityClass() {
        new CsvDataProvider<>(null, file);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullFile() {
        new CsvDataProvider<>(Block.class, null);
    }
}
