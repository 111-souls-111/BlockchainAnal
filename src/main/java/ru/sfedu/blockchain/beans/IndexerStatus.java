package ru.sfedu.blockchain.beans;

import ru.sfedu.blockchain.beans.enums.IndexerState;

/**
 * Сущность Состояние индексатора.
 * Хранит информацию о последнем обработанном блоке и текущем состоянии.
 */
public class IndexerStatus {

    private Long lastProcessedBlock;
    private IndexerState status;

    public IndexerStatus() {
    }

    public IndexerStatus(Long lastProcessedBlock, IndexerState status) {
        this.lastProcessedBlock = lastProcessedBlock;
        this.status = status;
    }

    public Long getLastProcessedBlock() { return lastProcessedBlock; }
    public void setLastProcessedBlock(Long lastProcessedBlock) { this.lastProcessedBlock = lastProcessedBlock; }
    public IndexerState getStatus() { return status; }
    public void setStatus(IndexerState status) { this.status = status; }

    @Override
    public String toString() {
        return "IndexerStatus{lastProcessedBlock=" + lastProcessedBlock + ", status=" + status + '}';
    }
}
