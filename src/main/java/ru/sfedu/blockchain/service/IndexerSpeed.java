package ru.sfedu.blockchain.service;

/**
 * Метрики скорости индексации и оценка оставшегося времени.
 */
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

    /**
     * Создаёт экземпляр класса IndexerSpeed с заданными значениями полей.
     *
     * @param blocksIndexed количество проиндексированных блоков
     * @param transactionsIndexed количество проиндексированных транзакций
     * @param tokenTransfersIndexed количество проиндексированных переводов токенов
     * @param elapsedMillis длительность анализируемого периода в миллисекундах
     * @param blocksPerSecond скорость индексации блоков в секунду
     * @param lastProcessedBlock номер последнего обработанного блока
     * @param chainHead номер последнего блока в сети
     * @param blocksRemaining количество оставшихся блоков
     * @param estimatedRemainingSeconds оценка оставшегося времени в секундах
     */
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

    /**
     * Возвращает количество проиндексированных блоков.
     *
     * @return Количество проиндексированных блоков.
     */
    public long getBlocksIndexed() {
        return blocksIndexed;
    }

    /**
     * Возвращает количество проиндексированных транзакций.
     *
     * @return Количество проиндексированных транзакций.
     */
    public long getTransactionsIndexed() {
        return transactionsIndexed;
    }

    /**
     * Возвращает количество проиндексированных переводов токенов.
     *
     * @return Количество проиндексированных переводов токенов.
     */
    public long getTokenTransfersIndexed() {
        return tokenTransfersIndexed;
    }

    /**
     * Возвращает длительность анализируемого периода в миллисекундах.
     *
     * @return Длительность анализируемого периода в миллисекундах.
     */
    public long getElapsedMillis() {
        return elapsedMillis;
    }

    /**
     * Возвращает скорость индексации блоков в секунду.
     *
     * @return Скорость индексации блоков в секунду.
     */
    public double getBlocksPerSecond() {
        return blocksPerSecond;
    }

    /**
     * Возвращает номер последнего обработанного блока.
     *
     * @return Номер последнего обработанного блока.
     */
    public long getLastProcessedBlock() {
        return lastProcessedBlock;
    }

    /**
     * Возвращает номер последнего блока в сети.
     *
     * @return Номер последнего блока в сети.
     */
    public long getChainHead() {
        return chainHead;
    }

    /**
     * Возвращает количество оставшихся блоков.
     *
     * @return Количество оставшихся блоков.
     */
    public long getBlocksRemaining() {
        return blocksRemaining;
    }

    /**
     * Возвращает оценка оставшегося времени в секундах.
     *
     * @return Оценка оставшегося времени в секундах.
     */
    public long getEstimatedRemainingSeconds() {
        return estimatedRemainingSeconds;
    }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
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
