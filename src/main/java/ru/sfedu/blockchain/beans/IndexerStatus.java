package ru.sfedu.blockchain.beans;

import ru.sfedu.blockchain.beans.enums.IndexerState;

/**
 * Состояние индексатора: последний обработанный блок и статус.
 */
public class IndexerStatus extends BaseEntity {

    private Long lastProcessedBlock;
    private IndexerState status;

    /**
     * Создаёт пустой экземпляр класса IndexerStatus.
     */
    public IndexerStatus() {
    }

    /**
     * Создаёт экземпляр класса IndexerStatus с заданными значениями полей.
     *
     * @param lastProcessedBlock номер последнего обработанного блока
     * @param status состояние индексатора
     */
    public IndexerStatus(Long lastProcessedBlock, IndexerState status) {
        this.lastProcessedBlock = lastProcessedBlock;
        this.status = status;
    }

    /**
     * Возвращает номер последнего обработанного блока.
     *
     * @return Номер последнего обработанного блока.
     */
    public Long getLastProcessedBlock() { return lastProcessedBlock; }
    /**
     * Задаёт номер последнего обработанного блока.
     *
     * @param lastProcessedBlock номер последнего обработанного блока
     */
    public void setLastProcessedBlock(Long lastProcessedBlock) { this.lastProcessedBlock = lastProcessedBlock; }
    /**
     * Возвращает состояние индексатора.
     *
     * @return Состояние индексатора.
     */
    public IndexerState getStatus() { return status; }
    /**
     * Задаёт состояние индексатора.
     *
     * @param status состояние индексатора
     */
    public void setStatus(IndexerState status) { this.status = status; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "IndexerStatus{lastProcessedBlock=" + lastProcessedBlock + ", status=" + status + '}';
    }
}
