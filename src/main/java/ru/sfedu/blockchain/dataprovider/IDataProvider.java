package ru.sfedu.blockchain.dataprovider;

import ru.sfedu.blockchain.beans.BaseEntity;

import java.util.List;
import java.util.Optional;

/**
 * Интерфейс CRUD-операций над сущностями в источнике данных.
 */
public interface IDataProvider<T extends BaseEntity> extends AutoCloseable {

    /**
     * Инициализирует источник данных: готовит каталог, файл или структуру таблицы.
     */
    void initDataSource();

    /**
     * Сохраняет запись в источнике данных: обновляет существующую или создаёт новую.
     *
     * @param record сохраняемая запись
     * @return сохранённая запись с присвоенным идентификатором.
     */
    T saveRecord(T record);

    /**
     * Удаляет запись из источника данных.
     *
     * @param record удаляемая запись
     * @return true, если запись была найдена и удалена.
     */
    boolean deleteRecord(T record);

    /**
     * Находит запись по идентификатору.
     *
     * @param id идентификатор записи
     * @return Optional с найденной записью или пустой Optional, если запись не найдена.
     */
    Optional<T> getRecordById(long id);

    /**
     * Возвращает все записи источника данных.
     *
     * @return список всех записей.
     */
    List<T> findAll();

    /**
     * Освобождает выделенные ресурсы компонента (потоки, подключения, провайдеры).
     */
    @Override
    void close();
}
