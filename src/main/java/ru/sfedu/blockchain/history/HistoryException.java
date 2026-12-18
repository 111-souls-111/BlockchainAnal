package ru.sfedu.blockchain.history;

/**
 * Исключение операций с историей изменений.
 */
public class HistoryException extends RuntimeException {

    /**
     * Создаёт экземпляр класса HistoryException с заданными значениями полей.
     *
     * @param message текст сообщения
     */
    public HistoryException(String message) {
        super(message);
    }

    /**
     * Создаёт экземпляр класса HistoryException с заданными значениями полей.
     *
     * @param message текст сообщения
     * @param cause причина исключения
     */
    public HistoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
