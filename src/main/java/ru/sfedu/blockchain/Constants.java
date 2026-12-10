package ru.sfedu.blockchain;

public final class Constants {

    public static final String CONFIG_PATH_PROPERTY = "blockchain.config.path";

    public static final String DEFAULT_PROPERTIES_CONFIG = "environment.properties";

    public static final String DEFAULT_YAML_CONFIG = "environment.yml";

    public static final String DEFAULT_XML_CONFIG = "environment.xml";

    public static final String PLANETS_KEY = "planets";

    public static final String MONTHS_PREFIX = "months.";

    public static final String SETTINGS_PREFIX = "settings.";

    public static final String DEFAULT_ACTOR = "system";

    public static final String MONGO_URI_PROPERTY = "blockchain.mongo.uri";
    public static final String DEFAULT_MONGO_URI = "mongodb://localhost:27017";
    public static final String DEFAULT_MONGO_DATABASE = "blockchain";
    public static final String HISTORY_COLLECTION = "history";

    public static final String DATA_DIR_PROPERTY = "blockchain.data.dir";
    public static final String DEFAULT_DATA_DIR = "data";

    private Constants() {
    }
}
