package ru.sfedu.blockchain.config;

/**
 * Интерфейс чтения конфигурации окружения.
 */
public interface IEnvironmentConfigReader {

    /**
     * Читает файл конфигурации окружения и преобразует его в объект EnvironmentConfig.
     *
     * @param path путь к файлу конфигурации
     * @return прочитанная конфигурация окружения.
     */
    EnvironmentConfig read(String path);
}
