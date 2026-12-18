package ru.sfedu.blockchain.util;

/**
 * Исключение преобразования JSON.
 */
public class JsonConversionException extends RuntimeException {

    /**
     * Создаёт экземпляр класса JsonConversionException с заданными значениями полей.
     *
     * @param message текст сообщения
     */
    public JsonConversionException(String message) {
        super(message);
    }

    /**
     * Создаёт экземпляр класса JsonConversionException с заданными значениями полей.
     *
     * @param message текст сообщения
     * @param cause причина исключения
     */
    public JsonConversionException(String message, Throwable cause) {
        super(message, cause);
    }
}
