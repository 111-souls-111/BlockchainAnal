package ru.sfedu.blockchain.beans;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Сущность транзакции Ethereum.
 */
public class Transaction extends BaseEntity {

    private String txHash;
    private Long blockNumber;
    private String fromAddress;
    private String toAddress;
    private BigDecimal value;
    private LocalDateTime timestamp;
    private Boolean status;

    /**
     * Создаёт пустой экземпляр класса Transaction.
     */
    public Transaction() {
        super();
    }

    /**
     * Создаёт экземпляр класса Transaction с заданными значениями полей.
     *
     * @param txHash хэш транзакции
     * @param value объём перевода
     */
    public Transaction(String txHash, BigDecimal value) {
        super();
        this.txHash = txHash;
        this.value = value;
    }

    /**
     * Создаёт экземпляр класса Transaction с заданными значениями полей.
     *
     * @param txHash хэш транзакции
     * @param blockNumber номер блока
     * @param fromAddress адрес отправителя
     * @param toAddress адрес получателя
     * @param value объём перевода
     * @param timestamp временная метка транзакции
     * @param status признак успешного выполнения транзакции
     */
    public Transaction(String txHash, Long blockNumber, String fromAddress, String toAddress,
                       BigDecimal value, LocalDateTime timestamp, Boolean status) {
        super();
        this.txHash = txHash;
        this.blockNumber = blockNumber;
        this.fromAddress = fromAddress;
        this.toAddress = toAddress;
        this.value = value;
        this.timestamp = timestamp;
        this.status = status;
    }

    /**
     * Возвращает хэш транзакции.
     *
     * @return Хэш транзакции.
     */
    public String getTxHash() { return txHash; }
    /**
     * Задаёт хэш транзакции.
     *
     * @param txHash хэш транзакции
     */
    public void setTxHash(String txHash) { this.txHash = txHash; }
    /**
     * Возвращает номер блока.
     *
     * @return Номер блока.
     */
    public Long getBlockNumber() { return blockNumber; }
    /**
     * Задаёт номер блока.
     *
     * @param blockNumber номер блока
     */
    public void setBlockNumber(Long blockNumber) { this.blockNumber = blockNumber; }
    /**
     * Возвращает адрес отправителя.
     *
     * @return Адрес отправителя.
     */
    public String getFromAddress() { return fromAddress; }
    /**
     * Задаёт адрес отправителя.
     *
     * @param fromAddress адрес отправителя
     */
    public void setFromAddress(String fromAddress) { this.fromAddress = fromAddress; }
    /**
     * Возвращает адрес получателя.
     *
     * @return Адрес получателя.
     */
    public String getToAddress() { return toAddress; }
    /**
     * Задаёт адрес получателя.
     *
     * @param toAddress адрес получателя
     */
    public void setToAddress(String toAddress) { this.toAddress = toAddress; }
    /**
     * Возвращает объём перевода.
     *
     * @return Объём перевода.
     */
    public BigDecimal getValue() { return value; }
    /**
     * Задаёт объём перевода.
     *
     * @param value объём перевода
     */
    public void setValue(BigDecimal value) { this.value = value; }
    /**
     * Возвращает временная метка транзакции.
     *
     * @return Временная метка транзакции.
     */
    public LocalDateTime getTimestamp() { return timestamp; }
    /**
     * Задаёт временная метка транзакции.
     *
     * @param timestamp временная метка транзакции
     */
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    /**
     * Возвращает признак успешного выполнения транзакции.
     *
     * @return Признак успешного выполнения транзакции.
     */
    public Boolean getStatus() { return status; }
    /**
     * Задаёт признак успешного выполнения транзакции.
     *
     * @param status признак успешного выполнения транзакции
     */
    public void setStatus(Boolean status) { this.status = status; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "Transaction{hash='" + txHash + "', blockNumber=" + blockNumber
                + ", from='" + fromAddress + "', to='" + toAddress + "', value=" + value
                + ", timestamp=" + timestamp + ", status=" + status + '}';
    }
}
