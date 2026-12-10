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

    private Constants() {
    }
}
