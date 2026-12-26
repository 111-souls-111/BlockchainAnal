package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.blockchain.anomaly.AnomalyDetector;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DatabaseProviderFactory;
import ru.sfedu.blockchain.db.DbPlatform;
import ru.sfedu.blockchain.db.IQueryProvider;
import ru.sfedu.blockchain.eth.EthereumConfig;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class AnomalyDetectorTest extends TestBase {

    private static final String ADDR_A = "0x" + "a".repeat(40);
    private static final String ADDR_B = "0x" + "b".repeat(40);
    private static final String ADDR_C = "0x" + "c".repeat(40);
    private static final String ADDR_D = "0x" + "d".repeat(40);
    private static final String ADDR_E = "0x" + "e".repeat(40);
    private static final String ADDR_F = "0x" + "1".repeat(40);
    private static final String ADDR_G = "0x" + "2".repeat(40);
    private static final String MIXER = "0x" + "f".repeat(40);
    private static final String MIXER_UPPER = "0x" + "F".repeat(40);

    private DatabaseConfig dbConfig;
    private IQueryProvider<Transaction> transactionProvider;
    private IQueryProvider<Anomaly> anomalyProvider;
    private EthereumConfig config;
    private AnomalyDetector detector;

    @Before
    public void setUp() {
        String url = "jdbc:h2:mem:anomaly_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        dbConfig = new DatabaseConfig(DbPlatform.H2, url, "blockchain", "blockchain");
        transactionProvider = DatabaseProviderFactory.createQuery(dbConfig, Transaction.class);
        anomalyProvider = DatabaseProviderFactory.createQuery(dbConfig, Anomaly.class);
        transactionProvider.initDataSource();
        anomalyProvider.initDataSource();
        config = new EthereumConfig("http://localhost:8545", 1L, 1L, 10, 5,
                true, 1, 0L, 25L);
        config.setAnomalySuspiciousVolumeThreshold(new BigDecimal("100"));
        config.setAnomalyHighFrequencyThreshold(2);
        config.setAnomalyHighFrequencyWindowSeconds(120L);
        config.setAnomalyMixerAddresses(Collections.singletonList(MIXER_UPPER));
        detector = new AnomalyDetector(transactionProvider, anomalyProvider, config);
    }

    @After
    public void tearDown() {
        detector.close();
    }

    @Test
    public void testDetectSuspiciousVolumePositive() {
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        saveTransaction(1, ADDR_A, ADDR_B, "150", time);
        saveTransaction(2, ADDR_A, ADDR_C, "50", time);
        saveTransaction(3, ADDR_A, ADDR_D, "100", time);
        saveTransaction(4, ADDR_A, ADDR_E, null, time);

        OperationResult<List<Anomaly>> result = detector.detectSuspiciousVolume();

        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().get().size());
        Anomaly anomaly = result.getData().get().get(0);
        assertEquals(EntityType.TRANSACTION, anomaly.getEntityType());
        assertEquals(txHash(1), anomaly.getEntityId());
        assertEquals(txHash(1), anomaly.getTransactionTxHash());
        assertEquals(AnomalyType.SUSPICIOUS_VOLUME, anomaly.getAnomalyType());
        assertTrue(anomaly.getDescription().contains("150"));
        assertTrue(anomaly.getDescription().contains("100"));
        assertEquals(0L, anomalyProvider.count());
    }

    @Test
    public void testDetectSuspiciousVolumeNegative() {
        transactionProvider.close();

        OperationResult<List<Anomaly>> result = detector.detectSuspiciousVolume();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertTrue(result.getMessage().contains("suspicious volume"));
    }

    @Test
    public void testDetectHighFrequencyPositive() {
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        saveTransaction(1, ADDR_A, ADDR_B, "1", time);
        saveTransaction(2, ADDR_A, ADDR_C, "1", time.plusSeconds(60));
        saveTransaction(3, ADDR_A, ADDR_D, "1", time.plusSeconds(90));
        saveTransaction(4, ADDR_E, ADDR_F, "1", time.minusHours(2));
        saveTransaction(5, ADDR_E, ADDR_G, "1", time.minusHours(2).plusSeconds(180));

        OperationResult<List<Anomaly>> result = detector.detectHighFrequency();

        assertTrue(result.isSuccess());
        assertEquals(1, result.getData().get().size());
        Anomaly anomaly = result.getData().get().get(0);
        assertEquals(EntityType.ADDRESS, anomaly.getEntityType());
        assertEquals(ADDR_A, anomaly.getEntityId());
        assertEquals(null, anomaly.getTransactionTxHash());
        assertEquals(AnomalyType.HIGH_FREQUENCY, anomaly.getAnomalyType());
        assertTrue(anomaly.getDescription().contains("Address made 3 transactions"));
        assertTrue(anomaly.getDescription().contains("threshold 2"));
    }

    @Test
    public void testDetectHighFrequencySlidingWindowBoundary() {
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        saveTransaction(1, ADDR_B, ADDR_C, "1", time);
        saveTransaction(2, ADDR_B, ADDR_D, "1", time.plusSeconds(120));
        saveTransaction(3, ADDR_B, ADDR_E, "1", time.plusSeconds(121));

        OperationResult<List<Anomaly>> result = detector.detectHighFrequency();

        assertTrue(result.isSuccess());
        assertTrue(result.getData().get().isEmpty());
    }

    @Test
    public void testDetectHighFrequencyNegative() {
        transactionProvider.close();

        OperationResult<List<Anomaly>> result = detector.detectHighFrequency();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
    }

    @Test
    public void testDetectMixerInteractionsPositive() {
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        saveTransaction(1, ADDR_A, MIXER, "1", time);
        saveTransaction(2, MIXER, ADDR_B, "1", time);
        saveTransaction(3, ADDR_A, ADDR_B, "1", time);

        OperationResult<List<Anomaly>> result = detector.detectMixerInteractions();

        assertTrue(result.isSuccess());
        assertEquals(2, result.getData().get().size());
        Set<String> ids = new HashSet<>();
        for (Anomaly anomaly : result.getData().get()) {
            assertEquals(EntityType.TRANSACTION, anomaly.getEntityType());
            assertEquals(anomaly.getEntityId(), anomaly.getTransactionTxHash());
            assertEquals(AnomalyType.MIXER_INTERACTION, anomaly.getAnomalyType());
            assertTrue(anomaly.getDescription().contains("mixer address"));
            ids.add(anomaly.getEntityId());
        }
        assertTrue(ids.contains(txHash(1)));
        assertTrue(ids.contains(txHash(2)));
    }

    @Test
    public void testDetectMixerInteractionsEmptyConfiguration() {
        config.setAnomalyMixerAddresses(null);
        saveTransaction(1, ADDR_A, MIXER, "1", LocalDateTime.of(2026, 1, 1, 10, 0));

        OperationResult<List<Anomaly>> result = detector.detectMixerInteractions();

        assertTrue(result.isSuccess());
        assertTrue(result.getData().get().isEmpty());
        assertTrue(config.getAnomalyMixerAddresses().isEmpty());
    }

    @Test
    public void testDetectMixerInteractionsNegative() {
        transactionProvider.close();

        OperationResult<List<Anomaly>> result = detector.detectMixerInteractions();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
    }

    @Test
    public void testDetectCombinesAllRulesPositive() {
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        saveTransaction(1, ADDR_A, MIXER, "500", time);
        saveTransaction(2, ADDR_A, ADDR_B, "1", time.plusSeconds(60));
        saveTransaction(3, ADDR_A, ADDR_C, "1", time.plusSeconds(90));

        OperationResult<List<Anomaly>> result = detector.detect();

        assertTrue(result.isSuccess());
        assertEquals(3, result.getData().get().size());
        Set<AnomalyType> types = new HashSet<>();
        for (Anomaly anomaly : result.getData().get()) {
            types.add(anomaly.getAnomalyType());
        }
        assertEquals(3, types.size());
        assertTrue(types.contains(AnomalyType.SUSPICIOUS_VOLUME));
        assertTrue(types.contains(AnomalyType.HIGH_FREQUENCY));
        assertTrue(types.contains(AnomalyType.MIXER_INTERACTION));
    }

    @Test
    public void testDetectNegative() {
        transactionProvider.close();

        OperationResult<List<Anomaly>> result = detector.detect();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertTrue(result.getMessage().contains("Cannot detect anomalies"));
    }

    @Test
    public void testDetectAndSavePositiveIsIdempotent() {
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        saveTransaction(1, ADDR_A, MIXER, "500", time);
        saveTransaction(2, ADDR_A, ADDR_B, "1", time.plusSeconds(60));
        saveTransaction(3, ADDR_A, ADDR_C, "1", time.plusSeconds(90));

        OperationResult<List<Anomaly>> first = detector.detectAndSave();
        OperationResult<List<Anomaly>> second = detector.detectAndSave();

        assertTrue(first.isSuccess());
        assertEquals(3, first.getData().get().size());
        assertEquals(3L, anomalyProvider.count());
        assertTrue(second.isSuccess());
        assertEquals(0, second.getData().get().size());
        assertEquals(3L, anomalyProvider.count());
        assertEquals(3, anomalyProvider.findAll().size());
    }

    @Test
    public void testDetectAndSaveUpdatesDescriptionWhenThresholdChanges() {
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 10, 0);
        saveTransaction(1, ADDR_A, ADDR_B, "150", time);

        OperationResult<List<Anomaly>> first = detector.detectAndSave();
        assertTrue(first.isSuccess());
        assertEquals(1, first.getData().get().size());
        assertTrue(first.getData().get().get(0).getDescription().contains("threshold 100"));

        config.setAnomalySuspiciousVolumeThreshold(new BigDecimal("120"));
        OperationResult<List<Anomaly>> second = detector.detectAndSave();
        assertTrue(second.isSuccess());
        assertEquals(1, second.getData().get().size());
        assertEquals(1L, anomalyProvider.count());
        Anomaly stored = anomalyProvider.findAll().get(0);
        assertTrue(stored.getDescription().contains("150"));
        assertTrue(stored.getDescription().contains("threshold 120"));
        assertFalse(stored.getDescription().contains("threshold 100"));

        OperationResult<List<Anomaly>> third = detector.detectAndSave();
        assertTrue(third.isSuccess());
        assertTrue(third.getData().get().isEmpty());
        assertEquals(1L, anomalyProvider.count());
    }

    @Test
    public void testDetectAndSaveNegative() {
        saveTransaction(1, ADDR_A, MIXER, "500", LocalDateTime.of(2026, 1, 1, 10, 0));
        anomalyProvider.close();

        OperationResult<List<Anomaly>> result = detector.detectAndSave();

        assertFalse(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertTrue(result.getMessage().contains("Cannot save anomalies"));
    }

    @Test
    public void testFactoryCreateAndClose() {
        String url = "jdbc:h2:mem:factory_anomaly_" + UUID.randomUUID()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        DatabaseConfig factoryConfig = new DatabaseConfig(DbPlatform.H2, url,
                "blockchain", "blockchain");
        AnomalyDetector created = AnomalyDetector.create(config, factoryConfig);

        assertNotNull(created);
        OperationResult<List<Anomaly>> result = created.detect();
        assertTrue(result.isSuccess());
        assertTrue(result.getData().get().isEmpty());
        created.close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFactoryRejectsNullEthereumConfig() {
        AnomalyDetector.create(null, dbConfig);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFactoryRejectsNullDatabaseConfig() {
        AnomalyDetector.create(config, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorRejectsNullTransactionProvider() {
        new AnomalyDetector(null, anomalyProvider, config);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorRejectsNullAnomalyProvider() {
        new AnomalyDetector(transactionProvider, null, config);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorRejectsNullConfig() {
        new AnomalyDetector(transactionProvider, anomalyProvider, null);
    }

    private Transaction saveTransaction(int number, String from, String to,
                                        String value, LocalDateTime timestamp) {
        Transaction transaction = new Transaction(txHash(number), 1L, from, to,
                value == null ? null : new BigDecimal(value), timestamp, Boolean.TRUE);
        transactionProvider.saveRecord(transaction);
        return transaction;
    }

    private String txHash(int number) {
        return "0x" + String.format("%064x", number);
    }
}
