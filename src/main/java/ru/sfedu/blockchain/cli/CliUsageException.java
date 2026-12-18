package ru.sfedu.blockchain.cli;

/**
 * Исключение некорректных аргументов командной строки.
 */
public class CliUsageException extends RuntimeException {

    /**
     * Создаёт экземпляр класса CliUsageException с заданными значениями полей.
     *
     * @param message текст сообщения
     */
    public CliUsageException(String message) {
        super(message);
    }
}
