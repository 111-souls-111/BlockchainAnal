package ru.sfedu.blockchain.config;

/**
 * Абстрактный интерфейс чтения переменных окружения из файла.
 */
public interface IEnvironmentConfigReader {

    /**
     * Читает конфигурацию из файла.
     *
     * @param path путь к файлу в файловой системе или имя ресурса в classpath
     * @return прочитанная конфигурация
     * @throws ConfigException если файл не найден или содержит ошибки
     */
    EnvironmentConfig read(String path);
}
