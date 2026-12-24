package ru.sfedu.blockchain.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.apache.log4j.Logger;

import java.io.IOException;
import java.io.Reader;

/**
 * Читатель конфигурации в формате YAML.
 */
public class YamlConfigReader implements IEnvironmentConfigReader {

    private static final Logger log = Logger.getLogger(YamlConfigReader.class);

    private final ObjectMapper mapper = new ObjectMapper(new YAMLFactory());

    /**
     * Читает файл конфигурации окружения и преобразует его в объект EnvironmentConfig.
     *
     * @param path путь к файлу конфигурации
     * @return прочитанная конфигурация окружения.
     */
    @Override
    public EnvironmentConfig read(String path) {
        log.debug("YamlConfigReader[1]: started reading config from " + path);

        try (Reader reader = ConfigFiles.open(path)) {
            EnvironmentConfig config = mapper.readValue(reader, EnvironmentConfig.class);
            log.debug("YamlConfigReader[2]: config loaded. planets=" + config.getPlanets().size()
                    + ", months=" + config.getMonths().size()
                    + ", settings=" + config.getSettings().size());
            return config;
        } catch (IOException ex) {
            log.error("YamlConfigReader[3]: error reading " + path + ": " + ex.getMessage(), ex);
            throw new ConfigException("Cannot read YAML config: " + path, ex);
        }
    }
}
