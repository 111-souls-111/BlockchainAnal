package ru.sfedu.blockchain.dataprovider;

import com.opencsv.CSVReaderHeaderAware;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvValidationException;
import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.BaseEntity;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.IOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Файловый провайдер данных в формате CSV.
 */
public class CsvDataProvider<T extends BaseEntity> extends AbstractFileDataProvider<T> {

    private static final Logger log = Logger.getLogger(CsvDataProvider.class);

    private final Map<String, PropertyDescriptor> properties;
    private final List<String> columns;

    /**
     * Создаёт экземпляр класса CsvDataProvider с заданными значениями полей.
     *
     * @param entityClass класс сущности
     * @param file путь к файлу источника данных
     */
    public CsvDataProvider(Class<T> entityClass, Path file) {
        super(entityClass, file);
        this.properties = loadProperties(entityClass);
        this.columns = new ArrayList<>(properties.keySet());
        log.debug("CsvDataProvider[1]: created for " + entityClass.getSimpleName() + ", columns=" + columns);
    }

    private Map<String, PropertyDescriptor> loadProperties(Class<T> entityClass) {
        try {
            Map<String, PropertyDescriptor> result = new TreeMap<>();
            for (PropertyDescriptor descriptor : Introspector.getBeanInfo(entityClass).getPropertyDescriptors()) {
                if (!"class".equals(descriptor.getName())
                        && descriptor.getReadMethod() != null
                        && descriptor.getWriteMethod() != null) {
                    result.put(descriptor.getName(), descriptor);
                }
            }
            return result;
        } catch (IntrospectionException ex) {
            log.error("CsvDataProvider[2]: error - cannot read properties of "
                    + entityClass.getSimpleName(), ex);
            throw new DataProviderException("Cannot read properties of " + entityClass.getSimpleName(), ex);
        }
    }

    /**
     * Инициализирует источник данных: готовит каталог, файл или структуру таблицы.
     */
    @Override
    public synchronized void initDataSource() {
        super.initDataSource();
        log.debug("CsvDataProvider[3]: data source ready: " + file);
    }

    /**
     * Читает все записи из файла источника данных.
     *
     * @return список записей файла.
     */
    @Override
    protected List<T> readAll() {
        if (!Files.exists(file)) {
            log.debug("CsvDataProvider[4]: file does not exist, returning empty list.");
            return new ArrayList<>();
        }
        try {
            if (Files.size(file) == 0) {
                log.debug("CsvDataProvider[5]: file is empty, returning empty list.");
                return new ArrayList<>();
            }
            List<T> records = new ArrayList<>();
            try (CSVReaderHeaderAware reader = new CSVReaderHeaderAware(
                    Files.newBufferedReader(file, StandardCharsets.UTF_8))) {
                Map<String, String> row;
                while ((row = reader.readMap()) != null) {
                    records.add(toEntity(row));
                }
            }
            log.debug("CsvDataProvider[6]: read records = " + records.size());
            return records;
        } catch (IOException | CsvValidationException | ReflectiveOperationException ex) {
            log.error("CsvDataProvider[7]: error reading " + file, ex);
            throw new DataProviderException("Cannot read CSV data source: " + file, ex);
        }
    }

    /**
     * Полностью перезаписывает файл источника данных указанными записями.
     *
     * @param records список записей для сохранения
     */
    @Override
    protected void writeAll(List<T> records) {
        Path tempFile = null;
        try {
            tempFile = createTempFile();
            try (Writer writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8);
                 CSVWriter csvWriter = new CSVWriter(writer)) {
                csvWriter.writeNext(columns.toArray(new String[0]));
                for (T record : records) {
                    csvWriter.writeNext(toRow(record));
                }
            }
            replaceFile(tempFile);
            tempFile = null;
        } catch (IOException | ReflectiveOperationException | RuntimeException ex) {
            log.error("CsvDataProvider[8]: error writing " + file, ex);
            throw new DataProviderException("Cannot write CSV data source: " + file, ex);
        } finally {
            deleteTempFileQuietly(tempFile);
        }
        log.debug("CsvDataProvider[9]: wrote records = " + records.size());
    }

    private String[] toRow(T record) throws ReflectiveOperationException {
        String[] values = new String[columns.size()];
        for (int i = 0; i < columns.size(); i++) {
            Object value = properties.get(columns.get(i)).getReadMethod().invoke(record);
            values[i] = formatValue(value);
        }
        return values;
    }

    private T toEntity(Map<String, String> row) throws ReflectiveOperationException {
        T record = entityClass.getDeclaredConstructor().newInstance();
        for (String column : columns) {
            PropertyDescriptor descriptor = properties.get(column);
            Optional<Object> value = convertValue(row.get(column), descriptor.getPropertyType());
            if (value.isPresent()) {
                descriptor.getWriteMethod().invoke(record, value.get());
            }
        }
        return record;
    }

    private String formatValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        }
        if (value instanceof BigDecimal) {
            return ((BigDecimal) value).toPlainString();
        }
        return String.valueOf(value);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Optional<Object> convertValue(String value, Class<?> type) {
        if (value == null || value.isEmpty()) {
            return Optional.empty();
        }
        try {
            if (type == String.class) {
                return Optional.of(value);
            }
            if (type == Long.class || type == long.class) {
                return Optional.of(Long.valueOf(value));
            }
            if (type == Integer.class || type == int.class) {
                return Optional.of(Integer.valueOf(value));
            }
            if (type == Boolean.class || type == boolean.class) {
                String normalized = value.trim().toLowerCase(Locale.ROOT);
                if ("true".equals(normalized)) {
                    return Optional.of(Boolean.TRUE);
                }
                if ("false".equals(normalized)) {
                    return Optional.of(Boolean.FALSE);
                }
                throw new IllegalArgumentException("Expected true or false");
            }
            if (type == BigDecimal.class) {
                return Optional.of(new BigDecimal(value));
            }
            if (type == LocalDateTime.class) {
                return Optional.of(LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            }
            if (type.isEnum()) {
                return Optional.of(Enum.valueOf((Class<? extends Enum>) type, value));
            }
            log.error("CsvDataProvider[10]: error - unsupported CSV field type: "
                    + type.getName());
            throw new DataProviderException("Unsupported CSV field type: " + type.getName());
        } catch (DataProviderException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("CsvDataProvider[11]: error converting '" + value + "' to "
                    + type.getSimpleName(), ex);
            throw new DataProviderException("Invalid CSV value '" + value + "' for "
                    + type.getSimpleName(), ex);
        }
    }
}
