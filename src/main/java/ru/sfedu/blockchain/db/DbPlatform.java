package ru.sfedu.blockchain.db;

import java.util.Locale;

/**
 * Поддерживаемые платформы СУБД.
 */
public enum DbPlatform {

    POSTGRES("org.postgresql.Driver", "jdbc:postgresql:",
            "jdbc:postgresql://localhost:5432/blockchain"),

    H2("org.h2.Driver", "jdbc:h2:",
            "jdbc:h2:mem:blockchain;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");

    private final String driverClass;
    private final String urlPrefix;
    private final String defaultUrl;

    DbPlatform(String driverClass, String urlPrefix, String defaultUrl) {
        this.driverClass = driverClass;
        this.urlPrefix = urlPrefix;
        this.defaultUrl = defaultUrl;
    }

    /**
     * Возвращает имя класса JDBC-драйвера.
     *
     * @return Имя класса JDBC-драйвера.
     */
    public String getDriverClass() {
        return driverClass;
    }

    /**
     * Возвращает префикс JDBC URL.
     *
     * @return Префикс JDBC URL.
     */
    public String getUrlPrefix() {
        return urlPrefix;
    }

    /**
     * Возвращает URL по умолчанию.
     *
     * @return URL по умолчанию.
     */
    public String getDefaultUrl() {
        return defaultUrl;
    }

    /**
     * Проверяет, соответствует ли JDBC URL данной платформе СУБД.
     *
     * @param url JDBC URL подключения
     * @return true, если URL начинается с префикса платформы.
     */
    public boolean supports(String url) {
        return url != null && url.startsWith(urlPrefix);
    }

    /**
     * Определяет платформу СУБД по её имени.
     *
     * @param value имя платформы (postgres, mysql, h2)
     * @return найденная платформа СУБД.
     */
    public static DbPlatform from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Database platform cannot be null or empty");
        }
        try {
            return DbPlatform.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported database platform: " + value);
        }
    }
}
