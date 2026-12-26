package ru.sfedu.blockchain.anomaly;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.OperationResult;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;
import ru.sfedu.blockchain.db.DatabaseConfig;
import ru.sfedu.blockchain.db.DatabaseProviderFactory;
import ru.sfedu.blockchain.db.IQueryProvider;
import ru.sfedu.blockchain.eth.EthereumConfig;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Детектор аномалий Ethereum-транзакций: подозрительный объём, высокая частота и взаимодействие с миксером.
 */
public class AnomalyDetector implements AutoCloseable {

    private static final Logger log = Logger.getLogger(AnomalyDetector.class);

    private final IQueryProvider<Transaction> transactionProvider;
    private final IQueryProvider<Anomaly> anomalyProvider;
    private final EthereumConfig config;

    /**
     * Создаёт экземпляр класса AnomalyDetector с заданными значениями полей.
     *
     * @param transactionProvider провайдер транзакций
     * @param anomalyProvider провайдер аномалий
     * @param config конфигурация
     */
    public AnomalyDetector(IQueryProvider<Transaction> transactionProvider,
                           IQueryProvider<Anomaly> anomalyProvider,
                           EthereumConfig config) {
        this.transactionProvider = require("Transaction provider", transactionProvider);
        this.anomalyProvider = require("Anomaly provider", anomalyProvider);
        this.config = require("Ethereum config", config);
        log.debug("AnomalyDetector[1]: created.");
    }

    /**
     * Создаёт детектор аномалий с подключением к БД по настройкам по умолчанию.
     *
     * @param ethConfig конфигурация Ethereum и параметров анализа аномалий
     * @return созданный детектор аномалий.
     */
    public static AnomalyDetector create(EthereumConfig ethConfig) {
        return create(ethConfig, DatabaseConfig.load());
    }

    /**
     * Создаёт детектор аномалий с подключением к указанной реляционной БД.
     *
     * @param ethConfig конфигурация Ethereum и параметров анализа аномалий
     * @param dbConfig конфигурация подключения к реляционной БД
     * @return созданный детектор аномалий.
     */
    public static AnomalyDetector create(EthereumConfig ethConfig, DatabaseConfig dbConfig) {
        if (ethConfig == null) {
            log.error("create[1]: error - ethereum config cannot be null.");
            throw new IllegalArgumentException("Ethereum config cannot be null");
        }
        if (dbConfig == null) {
            log.error("create[2]: error - database config cannot be null.");
            throw new IllegalArgumentException("Database config cannot be null");
        }
        IQueryProvider<Transaction> transactionProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Transaction.class);
        IQueryProvider<Anomaly> anomalyProvider =
                DatabaseProviderFactory.createQuery(dbConfig, Anomaly.class);
        transactionProvider.initDataSource();
        anomalyProvider.initDataSource();
        log.debug("create[3]: anomaly detector created for platform=" + dbConfig.getPlatform());
        return new AnomalyDetector(transactionProvider, anomalyProvider, ethConfig);
    }

    /**
     * Запускает все виды анализа аномалий по сохранённым транзакциям.
     *
     * @return результат операции со списком обнаруженных аномалий.
     */
    public OperationResult<List<Anomaly>> detect() {
        log.info("detect[1]: started.");
        try {
            List<Transaction> transactions = transactionProvider.findAll();
            List<Anomaly> anomalies = new ArrayList<>();
            anomalies.addAll(findSuspiciousVolume(transactions));
            anomalies.addAll(findHighFrequency(transactions));
            anomalies.addAll(findMixerInteractions(transactions));
            log.info("detect[2]: detected anomalies=" + anomalies.size());
            return OperationResult.success(anomalies, "Anomalies detected: " + anomalies.size());
        } catch (RuntimeException ex) {
            log.error("detect[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot detect anomalies: " + ex.getMessage());
        }
    }

    /**
     * Выявляет транзакции с объёмом перевода выше заданного порога.
     *
     * @return результат операции со списком аномалий подозрительного объёма.
     */
    public OperationResult<List<Anomaly>> detectSuspiciousVolume() {
        log.info("detectSuspiciousVolume[1]: started.");
        try {
            List<Anomaly> anomalies = findSuspiciousVolume(transactionProvider.findAll());
            log.info("detectSuspiciousVolume[2]: detected=" + anomalies.size());
            return OperationResult.success(anomalies,
                    "Suspicious volume anomalies detected: " + anomalies.size());
        } catch (RuntimeException ex) {
            log.error("detectSuspiciousVolume[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot detect suspicious volume: " + ex.getMessage());
        }
    }

    /**
     * Выявляет адреса с частотой транзакций выше порога за заданное временное окно.
     *
     * @return результат операции со списком аномалий высокой частоты.
     */
    public OperationResult<List<Anomaly>> detectHighFrequency() {
        log.info("detectHighFrequency[1]: started.");
        try {
            List<Anomaly> anomalies = findHighFrequency(transactionProvider.findAll());
            log.info("detectHighFrequency[2]: detected=" + anomalies.size());
            return OperationResult.success(anomalies,
                    "High frequency anomalies detected: " + anomalies.size());
        } catch (RuntimeException ex) {
            log.error("detectHighFrequency[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot detect high frequency: " + ex.getMessage());
        }
    }

    /**
     * Выявляет транзакции, взаимодействующие с адресами-миксерами.
     *
     * @return результат операции со списком аномалий взаимодействия с миксером.
     */
    public OperationResult<List<Anomaly>> detectMixerInteractions() {
        log.info("detectMixerInteractions[1]: started.");
        try {
            List<Anomaly> anomalies = findMixerInteractions(transactionProvider.findAll());
            log.info("detectMixerInteractions[2]: detected=" + anomalies.size());
            return OperationResult.success(anomalies,
                    "Mixer interaction anomalies detected: " + anomalies.size());
        } catch (RuntimeException ex) {
            log.error("detectMixerInteractions[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot detect mixer interactions: " + ex.getMessage());
        }
    }

    /**
     * Выполняет все проверки аномалий, сохраняет новые аномалии и обновляет описания существующих.
     *
     * @return результат операции со списком новых и обновлённых аномалий.
     */
    public OperationResult<List<Anomaly>> detectAndSave() {
        log.info("detectAndSave[1]: started.");
        OperationResult<List<Anomaly>> detection = detect();
        if (!detection.isSuccess()) {
            return OperationResult.error(detection.getMessage());
        }
        try {
            List<Anomaly> detected = detection.getData().orElse(Collections.emptyList());
            Map<String, Anomaly> existing = new LinkedHashMap<>();
            for (Anomaly anomaly : anomalyProvider.findAll()) {
                existing.putIfAbsent(anomalyKey(anomaly), anomaly);
            }
            List<Anomaly> result = new ArrayList<>();
            int created = 0;
            int updated = 0;
            for (Anomaly anomaly : detected) {
                String key = anomalyKey(anomaly);
                Anomaly stored = existing.get(key);
                if (stored == null) {
                    anomalyProvider.saveRecord(anomaly);
                    existing.put(key, anomaly);
                    result.add(anomaly);
                    created++;
                } else if (!Objects.equals(stored.getDescription(), anomaly.getDescription())
                        || !Objects.equals(stored.getTransactionTxHash(),
                        anomaly.getTransactionTxHash())) {
                    stored.setDescription(anomaly.getDescription());
                    stored.setTransactionTxHash(anomaly.getTransactionTxHash());
                    Anomaly saved = anomalyProvider.saveRecord(stored);
                    existing.put(key, saved);
                    result.add(saved);
                    updated++;
                }
            }
            log.info("detectAndSave[2]: created anomalies=" + created + ", updated=" + updated);
            return OperationResult.success(result,
                    "Anomalies saved: " + created + ", updated: " + updated);
        } catch (RuntimeException ex) {
            log.error("detectAndSave[3]: error - " + ex.getMessage(), ex);
            return OperationResult.error("Cannot save anomalies: " + ex.getMessage());
        }
    }

    /**
     * Закрывает провайдеры данных детектора аномалий.
     */
    @Override
    public void close() {
        closeQuietly(transactionProvider);
        closeQuietly(anomalyProvider);
    }

    private List<Anomaly> findSuspiciousVolume(List<Transaction> transactions) {
        BigDecimal threshold = config.getAnomalySuspiciousVolumeThreshold();
        List<Anomaly> anomalies = new ArrayList<>();
        for (Transaction transaction : transactions) {
            if (transaction.getTxHash() == null || transaction.getTxHash().isBlank()
                    || transaction.getValue() == null) {
                continue;
            }
            if (transaction.getValue().compareTo(threshold) > 0) {
                anomalies.add(transactionAnomaly(transaction, AnomalyType.SUSPICIOUS_VOLUME,
                        "Transaction value " + transaction.getValue().toPlainString()
                                + " exceeds threshold " + threshold.toPlainString()));
            }
        }
        return anomalies;
    }

    private List<Anomaly> findHighFrequency(List<Transaction> transactions) {
        Map<String, List<LocalDateTime>> timesByAddress =
                new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Transaction transaction : transactions) {
            LocalDateTime timestamp = transaction.getTimestamp();
            if (timestamp == null) {
                continue;
            }
            String from = transaction.getFromAddress();
            String to = transaction.getToAddress();
            if (from != null && !from.isBlank()) {
                timesByAddress.computeIfAbsent(from, key -> new ArrayList<>()).add(timestamp);
            }
            if (to != null && !to.isBlank() && (from == null || !to.equalsIgnoreCase(from))) {
                timesByAddress.computeIfAbsent(to, key -> new ArrayList<>()).add(timestamp);
            }
        }

        int threshold = config.getAnomalyHighFrequencyThreshold();
        long windowSeconds = config.getAnomalyHighFrequencyWindowSeconds();
        List<Anomaly> anomalies = new ArrayList<>();
        for (Map.Entry<String, List<LocalDateTime>> entry : timesByAddress.entrySet()) {
            List<LocalDateTime> times = entry.getValue();
            Collections.sort(times);
            int left = 0;
            int maxCount = 0;
            for (int right = 0; right < times.size(); right++) {
                LocalDateTime limit = times.get(right).minusSeconds(windowSeconds);
                while (left <= right && times.get(left).isBefore(limit)) {
                    left++;
                }
                int count = right - left + 1;
                if (count > maxCount) {
                    maxCount = count;
                }
            }
            if (maxCount > threshold) {
                anomalies.add(new Anomaly(EntityType.ADDRESS, entry.getKey(),
                        AnomalyType.HIGH_FREQUENCY,
                        "Address made " + maxCount + " transactions within "
                                + windowSeconds + " seconds, threshold " + threshold));
            }
        }
        return anomalies;
    }

    private List<Anomaly> findMixerInteractions(List<Transaction> transactions) {
        List<String> configuredMixers = config.getAnomalyMixerAddresses();
        if (configuredMixers.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> mixers = new HashSet<>();
        for (String mixer : configuredMixers) {
            if (mixer != null && !mixer.isBlank()) {
                mixers.add(mixer.trim().toLowerCase(Locale.ROOT));
            }
        }
        if (mixers.isEmpty()) {
            return Collections.emptyList();
        }
        List<Anomaly> anomalies = new ArrayList<>();
        for (Transaction transaction : transactions) {
            if (transaction.getTxHash() == null || transaction.getTxHash().isBlank()) {
                continue;
            }
            String matched = null;
            if (transaction.getFromAddress() != null
                    && mixers.contains(transaction.getFromAddress().toLowerCase(Locale.ROOT))) {
                matched = transaction.getFromAddress();
            } else if (transaction.getToAddress() != null
                    && mixers.contains(transaction.getToAddress().toLowerCase(Locale.ROOT))) {
                matched = transaction.getToAddress();
            }
            if (matched != null) {
                anomalies.add(transactionAnomaly(transaction, AnomalyType.MIXER_INTERACTION,
                        "Transaction interacts with mixer address " + matched));
            }
        }
        return anomalies;
    }

    private Anomaly transactionAnomaly(Transaction transaction, AnomalyType anomalyType,
                                       String description) {
        return new Anomaly(EntityType.TRANSACTION, transaction.getTxHash(),
                anomalyType, description);
    }

    private String anomalyKey(Anomaly anomaly) {
        String entityId = anomaly.getEntityId() == null
                ? "" : anomaly.getEntityId().toLowerCase(Locale.ROOT);
        String entityType = anomaly.getEntityType() == null
                ? "" : anomaly.getEntityType().name();
        String anomalyType = anomaly.getAnomalyType() == null
                ? "" : anomaly.getAnomalyType().name();
        return entityType + "|" + entityId + "|" + anomalyType;
    }

    private void closeQuietly(AutoCloseable closeable) {
        try {
            closeable.close();
        } catch (Exception ex) {
            log.error("closeQuietly[1]: error - " + ex.getMessage(), ex);
        }
    }

    private static <V> V require(String name, V value) {
        if (value == null) {
            log.error("require[1]: error - " + name + " cannot be null.");
            throw new IllegalArgumentException(name + " cannot be null");
        }
        return value;
    }
}
