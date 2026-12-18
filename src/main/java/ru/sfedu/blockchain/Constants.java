package ru.sfedu.blockchain;

/**
 * Константы имён JVM-свойств, ключей конфигурации и значений по умолчанию.
 */
public final class Constants {

    public static final String CONFIG_PATH_PROPERTY = "blockchain.config.path";

    public static final String DEFAULT_PROPERTIES_CONFIG = "environment.properties";

    public static final String DEFAULT_YAML_CONFIG = "environment.yml";

    public static final String DEFAULT_XML_CONFIG = "environment.xml";

    public static final String PLANETS_KEY = "planets";

    public static final String MONTHS_PREFIX = "months.";

    public static final String SETTINGS_PREFIX = "settings.";

    public static final String ACTOR = "actor";
    public static final String ACTOR_PROPERTY = "blockchain.actor";
    public static final String DEFAULT_ACTOR = "system";

    public static final String MONGO_URI = "mongo.uri";
    public static final String MONGO_DATABASE = "mongo.database";
    public static final String MONGO_COLLECTION = "mongo.collection";
    public static final String MONGO_URI_PROPERTY = "blockchain.mongo.uri";
    public static final String MONGO_DATABASE_PROPERTY = "blockchain.mongo.database";
    public static final String MONGO_COLLECTION_PROPERTY = "blockchain.mongo.collection";
    public static final String DEFAULT_MONGO_URI = "mongodb://localhost:27017";
    public static final String DEFAULT_MONGO_DATABASE = "blockchain";
    public static final String DEFAULT_MONGO_COLLECTION = "history";
    public static final String HISTORY_COLLECTION = DEFAULT_MONGO_COLLECTION;

    public static final String DATA_DIR_PROPERTY = "blockchain.data.dir";
    public static final String DEFAULT_DATA_DIR = "data";

    public static final String DB_PLATFORM = "db.platform";
    public static final String DB_URL = "db.url";
    public static final String DB_USER = "db.user";
    public static final String DB_PASSWORD = "db.password";

    public static final String DB_PLATFORM_PROPERTY = "blockchain.db.platform";
    public static final String DB_URL_PROPERTY = "blockchain.db.url";
    public static final String DB_USER_PROPERTY = "blockchain.db.user";
    public static final String DB_PASSWORD_PROPERTY = "blockchain.db.password";

    public static final String DEFAULT_DB_PLATFORM = "postgres";
    public static final String DEFAULT_DB_USER = "blockchain";
    public static final String DEFAULT_DB_PASSWORD = "blockchain";

    public static final String ETH_RPC_URL = "eth.rpc.url";
    public static final String ETH_CHAIN_ID = "eth.chain.id";
    public static final String ETH_START_BLOCK = "eth.start.block";
    public static final String ETH_BATCH_SIZE = "eth.batch.size";
    public static final String ETH_TIMEOUT_SECONDS = "eth.timeout.seconds";
    public static final String ETH_RECEIPTS_ENABLED = "eth.receipts.enabled";
    public static final String ETH_RETRY_MAX_ATTEMPTS = "eth.retry.max.attempts";
    public static final String ETH_RETRY_DELAY_MILLIS = "eth.retry.delay.millis";
    public static final String ETH_POLL_INTERVAL_MILLIS = "eth.poll.interval.millis";
    public static final String ETH_ANOMALY_SUSPICIOUS_VOLUME_THRESHOLD = "eth.anomaly.suspicious.volume.threshold";
    public static final String ETH_ANOMALY_HIGH_FREQUENCY_THRESHOLD = "eth.anomaly.high.frequency.threshold";
    public static final String ETH_ANOMALY_HIGH_FREQUENCY_WINDOW_SECONDS = "eth.anomaly.high.frequency.window.seconds";
    public static final String ETH_ANOMALY_MIXER_ADDRESSES = "eth.anomaly.mixer.addresses";

    public static final String ETH_RPC_URL_PROPERTY = "blockchain.eth.rpc.url";
    public static final String ETH_CHAIN_ID_PROPERTY = "blockchain.eth.chain.id";
    public static final String ETH_START_BLOCK_PROPERTY = "blockchain.eth.start.block";
    public static final String ETH_BATCH_SIZE_PROPERTY = "blockchain.eth.batch.size";
    public static final String ETH_TIMEOUT_SECONDS_PROPERTY = "blockchain.eth.timeout.seconds";
    public static final String ETH_RECEIPTS_ENABLED_PROPERTY = "blockchain.eth.receipts.enabled";
    public static final String ETH_RETRY_MAX_ATTEMPTS_PROPERTY = "blockchain.eth.retry.max.attempts";
    public static final String ETH_RETRY_DELAY_MILLIS_PROPERTY = "blockchain.eth.retry.delay.millis";
    public static final String ETH_POLL_INTERVAL_MILLIS_PROPERTY = "blockchain.eth.poll.interval.millis";
    public static final String ETH_ANOMALY_SUSPICIOUS_VOLUME_THRESHOLD_PROPERTY =
            "blockchain.eth.anomaly.suspicious.volume.threshold";
    public static final String ETH_ANOMALY_HIGH_FREQUENCY_THRESHOLD_PROPERTY =
            "blockchain.eth.anomaly.high.frequency.threshold";
    public static final String ETH_ANOMALY_HIGH_FREQUENCY_WINDOW_SECONDS_PROPERTY =
            "blockchain.eth.anomaly.high.frequency.window.seconds";
    public static final String ETH_ANOMALY_MIXER_ADDRESSES_PROPERTY =
            "blockchain.eth.anomaly.mixer.addresses";

    public static final String DEFAULT_ETH_RPC_URL = "https://ethereum.rpc.thirdweb.com";
    public static final long DEFAULT_ETH_CHAIN_ID = 1L;
    public static final long DEFAULT_ETH_START_BLOCK = 19_000_000L;
    public static final int DEFAULT_ETH_BATCH_SIZE = 10;
    public static final int DEFAULT_ETH_TIMEOUT_SECONDS = 20;
    public static final boolean DEFAULT_ETH_RECEIPTS_ENABLED = true;
    public static final int DEFAULT_ETH_RETRY_MAX_ATTEMPTS = 3;
    public static final long DEFAULT_ETH_RETRY_DELAY_MILLIS = 500L;
    public static final long DEFAULT_ETH_POLL_INTERVAL_MILLIS = 5000L;
    public static final String DEFAULT_ETH_ANOMALY_SUSPICIOUS_VOLUME_THRESHOLD =
            "100000000000000000000";
    public static final int DEFAULT_ETH_ANOMALY_HIGH_FREQUENCY_THRESHOLD = 10;
    public static final long DEFAULT_ETH_ANOMALY_HIGH_FREQUENCY_WINDOW_SECONDS = 3600L;
    public static final String DEFAULT_ETH_ANOMALY_MIXER_ADDRESSES = "";

    private Constants() {
    }
}
