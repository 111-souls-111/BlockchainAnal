package ru.sfedu.blockchain.indexer;

public class IndexingResult {

    private final boolean success;
    private final String message;
    private final long fromBlock;
    private final long toBlock;
    private final long lastProcessedBlock;
    private final int blocksProcessed;
    private final int transactionsSaved;
    private final int logsSaved;
    private final int tokenTransfersSaved;
    private final int blocksRolledBack;
    private final int reorganizationsDetected;

    public IndexingResult(boolean success, String message, long fromBlock, long toBlock,
                          long lastProcessedBlock, int blocksProcessed, int transactionsSaved,
                          int logsSaved, int tokenTransfersSaved, int blocksRolledBack,
                          int reorganizationsDetected) {
        this.success = success;
        this.message = message == null ? "" : message;
        this.fromBlock = fromBlock;
        this.toBlock = toBlock;
        this.lastProcessedBlock = lastProcessedBlock;
        this.blocksProcessed = blocksProcessed;
        this.transactionsSaved = transactionsSaved;
        this.logsSaved = logsSaved;
        this.tokenTransfersSaved = tokenTransfersSaved;
        this.blocksRolledBack = blocksRolledBack;
        this.reorganizationsDetected = reorganizationsDetected;
    }

    public static IndexingResult empty(long fromBlock, long toBlock, long lastProcessedBlock,
                                       String message) {
        return new IndexingResult(true, message, fromBlock, toBlock, lastProcessedBlock,
                0, 0, 0, 0, 0, 0);
    }

    public static IndexingResult failure(long fromBlock, long toBlock, long lastProcessedBlock,
                                         String message) {
        return new IndexingResult(false, message, fromBlock, toBlock, lastProcessedBlock,
                0, 0, 0, 0, 0, 0);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public long getFromBlock() {
        return fromBlock;
    }

    public long getToBlock() {
        return toBlock;
    }

    public long getLastProcessedBlock() {
        return lastProcessedBlock;
    }

    public int getBlocksProcessed() {
        return blocksProcessed;
    }

    public int getTransactionsSaved() {
        return transactionsSaved;
    }

    public int getLogsSaved() {
        return logsSaved;
    }

    public int getTokenTransfersSaved() {
        return tokenTransfersSaved;
    }

    public int getBlocksRolledBack() {
        return blocksRolledBack;
    }

    public int getReorganizationsDetected() {
        return reorganizationsDetected;
    }

    @Override
    public String toString() {
        return "IndexingResult{success=" + success + ", message='" + message + '\''
                + ", fromBlock=" + fromBlock + ", toBlock=" + toBlock
                + ", lastProcessedBlock=" + lastProcessedBlock
                + ", blocksProcessed=" + blocksProcessed
                + ", transactionsSaved=" + transactionsSaved
                + ", logsSaved=" + logsSaved
                + ", tokenTransfersSaved=" + tokenTransfersSaved
                + ", blocksRolledBack=" + blocksRolledBack
                + ", reorganizationsDetected=" + reorganizationsDetected + '}';
    }
}
