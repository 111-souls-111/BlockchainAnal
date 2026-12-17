package ru.sfedu.blockchain.service;

public class IndexerSpeed {

    private final long blocksIndexed;
    private final long transactionsIndexed;
    private final long tokenTransfersIndexed;
    private final long elapsedMillis;
    private final double blocksPerSecond;
    private final long lastProcessedBlock;
    private final long chainHead;
    private final long blocksRemaining;
    private final long estimatedRemainingSeconds;

    public IndexerSpeed(long blocksIndexed,
                        long transactionsIndexed,
                        long tokenTransfersIndexed,
                        long elapsedMillis,
                        double blocksPerSecond,
                        long lastProcessedBlock,
                        long chainHead,
                        long blocksRemaining,
                        long estimatedRemainingSeconds) {
        if (blocksIndexed < 0 || transactionsIndexed < 0 || tokenTransfersIndexed < 0) {
            throw new IllegalArgumentException("Indexed counters cannot be negative");
        }
        if (elapsedMillis < 0) {
            throw new IllegalArgumentException("Elapsed time cannot be negative: " + elapsedMillis);
        }
        if (blocksPerSecond < 0 || Double.isNaN(blocksPerSecond) || Double.isInfinite(blocksPerSecond)) {
            throw new IllegalArgumentException("Blocks per second must be finite and non-negative");
        }
        if (chainHead < -1 || lastProcessedBlock < -1) {
            throw new IllegalArgumentException("Block heights cannot be less than -1");
        }
        if (blocksRemaining < 0) {
            throw new IllegalArgumentException("Remaining blocks cannot be negative: " + blocksRemaining);
        }
        if (estimatedRemainingSeconds < -1) {
            throw new IllegalArgumentException(
                    "Estimated remaining seconds cannot be less than -1: " + estimatedRemainingSeconds);
        }
        this.blocksIndexed = blocksIndexed;
        this.transactionsIndexed = transactionsIndexed;
        this.tokenTransfersIndexed = tokenTransfersIndexed;
        this.elapsedMillis = elapsedMillis;
        this.blocksPerSecond = blocksPerSecond;
        this.lastProcessedBlock = lastProcessedBlock;
        this.chainHead = chainHead;
        this.blocksRemaining = blocksRemaining;
        this.estimatedRemainingSeconds = estimatedRemainingSeconds;
    }

    public long getBlocksIndexed() {
        return blocksIndexed;
    }

    public long getTransactionsIndexed() {
        return transactionsIndexed;
    }

    public long getTokenTransfersIndexed() {
        return tokenTransfersIndexed;
    }

    public long getElapsedMillis() {
        return elapsedMillis;
    }

    public double getBlocksPerSecond() {
        return blocksPerSecond;
    }

    public long getLastProcessedBlock() {
        return lastProcessedBlock;
    }

    public long getChainHead() {
        return chainHead;
    }

    public long getBlocksRemaining() {
        return blocksRemaining;
    }

    public long getEstimatedRemainingSeconds() {
        return estimatedRemainingSeconds;
    }

    @Override
    public String toString() {
        return "IndexerSpeed{blocksIndexed=" + blocksIndexed
                + ", transactionsIndexed=" + transactionsIndexed
                + ", tokenTransfersIndexed=" + tokenTransfersIndexed
                + ", elapsedMillis=" + elapsedMillis
                + ", blocksPerSecond=" + blocksPerSecond
                + ", lastProcessedBlock=" + lastProcessedBlock
                + ", chainHead=" + chainHead
                + ", blocksRemaining=" + blocksRemaining
                + ", estimatedRemainingSeconds=" + estimatedRemainingSeconds + '}';
    }
}
