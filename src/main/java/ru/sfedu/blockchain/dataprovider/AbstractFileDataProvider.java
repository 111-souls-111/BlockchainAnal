package ru.sfedu.blockchain.dataprovider;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.BaseEntity;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Базовый файловый провайдер данных с CRUD-операциями.
 */
public abstract class AbstractFileDataProvider<T extends BaseEntity> implements IDataProvider<T> {

    private static final Logger log = Logger.getLogger(AbstractFileDataProvider.class);

    protected final Class<T> entityClass;
    protected final Path file;

    /**
     * Создаёт экземпляр класса AbstractFileDataProvider с заданными значениями полей.
     *
     * @param entityClass класс сущности
     * @param file путь к файлу источника данных
     */
    protected AbstractFileDataProvider(Class<T> entityClass, Path file) {
        if (entityClass == null) {
            log.error("AbstractFileDataProvider[1]: error - entity class cannot be null.");
            throw new IllegalArgumentException("Entity class cannot be null");
        }
        if (file == null) {
            log.error("AbstractFileDataProvider[2]: error - file path cannot be null.");
            throw new IllegalArgumentException("File path cannot be null");
        }
        this.entityClass = entityClass;
        this.file = file;
    }

    /**
     * Читает все записи из файла источника данных.
     *
     * @return список записей файла.
     */
    protected abstract List<T> readAll();

    /**
     * Полностью перезаписывает файл источника данных указанными записями.
     *
     * @param records список записей для сохранения
     */
    protected abstract void writeAll(List<T> records);

    /**
     * Инициализирует источник данных: готовит каталог, файл или структуру таблицы.
     */
    @Override
    public void initDataSource() {
        log.debug("initDataSource[1]: initializing " + file);
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (!Files.exists(file)) {
                writeAll(new ArrayList<>());
                log.debug("initDataSource[2]: created empty data source " + file);
            }
        } catch (IOException ex) {
            log.error("initDataSource[3]: error - cannot initialize data source " + file, ex);
            throw new DataProviderException("Cannot initialize data source: " + file, ex);
        }
    }

    /**
     * Сохраняет запись в источнике данных: обновляет существующую или создаёт новую.
     *
     * @param record сохраняемая запись
     * @return сохранённая запись с присвоенным идентификатором.
     */
    @Override
    public synchronized T saveRecord(T record) {
        log.debug("saveRecord[1]: saving record: " + record);
        if (record == null) {
            log.error("saveRecord[2]: error - record cannot be null.");
            throw new IllegalArgumentException("Record cannot be null");
        }

        Long originalId = record.getId();
        List<T> records = readAll();
        if (originalId == null) {
            record.setId(nextId(records));
            log.debug("saveRecord[3]: generated id=" + record.getId());
        }

        boolean updated = false;
        for (int i = 0; i < records.size(); i++) {
            if (Objects.equals(records.get(i).getId(), record.getId())) {
                records.set(i, record);
                updated = true;
                break;
            }
        }
        if (!updated) {
            records.add(record);
        }

        try {
            writeAll(records);
        } catch (RuntimeException ex) {
            record.setId(originalId);
            throw ex;
        }
        log.debug("saveRecord[4]: saved. Total records = " + records.size() + ", updated=" + updated);
        return record;
    }

    /**
     * Удаляет запись из источника данных.
     *
     * @param record удаляемая запись
     * @return true, если запись была найдена и удалена.
     */
    @Override
    public synchronized boolean deleteRecord(T record) {
        log.debug("deleteRecord[1]: deleting record: " + record);
        if (record == null) {
            log.error("deleteRecord[2]: error - record cannot be null.");
            throw new IllegalArgumentException("Record cannot be null");
        }
        if (record.getId() == null) {
            log.debug("deleteRecord[3]: record has no id, nothing to delete.");
            return false;
        }

        List<T> records = readAll();
        boolean removed = records.removeIf(item -> Objects.equals(item.getId(), record.getId()));
        if (removed) {
            writeAll(records);
        }
        log.debug("deleteRecord[4]: removed=" + removed + ", total records = " + records.size());
        return removed;
    }

    /**
     * Находит запись по идентификатору.
     *
     * @param id идентификатор записи
     * @return Optional с найденной записью или пустой Optional, если запись не найдена.
     */
    @Override
    public Optional<T> getRecordById(long id) {
        log.debug("getRecordById[1]: searching id=" + id);
        Optional<T> result = readAll().stream()
                .filter(item -> item.getId() != null && item.getId() == id)
                .findFirst();
        log.debug("getRecordById[2]: found=" + result.isPresent());
        return result;
    }

    /**
     * Возвращает все записи источника данных.
     *
     * @return список всех записей.
     */
    @Override
    public List<T> findAll() {
        List<T> records = readAll();
        log.debug("findAll[1]: records = " + records.size() + ", source = " + file);
        return records;
    }

    /**
     * Освобождает выделенные ресурсы компонента (потоки, подключения, провайдеры).
     */
    @Override
    public void close() {
        log.debug("close[1]: data source " + file + " is closed.");
    }

    /**
     * Создаёт временный файл в каталоге источника данных для атомарной замены содержимого.
     *
     * @return путь к созданному временному файлу.
     * @throws IOException при ошибке создания файла или каталога
     */
    protected Path createTempFile() throws IOException {
        Path absolute = file.toAbsolutePath();
        Path parent = absolute.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String prefix = absolute.getFileName() != null ? absolute.getFileName().toString() : "data";
        if (prefix.length() < 3) {
            prefix = prefix + "_tmp";
        }
        return Files.createTempFile(parent, prefix, ".tmp");
    }

    /**
     * Заменяет файл источника данных подготовленным временным файлом.
     *
     * @param tempFile временный файл с полностью записанным содержимым
     * @throws IOException при ошибке перемещения файла
     */
    protected void replaceFile(Path tempFile) throws IOException {
        try {
            Files.move(tempFile, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            log.debug("replaceFile[1]: atomic move is not supported, using regular replace", ex);
            Files.move(tempFile, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Удаляет временный файл, если он остался после ошибки записи.
     *
     * @param tempFile временный файл или null
     */
    protected void deleteTempFileQuietly(Path tempFile) {
        if (tempFile == null) {
            return;
        }
        try {
            Files.deleteIfExists(tempFile);
        } catch (IOException ex) {
            log.warn("deleteTempFileQuietly[1]: error - cannot delete temporary file "
                    + tempFile, ex);
        }
    }

    /**
     * Вычисляет следующий свободный идентификатор для списка записей.
     *
     * @param records текущие записи файла
     * @return следующий идентификатор (максимальный существующий плюс единица).
     */
    protected long nextId(List<T> records) {
        return records.stream()
                .map(BaseEntity::getId)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .max()
                .orElse(0L) + 1;
    }
}
