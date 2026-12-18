package ru.sfedu.blockchain.eth;

/**
 * Исключение Ethereum JSON-RPC с кодом ошибки.
 */
public class RpcException extends RuntimeException {

    private final Integer code;

    /**
     * Создаёт экземпляр класса RpcException с заданными значениями полей.
     *
     * @param message текст сообщения
     */
    public RpcException(String message) {
        super(message);
        this.code = null;
    }

    /**
     * Создаёт экземпляр класса RpcException с заданными значениями полей.
     *
     * @param message текст сообщения
     * @param cause причина исключения
     */
    public RpcException(String message, Throwable cause) {
        super(message, cause);
        this.code = null;
    }

    /**
     * Создаёт экземпляр класса RpcException с заданными значениями полей.
     *
     * @param message текст сообщения
     * @param code код ошибки JSON-RPC
     */
    public RpcException(String message, int code) {
        super(message);
        this.code = code;
    }

    /**
     * Возвращает код ошибки JSON-RPC.
     *
     * @return Код ошибки JSON-RPC.
     */
    public Integer getCode() {
        return code;
    }
}
