package ru.sfedu.blockchain.beans;

import java.time.LocalDateTime;

/**
 * Сущность блока Ethereum.
 */
public class Block extends BaseEntity {

    private Long blockNumber;
    private String blockHash;
    private String parentHash;
    private LocalDateTime timestamp;
    private Integer txCount;

    /**
     * Создаёт пустой экземпляр класса Block.
     */
    public Block() {
        super();
    }

    /**
     * Создаёт экземпляр класса Block с заданными значениями полей.
     *
     * @param blockNumber номер блока
     * @param blockHash хэш блока
     */
    public Block(Long blockNumber, String blockHash) {
        super();
        this.blockNumber = blockNumber;
        this.blockHash = blockHash;
    }

    /**
     * Создаёт экземпляр класса Block с заданными значениями полей.
     *
     * @param blockNumber номер блока
     * @param blockHash хэш блока
     * @param parentHash хэш родительского блока
     * @param timestamp временная метка блока
     * @param txCount количество транзакций в блоке
     */
    public Block(Long blockNumber, String blockHash, String parentHash,
                 LocalDateTime timestamp, Integer txCount) {
        super();
        this.blockNumber = blockNumber;
        this.blockHash = blockHash;
        this.parentHash = parentHash;
        this.timestamp = timestamp;
        this.txCount = txCount;
    }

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
     * Возвращает хэш блока.
     *
     * @return Хэш блока.
     */
    public String getBlockHash() { return blockHash; }
    /**
     * Задаёт хэш блока.
     *
     * @param blockHash хэш блока
     */
    public void setBlockHash(String blockHash) { this.blockHash = blockHash; }
    /**
     * Возвращает хэш родительского блока.
     *
     * @return Хэш родительского блока.
     */
    public String getParentHash() { return parentHash; }
    /**
     * Задаёт хэш родительского блока.
     *
     * @param parentHash хэш родительского блока
     */
    public void setParentHash(String parentHash) { this.parentHash = parentHash; }
    /**
     * Возвращает временная метка блока.
     *
     * @return Временная метка блока.
     */
    public LocalDateTime getTimestamp() { return timestamp; }
    /**
     * Задаёт временная метка блока.
     *
     * @param timestamp временная метка блока
     */
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    /**
     * Возвращает количество транзакций в блоке.
     *
     * @return Количество транзакций в блоке.
     */
    public Integer getTxCount() { return txCount; }
    /**
     * Задаёт количество транзакций в блоке.
     *
     * @param txCount количество транзакций в блоке
     */
    public void setTxCount(Integer txCount) { this.txCount = txCount; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "Block{number=" + blockNumber + ", hash='" + blockHash
                + "', parentHash='" + parentHash + "', timestamp=" + timestamp
                + ", txCount=" + txCount + '}';
    }
}
