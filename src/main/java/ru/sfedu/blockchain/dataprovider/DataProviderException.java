package ru.sfedu.blockchain.dataprovider;

/**
 * Исключение операций с источником данных.
 */
public class DataProviderException extends RuntimeException {

    /**
     * Создаёт экземпляр класса DataProviderException с заданными значениями полей.
     *
     * @param message текст сообщения
     */
    public DataProviderException(String message) {
        super(message);
    }

    /**
     * Создаёт экземпляр класса DataProviderException с заданными значениями полей.
     *
     * @param message текст сообщения
     * @param cause причина исключения
     */
    public DataProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
