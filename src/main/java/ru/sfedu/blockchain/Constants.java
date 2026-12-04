package ru.sfedu.blockchain;

/**
 * Константы приложения: имена JVM-свойств, файлов конфигурации и ключей настроек.
 * Значения вынесены в константы, чтобы избежать «магических строк» в коде.
 */
public final class Constants {

    /** JVM-свойство с путём к файлу переменных окружения. */
    public static final String CONFIG_PATH_PROPERTY = "blockchain.config.path";

    /** Файл конфигурации по умолчанию в формате properties. */
    public static final String DEFAULT_PROPERTIES_CONFIG = "environment.properties";

    /** Файл конфигурации по умолчанию в формате YAML. */
    public static final String DEFAULT_YAML_CONFIG = "environment.yml";

    /** Файл конфигурации по умолчанию в формате XML. */
    public static final String DEFAULT_XML_CONFIG = "environment.xml";

    /** Ключ списка планет в properties/YAML. */
    public static final String PLANETS_KEY = "planets";

    /** Префикс ключей месяцев в properties. */
    public static final String MONTHS_PREFIX = "months.";

    /** Префикс ключей пользовательских настроек в properties. */
    public static final String SETTINGS_PREFIX = "settings.";

    /** Имя пользователя по умолчанию для истории изменений. */
    public static final String DEFAULT_ACTOR = "system";

    private Constants() {
    }
}
