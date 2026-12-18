package ru.sfedu.blockchain.history;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.Constants;
import ru.sfedu.blockchain.config.ConfigReaderFactory;
import ru.sfedu.blockchain.config.EnvironmentConfig;

/**
 * Конфигурация подключения к MongoDB для истории изменений.
 */
public class HistoryConfig {

    private static final Logger log = Logger.getLogger(HistoryConfig.class);

    private String uri;
    private String database;
    private String collection;
    private String actor;

    /**
     * Создаёт пустой экземпляр класса HistoryConfig.
     */
    public HistoryConfig() {
        this.uri = Constants.DEFAULT_MONGO_URI;
        this.database = Constants.DEFAULT_MONGO_DATABASE;
        this.collection = Constants.DEFAULT_MONGO_COLLECTION;
        this.actor = Constants.DEFAULT_ACTOR;
    }

    /**
     * Создаёт экземпляр класса HistoryConfig с заданными значениями полей.
     *
     * @param uri URI подключения к MongoDB
     * @param database имя базы данных MongoDB
     * @param collection имя коллекции истории
     * @param actor имя автора изменений по умолчанию
     */
    public HistoryConfig(String uri, String database, String collection, String actor) {
        this.uri = uri;
        this.database = database;
        this.collection = collection;
        this.actor = actor;
    }

    /**
     * Загружает конфигурацию MongoDB из файла окружения или JVM-свойств.
     *
     * @return загруженная конфигурация истории.
     */
    public static HistoryConfig load() {
        String path = System.getProperty(Constants.CONFIG_PATH_PROPERTY, Constants.DEFAULT_PROPERTIES_CONFIG);
        return load(path);
    }

    /**
     * Загружает конфигурацию MongoDB из указанного файла или JVM-свойств.
     *
     * @param configPath путь к файлу конфигурации
     * @return загруженная конфигурация истории.
     */
    public static HistoryConfig load(String configPath) {
        log.debug("load[1]: loading history config from " + configPath);
        if (configPath == null || configPath.isBlank()) {
            log.error("load[2]: error - config path cannot be null or empty.");
            throw new IllegalArgumentException("Config path cannot be null or empty");
        }

        EnvironmentConfig environment = ConfigReaderFactory.create(configPath).read(configPath);
        String uri = value(Constants.MONGO_URI_PROPERTY,
                environment.getSetting(Constants.MONGO_URI), Constants.DEFAULT_MONGO_URI);
        String database = value(Constants.MONGO_DATABASE_PROPERTY,
                environment.getSetting(Constants.MONGO_DATABASE), Constants.DEFAULT_MONGO_DATABASE);
        String collection = value(Constants.MONGO_COLLECTION_PROPERTY,
                environment.getSetting(Constants.MONGO_COLLECTION), Constants.DEFAULT_MONGO_COLLECTION);
        String actor = value(Constants.ACTOR_PROPERTY,
                environment.getSetting(Constants.ACTOR), Constants.DEFAULT_ACTOR);

        HistoryConfig config = new HistoryConfig(uri, database, collection, actor);
        config.validate();
        log.debug("load[3]: loaded history config: " + config);
        return config;
    }

    private static String value(String property, String configValue, String fallback) {
        String propertyValue = System.getProperty(property);
        if (propertyValue != null && !propertyValue.isBlank()) {
            return propertyValue.trim();
        }
        if (configValue != null && !configValue.isBlank()) {
            return configValue.trim();
        }
        return fallback;
    }

    /**
     * Проверяет корректность URI MongoDB, имени базы, коллекции и автора.
     */
    public void validate() {
        if (uri == null || uri.isBlank()
                || (!uri.startsWith("mongodb://") && !uri.startsWith("mongodb+srv://"))
                || uri.endsWith("://")) {
            log.error("validate[1]: error - invalid MongoDB URI: " + uri);
            throw new IllegalArgumentException("Invalid MongoDB URI: " + uri);
        }
        if (database == null || database.isBlank()) {
            log.error("validate[2]: error - MongoDB database is required.");
            throw new IllegalArgumentException("MongoDB database is required");
        }
        if (collection == null || collection.isBlank()) {
            log.error("validate[3]: error - MongoDB collection is required.");
            throw new IllegalArgumentException("MongoDB collection is required");
        }
        if (actor == null || actor.isBlank()) {
            log.error("validate[4]: error - history actor is required.");
            throw new IllegalArgumentException("History actor is required");
        }
    }

    /**
     * Возвращает URI подключения к MongoDB.
     *
     * @return URI подключения к MongoDB.
     */
    public String getUri() { return uri; }
    /**
     * Задаёт URI подключения к MongoDB.
     *
     * @param uri URI подключения к MongoDB
     */
    public void setUri(String uri) { this.uri = uri; }
    /**
     * Возвращает имя базы данных MongoDB.
     *
     * @return Имя базы данных MongoDB.
     */
    public String getDatabase() { return database; }
    /**
     * Задаёт имя базы данных MongoDB.
     *
     * @param database имя базы данных MongoDB
     */
    public void setDatabase(String database) { this.database = database; }
    /**
     * Возвращает имя коллекции истории.
     *
     * @return Имя коллекции истории.
     */
    public String getCollection() { return collection; }
    /**
     * Задаёт имя коллекции истории.
     *
     * @param collection имя коллекции истории
     */
    public void setCollection(String collection) { this.collection = collection; }
    /**
     * Возвращает имя автора изменений по умолчанию.
     *
     * @return Имя автора изменений по умолчанию.
     */
    public String getActor() { return actor; }
    /**
     * Задаёт имя автора изменений по умолчанию.
     *
     * @param actor имя автора изменений по умолчанию
     */
    public void setActor(String actor) { this.actor = actor; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "HistoryConfig{uri='" + uri + "', database='" + database
                + "', collection='" + collection + "', actor='" + actor + "'}";
    }
}
