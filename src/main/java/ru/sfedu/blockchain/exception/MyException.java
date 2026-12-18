package ru.sfedu.blockchain.exception;

/**
 * Исключение прикладных операций с файлами.
 */
public class MyException extends Exception {

    /**
     * Создаёт экземпляр класса MyException с заданными значениями полей.
     *
     * @param message текст сообщения
     */
    public MyException(String message) {
        super(message);
    }

    /**
     * Создаёт экземпляр класса MyException с заданными значениями полей.
     *
     * @param message текст сообщения
     * @param cause причина исключения
     */
    public MyException(String message, Throwable cause) {
        super(message, cause);
    }
}
