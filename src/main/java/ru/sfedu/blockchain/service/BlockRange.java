package ru.sfedu.blockchain.service;

import java.util.Objects;

/**
 * Диапазон номеров блоков.
 */
public class BlockRange {

    private final long fromBlock;
    private final long toBlock;

    /**
     * Создаёт экземпляр класса BlockRange с заданными значениями полей.
     *
     * @param fromBlock начальный номер диапазона
     * @param toBlock конечный номер диапазона
     */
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
     * Возвращает количество блоков в диапазоне.
     *
     * @return количество блоков (0 для пустого диапазона).
     */
    public long size() {
        return toBlock - fromBlock + 1;
    }

    /**
     * Проверяет, входит ли номер блока в диапазон.
     *
     * @param blockNumber проверяемый номер блока
     * @return true, если номер входит в диапазон включительно.
     */
    public boolean contains(long blockNumber) {
        return blockNumber >= fromBlock && blockNumber <= toBlock;
    }

    /**
     * Сравнивает объект с другим объектом.
     *
     * @param object объект
     * @return true, если объекты эквивалентны.
     */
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

    /**
     * Возвращает хэш-код объекта.
     *
     * @return хэш-код на основе полей объекта.
     */
    @Override
    public int hashCode() {
        return Objects.hash(fromBlock, toBlock);
    }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "BlockRange{fromBlock=" + fromBlock + ", toBlock=" + toBlock + '}';
    }
}
