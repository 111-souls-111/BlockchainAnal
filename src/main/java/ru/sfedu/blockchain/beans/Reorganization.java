package ru.sfedu.blockchain.beans;

/**
 * Сущность Реорганизация.
 * Фиксирует замену блока при реорганизации цепочки.
 */
public class Reorganization {

    private Long blockNumber;
    private String oldHash;
    private String newHash;

    public Reorganization() {
    }

    public Reorganization(Long blockNumber, String oldHash, String newHash) {
        this.blockNumber = blockNumber;
        this.oldHash = oldHash;
        this.newHash = newHash;
    }

    public Long getBlockNumber() { return blockNumber; }
    public void setBlockNumber(Long blockNumber) { this.blockNumber = blockNumber; }
    public String getOldHash() { return oldHash; }
    public void setOldHash(String oldHash) { this.oldHash = oldHash; }
    public String getNewHash() { return newHash; }
    public void setNewHash(String newHash) { this.newHash = newHash; }

    @Override
    public String toString() {
        return "Reorganization{blockNumber=" + blockNumber
                + ", oldHash='" + oldHash + "', newHash='" + newHash + "'}";
    }
}
