package ru.sfedu.blockchain.db;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.dataprovider.DataProviderException;
import ru.sfedu.blockchain.dataprovider.IDataProvider;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class JdbcDataProvider<T extends BaseEntity> implements IDataProvider<T> {

    private static final Logger log = Logger.getLogger(JdbcDataProvider.class);

    private static final String ID_COLUMN = "id";

    private final Class<T> entityClass;
    private final Connection connection;
    private final boolean ownsConnection;
    private final String tableName;
    private final Map<String, PropertyDescriptor> properties;
    private final List<String> columns;
    private final String selectSql;
    private final String insertSql;
    private final String updateSql;
    private final String deleteSql;
    private final String createSql;

    public JdbcDataProvider(Class<T> entityClass, Connection connection) {
        this(entityClass, connection, true);
    }

    public JdbcDataProvider(Class<T> entityClass, Connection connection, boolean ownsConnection) {
        if (entityClass == null) {
            log.error("JdbcDataProvider[1]: error - entity class cannot be null.");
            throw new IllegalArgumentException("Entity class cannot be null");
        }
        if (connection == null) {
            log.error("JdbcDataProvider[2]: error - connection cannot be null.");
            throw new IllegalArgumentException("Connection cannot be null");
        }

        this.entityClass = entityClass;
        this.connection = connection;
        this.ownsConnection = ownsConnection;
        this.tableName = entityClass.getSimpleName().toLowerCase(Locale.ROOT);
        this.properties = loadProperties(entityClass);
        this.columns = new ArrayList<>(properties.keySet());

        String columnList = columns.stream().map(this::quote).collect(Collectors.joining(", "));
        String placeholders = columns.stream().map(column -> "?").collect(Collectors.joining(", "));
        String assignments = columns.stream()
                .filter(column -> !ID_COLUMN.equals(column))
                .map(column -> quote(column) + " = ?")
                .collect(Collectors.joining(", "));
        String definitions = columns.stream()
                .map(column -> quote(column) + " " + sqlType(properties.get(column).getPropertyType()))
                .collect(Collectors.joining(", "));

        this.selectSql = "SELECT " + columnList + " FROM " + quote(tableName);
        this.insertSql = "INSERT INTO " + quote(tableName) + " (" + columnList
                + ") VALUES (" + placeholders + ")";
        this.updateSql = "UPDATE " + quote(tableName) + " SET " + assignments
                + " WHERE " + quote(ID_COLUMN) + " = ?";
        this.deleteSql = "DELETE FROM " + quote(tableName) + " WHERE " + quote(ID_COLUMN) + " = ?";
        this.createSql = "CREATE TABLE IF NOT EXISTS " + quote(tableName) + " (" + definitions + ")";

        log.debug("JdbcDataProvider[3]: created for " + entityClass.getSimpleName()
                + ", table=" + tableName + ", columns=" + columns);
    }

    @Override
    public synchronized void initDataSource() {
        log.debug("initDataSource[1]: initializing table " + tableName);
        try (Statement statement = connection.createStatement()) {
            statement.execute(createSql);
            log.debug("initDataSource[2]: table " + tableName + " is ready.");
        } catch (SQLException ex) {
            log.error("initDataSource[3]: error - " + ex.getMessage());
            throw new DataProviderException("Cannot create table: " + tableName, ex);
        }
    }

    @Override
    public synchronized T saveRecord(T record) {
        log.debug("saveRecord[1]: saving record: " + record);
        if (record == null) {
            log.error("saveRecord[2]: error - record cannot be null.");
            throw new IllegalArgumentException("Record cannot be null");
        }

        try {
            if (record.getId() == null) {
                record.setId(nextId());
                log.debug("saveRecord[3]: generated id=" + record.getId());
            }
            int updated = update(record);
            if (updated == 0) {
                insert(record);
            }
            log.debug("saveRecord[4]: saved. id=" + record.getId() + ", updated=" + (updated > 0));
            return record;
        } catch (SQLException | ReflectiveOperationException ex) {
            log.error("saveRecord[5]: error - " + ex.getMessage());
            throw new DataProviderException("Cannot save record to table: " + tableName, ex);
        }
    }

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

        try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
            statement.setLong(1, record.getId());
            boolean removed = statement.executeUpdate() > 0;
            log.debug("deleteRecord[4]: removed=" + removed);
            return removed;
        } catch (SQLException ex) {
            log.error("deleteRecord[5]: error - " + ex.getMessage());
            throw new DataProviderException("Cannot delete record from table: " + tableName, ex);
        }
    }

    @Override
    public Optional<T> getRecordById(long id) {
        log.debug("getRecordById[1]: searching id=" + id);
        String sql = selectSql + " WHERE " + quote(ID_COLUMN) + " = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    log.debug("getRecordById[2]: record not found.");
                    return Optional.empty();
                }
                T record = toEntity(resultSet);
                log.debug("getRecordById[3]: record found: " + record);
                return Optional.of(record);
            }
        } catch (SQLException | ReflectiveOperationException ex) {
            log.error("getRecordById[4]: error - " + ex.getMessage());
            throw new DataProviderException("Cannot read record from table: " + tableName, ex);
        }
    }

    @Override
    public List<T> findAll() {
        log.debug("findAll[1]: reading all records from " + tableName);
        String sql = selectSql + " ORDER BY " + quote(ID_COLUMN);
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<T> records = new ArrayList<>();
            while (resultSet.next()) {
                records.add(toEntity(resultSet));
            }
            log.debug("findAll[2]: records = " + records.size());
            return records;
        } catch (SQLException | ReflectiveOperationException ex) {
            log.error("findAll[3]: error - " + ex.getMessage());
            throw new DataProviderException("Cannot read records from table: " + tableName, ex);
        }
    }

    @Override
    public void close() {
        if (!ownsConnection) {
            log.debug("close[1]: connection is external, not closing.");
            return;
        }
        try {
            connection.close();
            log.debug("close[2]: connection closed.");
        } catch (SQLException ex) {
            log.error("close[3]: error - " + ex.getMessage());
            throw new DataProviderException("Cannot close database connection", ex);
        }
    }

    private void insert(T record) throws SQLException, ReflectiveOperationException {
        try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
            int index = 1;
            for (String column : columns) {
                bind(statement, index++, readValue(record, column));
            }
            statement.executeUpdate();
        }
    }

    private int update(T record) throws SQLException, ReflectiveOperationException {
        try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
            int index = 1;
            for (String column : columns) {
                if (!ID_COLUMN.equals(column)) {
                    bind(statement, index++, readValue(record, column));
                }
            }
            statement.setLong(index, record.getId());
            return statement.executeUpdate();
        }
    }

    private long nextId() throws SQLException {
        String sql = "SELECT COALESCE(MAX(" + quote(ID_COLUMN) + "), 0) + 1 FROM " + quote(tableName);
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    private void bind(PreparedStatement statement, int index, Object value) throws SQLException {
        if (value instanceof Enum) {
            statement.setString(index, ((Enum<?>) value).name());
        } else {
            statement.setObject(index, value);
        }
    }

    private T toEntity(ResultSet resultSet) throws SQLException, ReflectiveOperationException {
        T record = entityClass.getDeclaredConstructor().newInstance();
        for (int i = 0; i < columns.size(); i++) {
            String column = columns.get(i);
            PropertyDescriptor descriptor = properties.get(column);
            Object value = readValue(resultSet, i + 1, descriptor.getPropertyType());
            if (value != null || !descriptor.getPropertyType().isPrimitive()) {
                descriptor.getWriteMethod().invoke(record, value);
            }
        }
        return record;
    }

    private Object readValue(ResultSet resultSet, int index, Class<?> type) throws SQLException {
        if (type == LocalDateTime.class) {
            return resultSet.getObject(index, LocalDateTime.class);
        }
        Object value = resultSet.getObject(index);
        if (value == null) {
            return null;
        }
        if (type.isEnum()) {
            return toEnum(type, value.toString());
        }
        if (type == Long.class || type == long.class) {
            return ((Number) value).longValue();
        }
        if (type == Integer.class || type == int.class) {
            return ((Number) value).intValue();
        }
        if (type == BigDecimal.class) {
            return value instanceof BigDecimal ? value : new BigDecimal(value.toString());
        }
        if (type == Boolean.class || type == boolean.class) {
            return value instanceof Boolean ? value : Boolean.valueOf(value.toString());
        }
        return value;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Object toEnum(Class<?> type, String value) {
        return Enum.valueOf((Class<? extends Enum>) type, value);
    }

    private Object readValue(T record, String column) throws ReflectiveOperationException {
        return properties.get(column).getReadMethod().invoke(record);
    }

    private Map<String, PropertyDescriptor> loadProperties(Class<T> type) {
        try {
            Map<String, PropertyDescriptor> result = new TreeMap<>();
            for (PropertyDescriptor descriptor : Introspector.getBeanInfo(type).getPropertyDescriptors()) {
                if (!"class".equals(descriptor.getName())
                        && descriptor.getReadMethod() != null
                        && descriptor.getWriteMethod() != null) {
                    result.put(descriptor.getName(), descriptor);
                }
            }
            return result;
        } catch (IntrospectionException ex) {
            log.error("loadProperties[1]: error - " + ex.getMessage());
            throw new DataProviderException("Cannot read properties of " + type.getSimpleName(), ex);
        }
    }

    private String sqlType(Class<?> type) {
        if (type == Long.class || type == long.class) {
            return "BIGINT";
        }
        if (type == Integer.class || type == int.class) {
            return "INTEGER";
        }
        if (type == String.class) {
            return "VARCHAR(2048)";
        }
        if (type == Boolean.class || type == boolean.class) {
            return "BOOLEAN";
        }
        if (type == BigDecimal.class) {
            return "NUMERIC(30,10)";
        }
        if (type == LocalDateTime.class) {
            return "TIMESTAMP";
        }
        if (type.isEnum()) {
            return "VARCHAR(64)";
        }
        throw new DataProviderException("Unsupported column type: " + type.getName()
                + " in " + entityClass.getSimpleName());
    }

    private String quote(String identifier) {
        return '"' + identifier + '"';
    }
}
