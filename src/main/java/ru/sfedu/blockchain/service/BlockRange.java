package ru.sfedu.blockchain.service;

import java.util.Objects;

public class BlockRange {

    private final long fromBlock;
    private final long toBlock;

    public BlockRange(long fromBlock, long toBlock) {
        if (fromBlock < 0) {
            throw new IllegalArgumentException("From block cannot be negative: " + fromBlock);
        }
        if (toBlock < 0) {
            throw new IllegalArgumentException("To block cannot be negative: " + toBlock);
        }
        if (fromBlock > toBlock) {
            throw new IllegalArgumentException(
                    "From block cannot be greater than to block: " + fromBlock + " > " + toBlock);
        }
        this.fromBlock = fromBlock;
        this.toBlock = toBlock;
    }

    public long getFromBlock() {
        return fromBlock;
    }

    public long getToBlock() {
        return toBlock;
    }

    public long size() {
        return toBlock - fromBlock + 1;
    }

    public boolean contains(long blockNumber) {
        return blockNumber >= fromBlock && blockNumber <= toBlock;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof BlockRange)) {
            return false;
        }
        BlockRange that = (BlockRange) object;
        return fromBlock == that.fromBlock && toBlock == that.toBlock;
    }

    @Override
    public int hashCode() {
        return Objects.hash(fromBlock, toBlock);
    }

    @Override
    public String toString() {
        return "BlockRange{fromBlock=" + fromBlock + ", toBlock=" + toBlock + '}';
    }
}
