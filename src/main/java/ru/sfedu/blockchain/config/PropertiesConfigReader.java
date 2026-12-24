package ru.sfedu.blockchain.config;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.Constants;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;

/**
 * Читатель конфигурации в формате properties.
 */
public class PropertiesConfigReader implements IEnvironmentConfigReader {

    private static final Logger log = Logger.getLogger(PropertiesConfigReader.class);

    /**
     * Читает файл конфигурации окружения и преобразует его в объект EnvironmentConfig.
     *
     * @param path путь к файлу конфигурации
     * @return прочитанная конфигурация окружения.
     */
    @Override
    public EnvironmentConfig read(String path) {
        log.debug("PropertiesConfigReader[1]: started reading config from " + path);

        Properties properties = new Properties();
        try (Reader reader = ConfigFiles.open(path)) {
            properties.load(reader);
        } catch (IOException ex) {
            log.error("PropertiesConfigReader[2]: error reading " + path + ": " + ex.getMessage(), ex);
            throw new ConfigException("Cannot read properties config: " + path, ex);
        }

        EnvironmentConfig config = new EnvironmentConfig();
        config.setPlanets(parsePlanets(properties.getProperty(Constants.PLANETS_KEY)));
        config.setMonths(parseMonths(properties));
        config.setSettings(parseSettings(properties));

        log.debug("PropertiesConfigReader[3]: config loaded. planets=" + config.getPlanets().size()
                + ", months=" + config.getMonths().size()
                + ", settings=" + config.getSettings().size());
        return config;
    }

    private List<String> parsePlanets(String value) {
        if (value == null || value.isBlank()) {
            log.debug("PropertiesConfigReader[4]: planets key is absent or empty.");
            return new ArrayList<>();
        }
        List<String> planets = Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .collect(Collectors.toList());
        log.debug("PropertiesConfigReader[5]: parsed planets = " + planets);
        return planets;
    }

    private Map<Integer, String> parseMonths(Properties properties) {
        Map<Integer, String> months = properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith(Constants.MONTHS_PREFIX))
                .sorted(Comparator.comparingInt(this::parseMonthNumber))
                .collect(Collectors.toMap(
                        this::parseMonthNumber,
                        properties::getProperty,
                        (first, second) -> first,
                        LinkedHashMap::new));
        log.debug("PropertiesConfigReader[6]: parsed months = " + months);
        return months;
    }

    private int parseMonthNumber(String key) {
        try {
            return Integer.parseInt(key.substring(Constants.MONTHS_PREFIX.length()));
        } catch (NumberFormatException ex) {
            log.error("PropertiesConfigReader[7]: invalid month key: " + key, ex);
            throw new ConfigException("Invalid month key in properties: " + key, ex);
        }
    }

    private Map<String, String> parseSettings(Properties properties) {
        Map<String, String> settings = properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith(Constants.SETTINGS_PREFIX))
                .collect(Collectors.toMap(
                        key -> key.substring(Constants.SETTINGS_PREFIX.length()),
                        properties::getProperty,
                        (first, second) -> first,
                        LinkedHashMap::new));
        log.debug("PropertiesConfigReader[8]: parsed settings = " + settings.keySet());
        return settings;
    }
}
