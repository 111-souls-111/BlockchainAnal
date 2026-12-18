package ru.sfedu.blockchain.config;

/**
 * Исключение загрузки или разбора конфигурации.
 */
public class ConfigException extends RuntimeException {

    /**
     * Создаёт экземпляр класса ConfigException с заданными значениями полей.
     *
     * @param message текст сообщения
     */
    public ConfigException(String message) {
        super(message);
    }

    /**
     * Создаёт экземпляр класса ConfigException с заданными значениями полей.
     *
     * @param message текст сообщения
     * @param cause причина исключения
     */
    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
