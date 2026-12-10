package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.dataprovider.XmlDataProvider;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class XmlDataProviderTest extends TestBase {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    private XmlDataProvider<Block> provider;
    private Path file;

    @Before
    public void setUp() throws IOException {
        file = temporaryFolder.newFolder("data").toPath().resolve("block.xml");
        provider = new XmlDataProvider<>(Block.class, file);
        provider.initDataSource();
    }

    @After
    public void tearDown() {
        provider.close();
    }

    @Test
    public void testInitCreatesFile() throws IOException {
        assertTrue(Files.exists(file));
        assertTrue(Files.size(file) > 0);
        System.out.println("XML content: " + Files.readString(file));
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
    public void testSaveAndFindById() {
        Block saved = provider.saveRecord(createBlock());

        Optional<Block> found = provider.getRecordById(saved.getId());

        assertTrue(found.isPresent());
        assertEquals("0xhash1", found.get().getBlockHash());
        assertEquals("0xparent1", found.get().getParentHash());
        assertEquals(Integer.valueOf(2), found.get().getTxCount());
        assertEquals(saved.getTimestamp(), found.get().getTimestamp());
        System.out.println("Найден из XML: " + found.get());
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
    public void testInitCreatesDirectories() throws IOException {
        Path nested = temporaryFolder.getRoot().toPath().resolve("nested/dir/block.xml");
        XmlDataProvider<Block> nestedProvider = new XmlDataProvider<>(Block.class, nested);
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
        new XmlDataProvider<>(null, file);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullFile() {
        new XmlDataProvider<>(Block.class, null);
    }
}
