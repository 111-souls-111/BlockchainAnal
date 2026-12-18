package ru.sfedu.blockchain.beans;

/**
 * Сущность реорганизации цепи: откат осиротевшего блока.
 */
public class Reorganization extends BaseEntity {

    private Long blockNumber;
    private String oldHash;
    private String newHash;

    /**
     * Создаёт пустой экземпляр класса Reorganization.
     */
    public Reorganization() {
    }

    /**
     * Создаёт экземпляр класса Reorganization с заданными значениями полей.
     *
     * @param blockNumber номер блока, подвергшегося реорганизации
     * @param oldHash хэш осиротевшего блока
     * @param newHash хэш канонического блока
     */
    public Reorganization(Long blockNumber, String oldHash, String newHash) {
        this.blockNumber = blockNumber;
        this.oldHash = oldHash;
        this.newHash = newHash;
    }

    /**
     * Возвращает номер блока, подвергшегося реорганизации.
     *
     * @return Номер блока, подвергшегося реорганизации.
     */
    public Long getBlockNumber() { return blockNumber; }
    /**
     * Задаёт номер блока, подвергшегося реорганизации.
     *
     * @param blockNumber номер блока, подвергшегося реорганизации
     */
    public void setBlockNumber(Long blockNumber) { this.blockNumber = blockNumber; }
    /**
     * Возвращает хэш осиротевшего блока.
     *
     * @return Хэш осиротевшего блока.
     */
    public String getOldHash() { return oldHash; }
    /**
     * Задаёт хэш осиротевшего блока.
     *
     * @param oldHash хэш осиротевшего блока
     */
    public void setOldHash(String oldHash) { this.oldHash = oldHash; }
    /**
     * Возвращает хэш канонического блока.
     *
     * @return Хэш канонического блока.
     */
    public String getNewHash() { return newHash; }
    /**
     * Задаёт хэш канонического блока.
     *
     * @param newHash хэш канонического блока
     */
    public void setNewHash(String newHash) { this.newHash = newHash; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "Reorganization{blockNumber=" + blockNumber
                + ", oldHash='" + oldHash + "', newHash='" + newHash + "'}";
    }
}
