package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;
import ru.sfedu.blockchain.beans.enums.IndexerState;
import ru.sfedu.blockchain.dataprovider.CsvDataProvider;
import ru.sfedu.blockchain.dataprovider.DataProviderException;

import java.io.IOException;
import java.math.BigDecimal;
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

    @Test
    public void testEnumFieldsRoundtrip() throws IOException {
        Path anomalyFile = temporaryFolder.newFolder("anomaly").toPath().resolve("anomaly.csv");
        CsvDataProvider<Anomaly> anomalyProvider = new CsvDataProvider<>(Anomaly.class, anomalyFile);
        anomalyProvider.initDataSource();
        try {
            Anomaly saved = anomalyProvider.saveRecord(new Anomaly(EntityType.ADDRESS, "0xaddr",
                    AnomalyType.HIGH_FREQUENCY, "too many transfers"));

            Anomaly found = anomalyProvider.getRecordById(saved.getId()).get();

            assertEquals(EntityType.ADDRESS, found.getEntityType());
            assertEquals(AnomalyType.HIGH_FREQUENCY, found.getAnomalyType());
            assertEquals("0xaddr", found.getEntityId());
            assertNull(found.getTransactionTxHash());
            assertEquals("too many transfers", found.getDescription());
        } finally {
            anomalyProvider.close();
        }
    }

    @Test
    public void testTransactionAnomalyReferenceRoundtrip() throws IOException {
        Path anomalyFile = temporaryFolder.newFolder("anomaly-tx").toPath().resolve("anomaly.csv");
        CsvDataProvider<Anomaly> anomalyProvider = new CsvDataProvider<>(Anomaly.class, anomalyFile);
        anomalyProvider.initDataSource();
        try {
            Anomaly saved = anomalyProvider.saveRecord(new Anomaly(EntityType.TRANSACTION, "0xtx",
                    AnomalyType.SUSPICIOUS_VOLUME, "large value"));

            Anomaly found = anomalyProvider.getRecordById(saved.getId()).get();

            assertEquals("0xtx", found.getEntityId());
            assertEquals("0xtx", found.getTransactionTxHash());
        } finally {
            anomalyProvider.close();
        }
    }

    @Test
    public void testIndexerStatusRoundtrip() throws IOException {
        Path statusFile = temporaryFolder.newFolder("status").toPath().resolve("indexerstatus.csv");
        CsvDataProvider<IndexerStatus> statusProvider =
                new CsvDataProvider<>(IndexerStatus.class, statusFile);
        statusProvider.initDataSource();
        try {
            IndexerStatus saved = statusProvider.saveRecord(
                    new IndexerStatus(42L, IndexerState.SYNCING));

            IndexerStatus found = statusProvider.getRecordById(saved.getId()).get();

            assertEquals(Long.valueOf(42L), found.getLastProcessedBlock());
            assertEquals(IndexerState.SYNCING, found.getStatus());
        } finally {
            statusProvider.close();
        }
    }

    @Test
    public void testLongLogEventDataRoundtrip() throws IOException {
        Path logFile = temporaryFolder.newFolder("logs").toPath().resolve("logevent.csv");
        CsvDataProvider<LogEvent> logProvider = new CsvDataProvider<>(LogEvent.class, logFile);
        logProvider.initDataSource();
        try {
            String longData = "ab".repeat(4096);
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
        block.setBlockNumber(7L);

        Block saved = provider.saveRecord(block);
        Block found = provider.getRecordById(saved.getId()).get();

        assertNull(found.getBlockHash());
        assertNull(found.getParentHash());
        assertNull(found.getTimestamp());
        assertEquals(Long.valueOf(7L), found.getBlockNumber());
    }

    @Test
    public void testInitDoesNotOverwriteExistingData() {
        provider.saveRecord(createBlock());

        provider.initDataSource();

        assertEquals(1, provider.findAll().size());
    }

    @Test(expected = DataProviderException.class)
    public void testInvalidEnumValueNegative() throws IOException {
        Path anomalyFile = temporaryFolder.newFolder("bad-enum").toPath().resolve("anomaly.csv");
        Files.write(anomalyFile, List.of(
                "anomalyType,createdDate,description,entityId,entityType,id",
                "NOT_A_TYPE,,,,,1"));
        CsvDataProvider<Anomaly> anomalyProvider = new CsvDataProvider<>(Anomaly.class, anomalyFile);

        anomalyProvider.findAll();
    }

    @Test(expected = DataProviderException.class)
    public void testInvalidNumericValueNegative() throws IOException {
        Path txFile = temporaryFolder.newFolder("bad-number").toPath().resolve("transaction.csv");
        Files.write(txFile, List.of(
                "blockNumber,createdDate,fromAddress,id,status,timestamp,toAddress,txHash,value",
                ",,,,,,,,not-a-number"));
        CsvDataProvider<Transaction> transactionProvider =
                new CsvDataProvider<>(Transaction.class, txFile);

        transactionProvider.findAll();
    }

    @Test
    public void testBooleanFalseRoundtrip() throws IOException {
        Path transactionFile = temporaryFolder.newFolder().toPath().resolve("transaction.csv");
        CsvDataProvider<Transaction> transactionProvider =
                new CsvDataProvider<>(Transaction.class, transactionFile);
        transactionProvider.initDataSource();
        try {
            Transaction transaction = createTransaction();
            transaction.setStatus(Boolean.FALSE);

            Transaction saved = transactionProvider.saveRecord(transaction);
            Transaction found = transactionProvider.getRecordById(saved.getId()).get();

            assertEquals(Boolean.FALSE, found.getStatus());
        } finally {
            transactionProvider.close();
        }
    }

    @Test
    public void testInvalidBooleanValuesNegative() throws IOException {
        for (String invalidValue : List.of("1", "not-a-boolean")) {
            Path transactionFile = temporaryFolder.newFolder().toPath().resolve("transaction.csv");
            Files.write(transactionFile, List.of(
                    "blockNumber,createdDate,fromAddress,id,status,timestamp,toAddress,txHash,value",
                    ",,,," + invalidValue + ",,,,"));
            CsvDataProvider<Transaction> transactionProvider =
                    new CsvDataProvider<>(Transaction.class, transactionFile);
            try {
                transactionProvider.findAll();
                fail("Boolean value must be validated: " + invalidValue);
            } catch (DataProviderException expected) {
                assertTrue(expected.getMessage().contains("Boolean"));
                assertTrue(expected.getCause() instanceof IllegalArgumentException);
            }
        }
    }

    @Test
    public void testWriteFailurePreservesExistingFileAndRestoresId() throws IOException {
        Path failingFile = temporaryFolder.newFolder().toPath().resolve("failing.csv");
        CsvDataProvider<FailingEntity> failingProvider =
                new CsvDataProvider<>(FailingEntity.class, failingFile);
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
        new CsvDataProvider<>(null, file);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullFile() {
        new CsvDataProvider<>(Block.class, null);
    }
}
