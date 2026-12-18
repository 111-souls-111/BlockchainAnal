package ru.sfedu.blockchain.history;

import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.enums.Status;

import java.util.List;
import java.util.Optional;

/**
 * Интерфейс репозитория истории изменений.
 */
public interface IHistoryRepository extends AutoCloseable {

    /**
     * Инициализирует подключение к хранилищу истории изменений.
     */
    void init();

    /**
     * Сохраняет запись истории изменений.
     *
     * @param content запись истории изменений
     * @return сохранённая запись истории.
     */
    HistoryContent save(HistoryContent content);

    /**
     * Находит запись истории по идентификатору.
     *
     * @param id идентификатор записи истории
     * @return Optional с найденной записью или пустой Optional.
     */
    Optional<HistoryContent> findById(String id);

    /**
     * Находит записи истории по имени класса изменённого объекта.
     *
     * @param className имя класса объекта
     * @return список записей истории.
     */
    List<HistoryContent> findByClassName(String className);

    /**
     * Находит записи истории по автору изменения.
     *
     * @param actor имя автора изменения
     * @return список записей истории.
     */
    List<HistoryContent> findByActor(String actor);

    /**
     * Находит записи истории по статусу операции.
     *
     * @param status статус операции
     * @return список записей истории.
     */
    List<HistoryContent> findByStatus(Status status);

    /**
     * Возвращает все записи источника данных.
     *
     * @return список всех записей.
     */
    List<HistoryContent> findAll();

    /**
     * Удаляет запись истории по идентификатору.
     *
     * @param id идентификатор записи истории
     * @return true, если запись была найдена и удалена.
     */
    boolean deleteById(String id);

    /**
     * Возвращает общее количество записей.
     *
     * @return количество записей.
     */
    long count();

    /**
     * Освобождает выделенные ресурсы компонента (потоки, подключения, провайдеры).
     */
    @Override
    void close();
}
