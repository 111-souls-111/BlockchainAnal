package ru.sfedu.blockchain.eth;

public class RpcException extends RuntimeException {

    private final Integer code;

    public RpcException(String message) {
        super(message);
        this.code = null;
    }

    public RpcException(String message, Throwable cause) {
        super(message, cause);
        this.code = null;
    }

    public RpcException(String message, int code) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}
