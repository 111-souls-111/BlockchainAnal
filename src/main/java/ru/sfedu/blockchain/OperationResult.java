package ru.sfedu.blockchain;

import java.util.Objects;
import java.util.Optional;

public class OperationResult<T> {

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

    public static <T> OperationResult<T> success(T data) {
        return new OperationResult<>(ResultStatus.SUCCESS, "Operation completed successfully", data);
    }

    public static <T> OperationResult<T> success(T data, String message) {
        return new OperationResult<>(ResultStatus.SUCCESS, message, data);
    }

    public static <T> OperationResult<T> notFound(String message) {
        return new OperationResult<>(ResultStatus.NOT_FOUND, message, null);
    }

    public static <T> OperationResult<T> error(String message) {
        return new OperationResult<>(ResultStatus.ERROR, message, null);
    }

    public ResultStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public Optional<T> getData() {
        return data;
    }

    public boolean isSuccess() {
        return status == ResultStatus.SUCCESS;
    }

    @Override
    public String toString() {
        return "OperationResult{status=" + status + ", message='" + message
                + "', data=" + data + '}';
    }
}
