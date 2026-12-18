package ru.sfedu.blockchain.db;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.Constants;
import ru.sfedu.blockchain.config.ConfigReaderFactory;
import ru.sfedu.blockchain.config.EnvironmentConfig;

/**
 * Конфигурация подключения к реляционной базе данных.
 */
public class DatabaseConfig {

    private static final Logger log = Logger.getLogger(DatabaseConfig.class);

    private DbPlatform platform;
    private String url;
    private String user;
    private String password;

    /**
     * Создаёт пустой экземпляр класса DatabaseConfig.
     */
    public DatabaseConfig() {
    }

    /**
     * Создаёт экземпляр класса DatabaseConfig с заданными значениями полей.
     *
     * @param platform платформа СУБД
     * @param url URL подключения к базе данных
     * @param user имя пользователя базы данных
     * @param password пароль пользователя базы данных
     */
    public DatabaseConfig(DbPlatform platform, String url, String user, String password) {
        this.platform = platform;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * Загружает конфигурацию БД из файла окружения или JVM-свойств.
     *
     * @return загруженная конфигурация базы данных.
     */
    public static DatabaseConfig load() {
        String path = System.getProperty(Constants.CONFIG_PATH_PROPERTY, Constants.DEFAULT_PROPERTIES_CONFIG);
        return load(path);
    }

    /**
     * Загружает конфигурацию БД из указанного файла или JVM-свойств.
     *
     * @param configPath путь к файлу конфигурации
     * @return загруженная конфигурация базы данных.
     */
    public static DatabaseConfig load(String configPath) {
        log.debug("load[1]: loading database config from " + configPath);
        if (configPath == null || configPath.isBlank()) {
            log.error("load[2]: error - config path cannot be null or empty.");
            throw new IllegalArgumentException("Config path cannot be null or empty");
        }

        EnvironmentConfig environment = ConfigReaderFactory.create(configPath).read(configPath);

        String platformValue = value(Constants.DB_PLATFORM_PROPERTY,
                environment.getSetting(Constants.DB_PLATFORM), Constants.DEFAULT_DB_PLATFORM);
        DbPlatform platform = DbPlatform.from(platformValue);

        String url = value(Constants.DB_URL_PROPERTY,
                environment.getSetting(Constants.DB_URL), platform.getDefaultUrl());
        String user = value(Constants.DB_USER_PROPERTY,
                environment.getSetting(Constants.DB_USER), Constants.DEFAULT_DB_USER);
        String password = value(Constants.DB_PASSWORD_PROPERTY,
                environment.getSetting(Constants.DB_PASSWORD), Constants.DEFAULT_DB_PASSWORD);

        DatabaseConfig config = new DatabaseConfig(platform, url, user, password);
        config.validate();
        log.debug("load[3]: loaded database config: " + config);
        return config;
    }

    private static String value(String property, String configValue, String fallback) {
        String propertyValue = System.getProperty(property);
        if (propertyValue != null && !propertyValue.isBlank()) {
            return propertyValue;
        }
        if (configValue != null && !configValue.isBlank()) {
            return configValue;
        }
        return fallback;
    }

    /**
     * Проверяет корректность платформы, URL и учётных данных БД.
     */
    public void validate() {
        if (platform == null) {
            log.error("validate[1]: error - database platform is required.");
            throw new IllegalArgumentException("Database platform is required");
        }
        if (url == null || url.isBlank()) {
            log.error("validate[2]: error - database url is required.");
            throw new IllegalArgumentException("Database url is required");
        }
        if (!platform.supports(url)) {
            log.error("validate[3]: error - url " + url + " does not match platform " + platform);
            throw new IllegalArgumentException(
                    "Database url does not match platform " + platform + ": " + url);
        }
        if (user == null || user.isBlank()) {
            log.error("validate[4]: error - database user is required.");
            throw new IllegalArgumentException("Database user is required");
        }
    }

    /**
     * Возвращает платформа СУБД.
     *
     * @return Платформа СУБД.
     */
    public DbPlatform getPlatform() {
        return platform;
    }

    /**
     * Задаёт платформа СУБД.
     *
     * @param platform платформа СУБД
     */
    public void setPlatform(DbPlatform platform) {
        this.platform = platform;
    }

    /**
     * Возвращает URL подключения к базе данных.
     *
     * @return URL подключения к базе данных.
     */
    public String getUrl() {
        return url;
    }

    /**
     * Задаёт URL подключения к базе данных.
     *
     * @param url URL подключения к базе данных
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * Возвращает имя пользователя базы данных.
     *
     * @return Имя пользователя базы данных.
     */
    public String getUser() {
        return user;
    }

    /**
     * Задаёт имя пользователя базы данных.
     *
     * @param user имя пользователя базы данных
     */
    public void setUser(String user) {
        this.user = user;
    }

    /**
     * Возвращает пароль пользователя базы данных.
     *
     * @return Пароль пользователя базы данных.
     */
    public String getPassword() {
        return password;
    }

    /**
     * Задаёт пароль пользователя базы данных.
     *
     * @param password пароль пользователя базы данных
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "DatabaseConfig{platform=" + platform + ", url='" + url + "', user='" + user + "'}";
    }
}
