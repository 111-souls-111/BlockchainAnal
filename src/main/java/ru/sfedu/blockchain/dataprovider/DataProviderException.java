package ru.sfedu.blockchain.dataprovider;

public class DataProviderException extends RuntimeException {

    public DataProviderException(String message) {
        super(message);
    }

    public DataProviderException(String message, Throwable cause) {
        super(message, cause);
    }
}
