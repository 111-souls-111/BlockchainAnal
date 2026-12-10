package ru.sfedu.blockchain.eth;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.Constants;
import ru.sfedu.blockchain.config.ConfigReaderFactory;
import ru.sfedu.blockchain.config.EnvironmentConfig;

import java.net.URI;
import java.net.URISyntaxException;

public class EthereumConfig {

    private static final Logger log = Logger.getLogger(EthereumConfig.class);

    private String rpcUrl;
    private long chainId;
    private long startBlock;
    private int batchSize;
    private int timeoutSeconds;

    public EthereumConfig() {
    }

    public EthereumConfig(String rpcUrl, long chainId, long startBlock,
                          int batchSize, int timeoutSeconds) {
        this.rpcUrl = rpcUrl;
        this.chainId = chainId;
        this.startBlock = startBlock;
        this.batchSize = batchSize;
        this.timeoutSeconds = timeoutSeconds;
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

        EthereumConfig config = new EthereumConfig(url, chainId, startBlock, batchSize, timeoutSeconds);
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

    @Override
    public String toString() {
        return "EthereumConfig{rpcUrl='" + rpcUrl + "', chainId=" + chainId
                + ", startBlock=" + startBlock + ", batchSize=" + batchSize
                + ", timeoutSeconds=" + timeoutSeconds + '}';
    }
}
