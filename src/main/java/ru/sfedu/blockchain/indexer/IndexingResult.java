package ru.sfedu.blockchain.indexer;

/**
 * Результат синхронизации диапазона блоков.
 */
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

    /**
     * Создаёт экземпляр класса IndexingResult с заданными значениями полей.
     *
     * @param success признак успешного завершения синхронизации
     * @param message сообщение о результате синхронизации
     * @param fromBlock начальный номер диапазона
     * @param toBlock конечный номер диапазона
     * @param lastProcessedBlock номер последнего обработанного блока
     * @param blocksProcessed количество обработанных блоков
     * @param transactionsSaved количество сохранённых транзакций
     * @param logsSaved количество сохранённых логов
     * @param tokenTransfersSaved количество сохранённых переводов токенов
     * @param blocksRolledBack количество откатанных блоков
     * @param reorganizationsDetected количество обнаруженных реорганизаций
     */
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

    /**
     * Создаёт пустой успешный результат синхронизации, когда диапазон не содержит блоков.
     *
     * @param fromBlock начальный номер диапазона
     * @param toBlock конечный номер диапазона
     * @param lastProcessedBlock номер последнего обработанного блока
     * @param message поясняющее сообщение
     * @return результат синхронизации.
     */
    public static IndexingResult empty(long fromBlock, long toBlock, long lastProcessedBlock,
                                       String message) {
        return new IndexingResult(true, message, fromBlock, toBlock, lastProcessedBlock,
                0, 0, 0, 0, 0, 0);
    }

    /**
     * Создаёт результат неуспешной синхронизации.
     *
     * @param fromBlock начальный номер диапазона
     * @param toBlock конечный номер диапазона
     * @param lastProcessedBlock номер последнего обработанного блока
     * @param message описание ошибки
     * @return результат синхронизации с признаком ошибки.
     */
    public static IndexingResult failure(long fromBlock, long toBlock, long lastProcessedBlock,
                                         String message) {
        return new IndexingResult(false, message, fromBlock, toBlock, lastProcessedBlock,
                0, 0, 0, 0, 0, 0);
    }

    /**
     * Проверяет признак успешного завершения синхронизации.
     *
     * @return true, если признак успешного завершения синхронизации.
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * Возвращает сообщение о результате синхронизации.
     *
     * @return Сообщение о результате синхронизации.
     */
    public String getMessage() {
        return message;
    }

    /**
     * Возвращает начальный номер диапазона.
     *
     * @return Начальный номер диапазона.
     */
    public long getFromBlock() {
        return fromBlock;
    }

    /**
     * Возвращает конечный номер диапазона.
     *
     * @return Конечный номер диапазона.
     */
    public long getToBlock() {
        return toBlock;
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
     * Возвращает количество обработанных блоков.
     *
     * @return Количество обработанных блоков.
     */
    public int getBlocksProcessed() {
        return blocksProcessed;
    }

    /**
     * Возвращает количество сохранённых транзакций.
     *
     * @return Количество сохранённых транзакций.
     */
    public int getTransactionsSaved() {
        return transactionsSaved;
    }

    /**
     * Возвращает количество сохранённых логов.
     *
     * @return Количество сохранённых логов.
     */
    public int getLogsSaved() {
        return logsSaved;
    }

    /**
     * Возвращает количество сохранённых переводов токенов.
     *
     * @return Количество сохранённых переводов токенов.
     */
    public int getTokenTransfersSaved() {
        return tokenTransfersSaved;
    }

    /**
     * Возвращает количество откатанных блоков.
     *
     * @return Количество откатанных блоков.
     */
    public int getBlocksRolledBack() {
        return blocksRolledBack;
    }

    /**
     * Возвращает количество обнаруженных реорганизаций.
     *
     * @return Количество обнаруженных реорганизаций.
     */
    public int getReorganizationsDetected() {
        return reorganizationsDetected;
    }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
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
