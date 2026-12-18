package ru.sfedu.blockchain.service;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Диапазон времени.
 */
public class TimeRange {

    private final LocalDateTime from;
    private final LocalDateTime to;

    /**
     * Создаёт экземпляр класса TimeRange с заданными значениями полей.
     *
     * @param from начало диапазона
     * @param to конец диапазона
     */
    public TimeRange(LocalDateTime from, LocalDateTime to) {
        if (from == null) {
            throw new IllegalArgumentException("Time range start cannot be null");
        }
        if (to == null) {
            throw new IllegalArgumentException("Time range end cannot be null");
        }
        if (!from.isBefore(to)) {
            throw new IllegalArgumentException(
                    "Time range start must be before end: " + from + " >= " + to);
        }
        this.from = from;
        this.to = to;
    }

    /**
     * Возвращает начало диапазона.
     *
     * @return Начало диапазона.
     */
    public LocalDateTime getFrom() {
        return from;
    }

    /**
     * Возвращает конец диапазона.
     *
     * @return Конец диапазона.
     */
    public LocalDateTime getTo() {
        return to;
    }

    /**
     * Проверяет, входит ли момент времени в диапазон включительно.
     *
     * @param moment проверяемый момент времени
     * @return true, если момент находится внутри диапазона.
     */
    public boolean contains(LocalDateTime moment) {
        if (moment == null) {
            return false;
        }
        return !moment.isBefore(from) && !moment.isAfter(to);
    }

    /**
     * Вычисляет длительность диапазона в миллисекундах.
     *
     * @return длительность диапазона в миллисекундах.
     */
    public long durationMillis() {
        return java.time.Duration.between(from, to).toMillis();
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
        if (!(object instanceof TimeRange)) {
            return false;
        }
        TimeRange that = (TimeRange) object;
        return Objects.equals(from, that.from) && Objects.equals(to, that.to);
    }

    /**
     * Возвращает хэш-код объекта.
     *
     * @return хэш-код на основе полей объекта.
     */
    @Override
    public int hashCode() {
        return Objects.hash(from, to);
    }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "TimeRange{from=" + from + ", to=" + to + '}';
    }
}
