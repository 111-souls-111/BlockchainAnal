package ru.sfedu.blockchain.config;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.Constants;

import java.util.Locale;

/**
 * Фабрика читателей конфигурации по расширению файла.
 */
public final class ConfigReaderFactory {

    private static final Logger log = Logger.getLogger(ConfigReaderFactory.class);

    private ConfigReaderFactory() {
    }

    /**
     * Создаёт читатель конфигурации по расширению файла.
     *
     * @param path путь к файлу конфигурации
     * @return читатель конфигурации окружения.
     */
    public static IEnvironmentConfigReader create(String path) {
        log.debug("ConfigReaderFactory[1]: creating reader for " + path);
        if (path == null || path.isBlank()) {
            log.error("ConfigReaderFactory[2]: config path cannot be null or empty.");
            throw new IllegalArgumentException("Config path cannot be null or empty");
        }

        String lowerCasePath = path.toLowerCase(Locale.ROOT);
        if (lowerCasePath.endsWith(".properties")) {
            return new PropertiesConfigReader();
        }
        if (lowerCasePath.endsWith(".yml") || lowerCasePath.endsWith(".yaml")) {
            return new YamlConfigReader();
        }
        if (lowerCasePath.endsWith(".xml")) {
            return new XmlConfigReader();
        }

        log.error("ConfigReaderFactory[3]: unsupported config format: " + path);
        throw new IllegalArgumentException("Unsupported config format: " + path);
    }

    /**
     * Создаёт читатель конфигурации по умолчанию для указанного имени файла.
     *
     * @param defaultConfigFile имя файла конфигурации по умолчанию
     * @return читатель конфигурации окружения.
     */
    public static IEnvironmentConfigReader createDefault(String defaultConfigFile) {
        String path = System.getProperty(Constants.CONFIG_PATH_PROPERTY, defaultConfigFile);
        log.debug("ConfigReaderFactory[4]: resolved config path = " + path);
        return create(path);
    }
}
