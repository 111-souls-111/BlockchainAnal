package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;
import ru.sfedu.blockchain.dataprovider.DataProviderException;
import ru.sfedu.blockchain.dataprovider.XmlDataProvider;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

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

    @Test
    public void testEnumFieldsRoundtrip() throws IOException {
        Path anomalyFile = temporaryFolder.newFolder("anomaly").toPath().resolve("anomaly.xml");
        XmlDataProvider<Anomaly> anomalyProvider = new XmlDataProvider<>(Anomaly.class, anomalyFile);
        anomalyProvider.initDataSource();
        try {
            Anomaly saved = anomalyProvider.saveRecord(new Anomaly(EntityType.TRANSACTION, "0xtx",
                    AnomalyType.SUSPICIOUS_VOLUME, "large value"));

            Anomaly found = anomalyProvider.getRecordById(saved.getId()).get();

            assertEquals(EntityType.TRANSACTION, found.getEntityType());
            assertEquals(AnomalyType.SUSPICIOUS_VOLUME, found.getAnomalyType());
            assertEquals("0xtx", found.getEntityId());
            assertEquals("0xtx", found.getTransactionTxHash());
        } finally {
            anomalyProvider.close();
        }
    }

    @Test
    public void testLongLogEventDataRoundtrip() throws IOException {
        Path logFile = temporaryFolder.newFolder("logs").toPath().resolve("logevent.xml");
        XmlDataProvider<LogEvent> logProvider = new XmlDataProvider<>(LogEvent.class, logFile);
        logProvider.initDataSource();
        try {
            String longData = "cd".repeat(4096);
            LogEvent saved = logProvider.saveRecord(
                    new LogEvent("0xtx", "0xcontract", "0xevent", longData));

            LogEvent found = logProvider.getRecordById(saved.getId()).get();

            assertEquals(longData, found.getData());
        } finally {
            logProvider.close();
        }
    }

    @Test
    public void testNullFieldsRoundtrip() {
        Block block = new Block();
        block.setBlockNumber(9L);

        Block saved = provider.saveRecord(block);
        Block found = provider.getRecordById(saved.getId()).get();

        assertNull(found.getBlockHash());
        assertNull(found.getParentHash());
        assertNull(found.getTimestamp());
        assertEquals(Long.valueOf(9L), found.getBlockNumber());
    }

    @Test
    public void testInitDoesNotOverwriteExistingData() {
        provider.saveRecord(createBlock());

        provider.initDataSource();

        assertEquals(1, provider.findAll().size());
    }

    @Test
    public void testWriteFailurePreservesExistingFileAndRestoresId() throws IOException {
        Path failingFile = temporaryFolder.newFolder().toPath().resolve("failing.xml");
        XmlDataProvider<FailingEntity> failingProvider =
                new XmlDataProvider<>(FailingEntity.class, failingFile);
        failingProvider.initDataSource();
        try {
            FailingEntity first = new FailingEntity();
            first.setValue("ok");
            failingProvider.saveRecord(first);
            String before = Files.readString(failingFile);

            FailingEntity second = new FailingEntity();
            second.setValue("boom");
            second.setFailOnRead(true);
            try {
                failingProvider.saveRecord(second);
                fail("Save must fail when getter throws");
            } catch (DataProviderException expected) {
                assertNotNull(expected.getCause());
            }

            assertNull(second.getId());
            assertEquals(before, Files.readString(failingFile));
            List<FailingEntity> remaining = failingProvider.findAll();
            assertEquals(1, remaining.size());
            assertEquals("ok", remaining.get(0).getValue());
            try (Stream<Path> files = Files.list(failingFile.getParent())) {
                assertFalse(files.anyMatch(path -> path.getFileName().toString().endsWith(".tmp")));
            }
        } finally {
            failingProvider.close();
        }
    }

    @Test(expected = DataProviderException.class)
    public void testMalformedXmlNegative() throws IOException {
        Files.writeString(file, "<ArrayList><item>");
        provider.initDataSource();

        provider.findAll();
    }

    @Test
    public void testMissingFileReturnsEmptyList() throws IOException {
        Files.delete(file);

        assertTrue(provider.findAll().isEmpty());
    }

    public static class FailingEntity extends BaseEntity {

        private String value;
        private boolean failOnRead;

        public String getValue() {
            if (failOnRead) {
                throw new IllegalStateException("Cannot read value");
            }
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public void setFailOnRead(boolean failOnRead) {
            this.failOnRead = failOnRead;
        }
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
