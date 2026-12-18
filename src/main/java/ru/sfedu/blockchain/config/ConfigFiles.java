package ru.sfedu.blockchain.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Поиск и чтение файлов конфигурации в файловой системе и classpath.
 */
final class ConfigFiles {

    private ConfigFiles() {
    }

    static Reader open(String path) {
        if (path == null || path.isBlank()) {
            throw new ConfigException("Config path cannot be null or empty");
        }

        Path file = Paths.get(path);
        // Сначала ищем файл в файловой системе, затем — в classpath.
        if (Files.isRegularFile(file)) {
            try {
                return Files.newBufferedReader(file, StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new ConfigException("Cannot open config file: " + path, ex);
            }
        }

        InputStream stream = ConfigFiles.class.getClassLoader().getResourceAsStream(path);
        if (stream != null) {
            return new InputStreamReader(stream, StandardCharsets.UTF_8);
        }

        throw new ConfigException("Config file not found: " + path);
    }
}
