package ru.sfedu.blockchain;

import java.util.Objects;
import java.util.Optional;

/**
 * Результат выполнения публичного метода API: статус, сообщение и опциональные данные.
 */
public class OperationResult<T> {

    /**
     * Статусы результата операции.
     */
    public enum ResultStatus {
        SUCCESS,
        NOT_FOUND,
        ERROR
    }

    private final ResultStatus status;
    private final String message;
    private final Optional<T> data;

    private OperationResult(ResultStatus status, String message, T data) {
        this.status = Objects.requireNonNull(status, "Status cannot be null");
        this.message = message == null ? "" : message;
        this.data = Optional.ofNullable(data);
    }

    /**
     * Создаёт успешный результат операции с переданными данными.
     *
     * @param data данные результата
     * @return успешный результат с переданными данными.
     */
    public static <T> OperationResult<T> success(T data) {
        return new OperationResult<>(ResultStatus.SUCCESS, "Operation completed successfully", data);
    }

    /**
     * Создаёт успешный результат операции с переданными данными и сообщением.
     *
     * @param data данные результата
     * @param message сообщение об успешном выполнении
     * @return успешный результат с переданными данными и сообщением.
     */
    public static <T> OperationResult<T> success(T data, String message) {
        return new OperationResult<>(ResultStatus.SUCCESS, message, data);
    }

    /**
     * Создаёт результат операции об отсутствии запрошенных данных.
     *
     * @param message сообщение об отсутствии данных
     * @return результат со статусом NOT_FOUND.
     */
    public static <T> OperationResult<T> notFound(String message) {
        return new OperationResult<>(ResultStatus.NOT_FOUND, message, null);
    }

    /**
     * Создаёт результат неуспешной операции.
     *
     * @param message описание ошибки
     * @return результат со статусом ERROR.
     */
    public static <T> OperationResult<T> error(String message) {
        return new OperationResult<>(ResultStatus.ERROR, message, null);
    }

    /**
     * Возвращает статус результата операции.
     *
     * @return Статус результата операции.
     */
    public ResultStatus getStatus() {
        return status;
    }

    /**
     * Возвращает сообщение о результате операции.
     *
     * @return Сообщение о результате операции.
     */
    public String getMessage() {
        return message;
    }

    /**
     * Возвращает данные результата операции.
     *
     * @return Данные результата операции.
     */
    public Optional<T> getData() {
        return data;
    }

    /**
     * Проверяет, завершилась ли операция успешно.
     *
     * @return true, если статус результата равен SUCCESS.
     */
    public boolean isSuccess() {
        return status == ResultStatus.SUCCESS;
    }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "OperationResult{status=" + status + ", message='" + message
                + "', data=" + data + '}';
    }
}
