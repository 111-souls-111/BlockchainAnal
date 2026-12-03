package ru.sfedu.blockchain.beans;

public class Block {
    private long blockNumber;
    private String blockHash;

    public Block(long blockNumber, String blockHash) {
        this.blockNumber = blockNumber;
        this.blockHash = blockHash;
    }

    public long getBlockNumber() { return blockNumber; }
    public void setBlockNumber(long blockNumber) { this.blockNumber = blockNumber; }
    public String getBlockHash() { return blockHash; }
    public void setBlockHash(String blockHash) { this.blockHash = blockHash; }

    @Override
    public String toString() {
        return "Block{number=" + blockNumber + ", hash='" + blockHash + "'}";
    }
}