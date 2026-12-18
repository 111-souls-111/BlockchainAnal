package ru.sfedu.blockchain.db;

import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.dataprovider.IDataProvider;

import java.util.List;
import java.util.Optional;

/**
 * Расширенный интерфейс провайдера с запросами к базе данных.
 */
public interface IQueryProvider<T extends BaseEntity> extends IDataProvider<T> {

    /**
     * Находит все записи, у которых значение столбца равно заданному.
     *
     * @param column имя столбца или поля сущности
     * @param value искомое значение
     * @return список найденных записей.
     */
    List<T> findBy(String column, Object value);

    /**
     * Находит первую запись, у которой значение столбца равно заданному.
     *
     * @param column имя столбца или поля сущности
     * @param value искомое значение
     * @return Optional с найденной записью или пустой Optional.
     */
    Optional<T> findOneBy(String column, Object value);

    /**
     * Находит записи со значением столбца в заданном диапазоне включительно.
     *
     * @param column имя столбца или поля сущности
     * @param fromInclusive нижняя граница диапазона включительно
     * @param toInclusive верхняя граница диапазона включительно
     * @return список записей в диапазоне.
     */
    List<T> findBetween(String column, Object fromInclusive, Object toInclusive);

    /**
     * Проверяет наличие записи с заданным значением столбца.
     *
     * @param column имя столбца или поля сущности
     * @param value проверяемое значение
     * @return true, если хотя бы одна подходящая запись найдена.
     */
    boolean existsBy(String column, Object value);

    /**
     * Возвращает общее количество записей.
     *
     * @return количество записей.
     */
    long count();

    /**
     * Возвращает количество записей с заданным значением столбца.
     *
     * @param column имя столбца или поля сущности
     * @param value значение для подсчёта
     * @return количество подходящих записей.
     */
    long count(String column, Object value);

    /**
     * Возвращает максимальное значение указанного столбца.
     *
     * @param column имя столбца или поля сущности
     * @return Optional с максимальным значением или пустой Optional, если записей нет.
     */
    Optional<Object> max(String column);
}
