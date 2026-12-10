package ru.sfedu.blockchain.beans;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Сущность Транзакция.
 * Описывает перевод средств между адресами внутри блока.
 */
public class Transaction extends BaseEntity {

    private String txHash;
    private Long blockNumber;
    private String fromAddress;
    private String toAddress;
    private BigDecimal value;
    private LocalDateTime timestamp;
    private Boolean status;

    public Transaction() {
        super();
    }

    public Transaction(String txHash, BigDecimal value) {
        super();
        this.txHash = txHash;
        this.value = value;
    }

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

    public String getTxHash() { return txHash; }
    public void setTxHash(String txHash) { this.txHash = txHash; }
    public Long getBlockNumber() { return blockNumber; }
    public void setBlockNumber(Long blockNumber) { this.blockNumber = blockNumber; }
    public String getFromAddress() { return fromAddress; }
    public void setFromAddress(String fromAddress) { this.fromAddress = fromAddress; }
    public String getToAddress() { return toAddress; }
    public void setToAddress(String toAddress) { this.toAddress = toAddress; }
    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public Boolean getStatus() { return status; }
    public void setStatus(Boolean status) { this.status = status; }

    @Override
    public String toString() {
        return "Transaction{hash='" + txHash + "', blockNumber=" + blockNumber
                + ", from='" + fromAddress + "', to='" + toAddress + "', value=" + value
                + ", timestamp=" + timestamp + ", status=" + status + '}';
    }
}
