package ru.sfedu.blockchain.beans;

import java.time.LocalDateTime;

/**
 * Сущность Блок.
 * Описывает блок блокчейна.
 */
public class Block extends BaseEntity {

    private Long blockNumber;
    private String blockHash;
    private String parentHash;
    private LocalDateTime timestamp;
    private Integer txCount;

    public Block() {
        super();
    }

    public Block(Long blockNumber, String blockHash) {
        super();
        this.blockNumber = blockNumber;
        this.blockHash = blockHash;
    }

    public Block(Long blockNumber, String blockHash, String parentHash,
                 LocalDateTime timestamp, Integer txCount) {
        super();
        this.blockNumber = blockNumber;
        this.blockHash = blockHash;
        this.parentHash = parentHash;
        this.timestamp = timestamp;
        this.txCount = txCount;
    }

    public Long getBlockNumber() { return blockNumber; }
    public void setBlockNumber(Long blockNumber) { this.blockNumber = blockNumber; }
    public String getBlockHash() { return blockHash; }
    public void setBlockHash(String blockHash) { this.blockHash = blockHash; }
    public String getParentHash() { return parentHash; }
    public void setParentHash(String parentHash) { this.parentHash = parentHash; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public Integer getTxCount() { return txCount; }
    public void setTxCount(Integer txCount) { this.txCount = txCount; }

    @Override
    public String toString() {
        return "Block{number=" + blockNumber + ", hash='" + blockHash
                + "', parentHash='" + parentHash + "', timestamp=" + timestamp
                + ", txCount=" + txCount + '}';
    }
}
