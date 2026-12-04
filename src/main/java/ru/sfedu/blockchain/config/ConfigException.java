package ru.sfedu.blockchain.config;

/**
 * Исключение при загрузке переменных окружения.
 */
public class ConfigException extends RuntimeException {

    public ConfigException(String message) {
        super(message);
    }

    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
