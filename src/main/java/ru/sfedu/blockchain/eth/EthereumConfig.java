package ru.sfedu.blockchain.eth;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.Constants;
import ru.sfedu.blockchain.config.ConfigReaderFactory;
import ru.sfedu.blockchain.config.EnvironmentConfig;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

public class EthereumConfig {

    private static final Logger log = Logger.getLogger(EthereumConfig.class);

    private static final Pattern MIXER_ADDRESS_PATTERN = Pattern.compile("^0x[0-9a-fA-F]{40}$");

    private String rpcUrl;
    private long chainId;
    private long startBlock;
    private int batchSize;
    private int timeoutSeconds;
    private boolean receiptsEnabled;
    private int retryMaxAttempts;
    private long retryDelayMillis;
    private long pollIntervalMillis;
    private BigDecimal anomalySuspiciousVolumeThreshold;
    private int anomalyHighFrequencyThreshold;
    private long anomalyHighFrequencyWindowSeconds;
    private List<String> anomalyMixerAddresses;

    public EthereumConfig() {
        this.receiptsEnabled = Constants.DEFAULT_ETH_RECEIPTS_ENABLED;
        this.retryMaxAttempts = Constants.DEFAULT_ETH_RETRY_MAX_ATTEMPTS;
        this.retryDelayMillis = Constants.DEFAULT_ETH_RETRY_DELAY_MILLIS;
        this.pollIntervalMillis = Constants.DEFAULT_ETH_POLL_INTERVAL_MILLIS;
        this.anomalySuspiciousVolumeThreshold = new BigDecimal(
                Constants.DEFAULT_ETH_ANOMALY_SUSPICIOUS_VOLUME_THRESHOLD);
        this.anomalyHighFrequencyThreshold = Constants.DEFAULT_ETH_ANOMALY_HIGH_FREQUENCY_THRESHOLD;
        this.anomalyHighFrequencyWindowSeconds =
                Constants.DEFAULT_ETH_ANOMALY_HIGH_FREQUENCY_WINDOW_SECONDS;
        this.anomalyMixerAddresses = new ArrayList<>();
    }

    public EthereumConfig(String rpcUrl, long chainId, long startBlock,
                          int batchSize, int timeoutSeconds) {
        this(rpcUrl, chainId, startBlock, batchSize, timeoutSeconds,
                Constants.DEFAULT_ETH_RECEIPTS_ENABLED,
                Constants.DEFAULT_ETH_RETRY_MAX_ATTEMPTS,
                Constants.DEFAULT_ETH_RETRY_DELAY_MILLIS,
                Constants.DEFAULT_ETH_POLL_INTERVAL_MILLIS);
    }

    public EthereumConfig(String rpcUrl, long chainId, long startBlock,
                          int batchSize, int timeoutSeconds, boolean receiptsEnabled,
                          int retryMaxAttempts, long retryDelayMillis, long pollIntervalMillis) {
        this(rpcUrl, chainId, startBlock, batchSize, timeoutSeconds, receiptsEnabled,
                retryMaxAttempts, retryDelayMillis, pollIntervalMillis,
                new BigDecimal(Constants.DEFAULT_ETH_ANOMALY_SUSPICIOUS_VOLUME_THRESHOLD),
                Constants.DEFAULT_ETH_ANOMALY_HIGH_FREQUENCY_THRESHOLD,
                Constants.DEFAULT_ETH_ANOMALY_HIGH_FREQUENCY_WINDOW_SECONDS,
                Collections.emptyList());
    }

    public EthereumConfig(String rpcUrl, long chainId, long startBlock,
                          int batchSize, int timeoutSeconds, boolean receiptsEnabled,
                          int retryMaxAttempts, long retryDelayMillis, long pollIntervalMillis,
                          BigDecimal anomalySuspiciousVolumeThreshold,
                          int anomalyHighFrequencyThreshold,
                          long anomalyHighFrequencyWindowSeconds,
                          List<String> anomalyMixerAddresses) {
        if (anomalySuspiciousVolumeThreshold == null) {
            log.error("EthereumConfig[1]: error - suspicious volume threshold cannot be null.");
            throw new IllegalArgumentException("Suspicious volume threshold cannot be null");
        }
        this.rpcUrl = rpcUrl;
        this.chainId = chainId;
        this.startBlock = startBlock;
        this.batchSize = batchSize;
        this.timeoutSeconds = timeoutSeconds;
        this.receiptsEnabled = receiptsEnabled;
        this.retryMaxAttempts = retryMaxAttempts;
        this.retryDelayMillis = retryDelayMillis;
        this.pollIntervalMillis = pollIntervalMillis;
        this.anomalySuspiciousVolumeThreshold = anomalySuspiciousVolumeThreshold;
        this.anomalyHighFrequencyThreshold = anomalyHighFrequencyThreshold;
        this.anomalyHighFrequencyWindowSeconds = anomalyHighFrequencyWindowSeconds;
        setAnomalyMixerAddresses(anomalyMixerAddresses);
    }

    public static EthereumConfig load() {
        String path = System.getProperty(Constants.CONFIG_PATH_PROPERTY, Constants.DEFAULT_PROPERTIES_CONFIG);
        return load(path);
    }

    public static EthereumConfig load(String configPath) {
        log.debug("load[1]: loading ethereum config from " + configPath);
        if (configPath == null || configPath.isBlank()) {
            log.error("load[2]: error - config path cannot be null or empty.");
            throw new IllegalArgumentException("Config path cannot be null or empty");
        }

        EnvironmentConfig environment = ConfigReaderFactory.create(configPath).read(configPath);

        String url = text(Constants.ETH_RPC_URL_PROPERTY,
                environment.getSetting(Constants.ETH_RPC_URL), Constants.DEFAULT_ETH_RPC_URL);
        long chainId = number(Constants.ETH_CHAIN_ID_PROPERTY,
                environment.getSetting(Constants.ETH_CHAIN_ID), Constants.DEFAULT_ETH_CHAIN_ID);
        long startBlock = number(Constants.ETH_START_BLOCK_PROPERTY,
                environment.getSetting(Constants.ETH_START_BLOCK), Constants.DEFAULT_ETH_START_BLOCK);
        int batchSize = (int) number(Constants.ETH_BATCH_SIZE_PROPERTY,
                environment.getSetting(Constants.ETH_BATCH_SIZE), Constants.DEFAULT_ETH_BATCH_SIZE);
        int timeoutSeconds = (int) number(Constants.ETH_TIMEOUT_SECONDS_PROPERTY,
                environment.getSetting(Constants.ETH_TIMEOUT_SECONDS), Constants.DEFAULT_ETH_TIMEOUT_SECONDS);
        boolean receiptsEnabled = bool(Constants.ETH_RECEIPTS_ENABLED_PROPERTY,
                environment.getSetting(Constants.ETH_RECEIPTS_ENABLED),
                Constants.DEFAULT_ETH_RECEIPTS_ENABLED);
        int retryMaxAttempts = (int) number(Constants.ETH_RETRY_MAX_ATTEMPTS_PROPERTY,
                environment.getSetting(Constants.ETH_RETRY_MAX_ATTEMPTS),
                Constants.DEFAULT_ETH_RETRY_MAX_ATTEMPTS);
        long retryDelayMillis = number(Constants.ETH_RETRY_DELAY_MILLIS_PROPERTY,
                environment.getSetting(Constants.ETH_RETRY_DELAY_MILLIS),
                Constants.DEFAULT_ETH_RETRY_DELAY_MILLIS);
        long pollIntervalMillis = number(Constants.ETH_POLL_INTERVAL_MILLIS_PROPERTY,
                environment.getSetting(Constants.ETH_POLL_INTERVAL_MILLIS),
                Constants.DEFAULT_ETH_POLL_INTERVAL_MILLIS);
        BigDecimal anomalySuspiciousVolumeThreshold = decimal(
                Constants.ETH_ANOMALY_SUSPICIOUS_VOLUME_THRESHOLD_PROPERTY,
                environment.getSetting(Constants.ETH_ANOMALY_SUSPICIOUS_VOLUME_THRESHOLD),
                Constants.DEFAULT_ETH_ANOMALY_SUSPICIOUS_VOLUME_THRESHOLD);
        int anomalyHighFrequencyThreshold = (int) number(
                Constants.ETH_ANOMALY_HIGH_FREQUENCY_THRESHOLD_PROPERTY,
                environment.getSetting(Constants.ETH_ANOMALY_HIGH_FREQUENCY_THRESHOLD),
                Constants.DEFAULT_ETH_ANOMALY_HIGH_FREQUENCY_THRESHOLD);
        long anomalyHighFrequencyWindowSeconds = number(
                Constants.ETH_ANOMALY_HIGH_FREQUENCY_WINDOW_SECONDS_PROPERTY,
                environment.getSetting(Constants.ETH_ANOMALY_HIGH_FREQUENCY_WINDOW_SECONDS),
                Constants.DEFAULT_ETH_ANOMALY_HIGH_FREQUENCY_WINDOW_SECONDS);
        String mixerAddressesValue = text(Constants.ETH_ANOMALY_MIXER_ADDRESSES_PROPERTY,
                environment.getSetting(Constants.ETH_ANOMALY_MIXER_ADDRESSES),
                Constants.DEFAULT_ETH_ANOMALY_MIXER_ADDRESSES);
        List<String> anomalyMixerAddresses = parseMixerAddresses(mixerAddressesValue);

        EthereumConfig config = new EthereumConfig(url, chainId, startBlock, batchSize,
                timeoutSeconds, receiptsEnabled, retryMaxAttempts, retryDelayMillis,
                pollIntervalMillis, anomalySuspiciousVolumeThreshold,
                anomalyHighFrequencyThreshold, anomalyHighFrequencyWindowSeconds,
                anomalyMixerAddresses);
        config.validate();
        log.debug("load[3]: loaded ethereum config: " + config);
        return config;
    }

    private static String text(String property, String configValue, String fallback) {
        String propertyValue = System.getProperty(property);
        if (propertyValue != null && !propertyValue.isBlank()) {
            return propertyValue.trim();
        }
        if (configValue != null && !configValue.isBlank()) {
            return configValue.trim();
        }
        return fallback;
    }

    private static long number(String property, String configValue, long fallback) {
        String value = text(property, configValue, String.valueOf(fallback));
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            log.error("number[1]: error - " + property + " is not a number: " + value);
            throw new IllegalArgumentException("Parameter " + property + " must be a number: " + value, ex);
        }
    }

    private static BigDecimal decimal(String property, String configValue, String fallback) {
        String value = text(property, configValue, fallback);
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            log.error("decimal[1]: error - " + property + " is not a number: " + value);
            throw new IllegalArgumentException("Parameter " + property + " must be a number: " + value, ex);
        }
    }

    private static boolean bool(String property, String configValue, boolean fallback) {
        String value = text(property, configValue, String.valueOf(fallback));
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        log.error("bool[1]: error - " + property + " is not a boolean: " + value);
        throw new IllegalArgumentException("Parameter " + property + " must be true or false: " + value);
    }

    private static List<String> parseMixerAddresses(String value) {
        if (value == null || value.isBlank()) {
            return Collections.emptyList();
        }
        List<String> addresses = new ArrayList<>();
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                addresses.add(trimmed);
            }
        }
        return addresses;
    }

    public void validate() {
        if (rpcUrl == null || rpcUrl.isBlank()) {
            log.error("validate[1]: error - ethereum rpc url is required.");
            throw new IllegalArgumentException("Ethereum rpc url is required");
        }
        try {
            URI uri = new URI(rpcUrl);
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equals("http") || scheme.equals("https"))
                    || uri.getHost() == null) {
                log.error("validate[2]: error - invalid ethereum rpc url: " + rpcUrl);
                throw new IllegalArgumentException("Invalid ethereum rpc url: " + rpcUrl);
            }
        } catch (URISyntaxException ex) {
            log.error("validate[3]: error - invalid ethereum rpc url: " + rpcUrl);
            throw new IllegalArgumentException("Invalid ethereum rpc url: " + rpcUrl, ex);
        }
        if (chainId <= 0) {
            log.error("validate[4]: error - chain id must be positive.");
            throw new IllegalArgumentException("Chain id must be positive: " + chainId);
        }
        if (startBlock < 0) {
            log.error("validate[5]: error - start block cannot be negative.");
            throw new IllegalArgumentException("Start block cannot be negative: " + startBlock);
        }
        if (batchSize <= 0) {
            log.error("validate[6]: error - batch size must be positive.");
            throw new IllegalArgumentException("Batch size must be positive: " + batchSize);
        }
        if (timeoutSeconds <= 0) {
            log.error("validate[7]: error - timeout must be positive.");
            throw new IllegalArgumentException("Timeout must be positive: " + timeoutSeconds);
        }
        if (retryMaxAttempts <= 0) {
            log.error("validate[8]: error - retry max attempts must be positive.");
            throw new IllegalArgumentException("Retry max attempts must be positive: " + retryMaxAttempts);
        }
        if (retryDelayMillis < 0) {
            log.error("validate[9]: error - retry delay cannot be negative.");
            throw new IllegalArgumentException("Retry delay cannot be negative: " + retryDelayMillis);
        }
        if (pollIntervalMillis <= 0) {
            log.error("validate[10]: error - poll interval must be positive.");
            throw new IllegalArgumentException("Poll interval must be positive: " + pollIntervalMillis);
        }
        if (anomalySuspiciousVolumeThreshold == null
                || anomalySuspiciousVolumeThreshold.signum() < 0) {
            log.error("validate[11]: error - suspicious volume threshold cannot be negative.");
            throw new IllegalArgumentException(
                    "Suspicious volume threshold cannot be negative: " + anomalySuspiciousVolumeThreshold);
        }
        if (anomalyHighFrequencyThreshold <= 0) {
            log.error("validate[12]: error - high frequency threshold must be positive.");
            throw new IllegalArgumentException(
                    "High frequency threshold must be positive: " + anomalyHighFrequencyThreshold);
        }
        if (anomalyHighFrequencyWindowSeconds <= 0) {
            log.error("validate[13]: error - high frequency window must be positive.");
            throw new IllegalArgumentException(
                    "High frequency window must be positive: " + anomalyHighFrequencyWindowSeconds);
        }
        for (String mixerAddress : anomalyMixerAddresses) {
            if (mixerAddress == null
                    || !MIXER_ADDRESS_PATTERN.matcher(mixerAddress.trim()).matches()) {
                log.error("validate[14]: error - invalid mixer address: " + mixerAddress);
                throw new IllegalArgumentException("Invalid mixer address: " + mixerAddress);
            }
        }
    }

    public String getRpcUrl() {
        return rpcUrl;
    }

    public void setRpcUrl(String rpcUrl) {
        this.rpcUrl = rpcUrl;
    }

    public long getChainId() {
        return chainId;
    }

    public void setChainId(long chainId) {
        this.chainId = chainId;
    }

    public long getStartBlock() {
        return startBlock;
    }

    public void setStartBlock(long startBlock) {
        this.startBlock = startBlock;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public boolean isReceiptsEnabled() {
        return receiptsEnabled;
    }

    public void setReceiptsEnabled(boolean receiptsEnabled) {
        this.receiptsEnabled = receiptsEnabled;
    }

    public int getRetryMaxAttempts() {
        return retryMaxAttempts;
    }

    public void setRetryMaxAttempts(int retryMaxAttempts) {
        this.retryMaxAttempts = retryMaxAttempts;
    }

    public long getRetryDelayMillis() {
        return retryDelayMillis;
    }

    public void setRetryDelayMillis(long retryDelayMillis) {
        this.retryDelayMillis = retryDelayMillis;
    }

    public long getPollIntervalMillis() {
        return pollIntervalMillis;
    }

    public void setPollIntervalMillis(long pollIntervalMillis) {
        this.pollIntervalMillis = pollIntervalMillis;
    }

    public BigDecimal getAnomalySuspiciousVolumeThreshold() {
        return anomalySuspiciousVolumeThreshold;
    }

    public void setAnomalySuspiciousVolumeThreshold(BigDecimal anomalySuspiciousVolumeThreshold) {
        if (anomalySuspiciousVolumeThreshold == null) {
            log.error("setAnomalySuspiciousVolumeThreshold[1]: error - threshold cannot be null.");
            throw new IllegalArgumentException("Suspicious volume threshold cannot be null");
        }
        this.anomalySuspiciousVolumeThreshold = anomalySuspiciousVolumeThreshold;
    }

    public int getAnomalyHighFrequencyThreshold() {
        return anomalyHighFrequencyThreshold;
    }

    public void setAnomalyHighFrequencyThreshold(int anomalyHighFrequencyThreshold) {
        this.anomalyHighFrequencyThreshold = anomalyHighFrequencyThreshold;
    }

    public long getAnomalyHighFrequencyWindowSeconds() {
        return anomalyHighFrequencyWindowSeconds;
    }

    public void setAnomalyHighFrequencyWindowSeconds(long anomalyHighFrequencyWindowSeconds) {
        this.anomalyHighFrequencyWindowSeconds = anomalyHighFrequencyWindowSeconds;
    }

    public List<String> getAnomalyMixerAddresses() {
        return Collections.unmodifiableList(anomalyMixerAddresses);
    }

    public void setAnomalyMixerAddresses(List<String> anomalyMixerAddresses) {
        this.anomalyMixerAddresses = anomalyMixerAddresses == null
                ? new ArrayList<>()
                : new ArrayList<>(anomalyMixerAddresses);
    }

    @Override
    public String toString() {
        return "EthereumConfig{rpcUrl='" + rpcUrl + "', chainId=" + chainId
                + ", startBlock=" + startBlock + ", batchSize=" + batchSize
                + ", timeoutSeconds=" + timeoutSeconds
                + ", receiptsEnabled=" + receiptsEnabled
                + ", retryMaxAttempts=" + retryMaxAttempts
                + ", retryDelayMillis=" + retryDelayMillis
                + ", pollIntervalMillis=" + pollIntervalMillis
                + ", anomalySuspiciousVolumeThreshold=" + anomalySuspiciousVolumeThreshold
                + ", anomalyHighFrequencyThreshold=" + anomalyHighFrequencyThreshold
                + ", anomalyHighFrequencyWindowSeconds=" + anomalyHighFrequencyWindowSeconds
                + ", anomalyMixerAddresses=" + anomalyMixerAddresses + '}';
    }
}
