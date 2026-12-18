package ru.sfedu.blockchain.cli;

import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Reorganization;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;

import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Разрешение имён сущностей и применение полей CLI к объектам.
 */
public final class CliEntities {

    private static final Map<String, Class<? extends BaseEntity>> ENTITIES = new LinkedHashMap<>();

    static {
        ENTITIES.put("block", Block.class);
        ENTITIES.put("transaction", Transaction.class);
        ENTITIES.put("tx", Transaction.class);
        ENTITIES.put("address", Address.class);
        ENTITIES.put("token", Token.class);
        ENTITIES.put("tokentransfer", TokenTransfer.class);
        ENTITIES.put("transfer", TokenTransfer.class);
        ENTITIES.put("logevent", LogEvent.class);
        ENTITIES.put("log", LogEvent.class);
        ENTITIES.put("anomaly", Anomaly.class);
        ENTITIES.put("reorganization", Reorganization.class);
        ENTITIES.put("reorg", Reorganization.class);
        ENTITIES.put("indexerstatus", IndexerStatus.class);
    }

    private CliEntities() {
    }

    /**
     * Определяет класс сущности по имени из командной строки.
     *
     * @param value имя сущности (например, block, transaction, address)
     * @return класс сущности, наследующий BaseEntity.
     */
    public static Class<? extends BaseEntity> resolve(String value) {
        if (value == null || value.isBlank()) {
            throw new CliUsageException("Missing required option --entity");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT)
                .replace("_", "").replace("-", "");
        Class<? extends BaseEntity> entityClass = ENTITIES.get(normalized);
        if (entityClass == null) {
            throw new CliUsageException("Unknown entity: " + value + ". Supported: Block, Transaction, "
                    + "Address, Token, TokenTransfer, LogEvent, Anomaly, Reorganization, IndexerStatus");
        }
        return entityClass;
    }

    /**
     * Создаёт экземпляр сущности через конструктор без аргументов.
     *
     * @param entityClass класс создаваемой сущности
     * @return новый экземпляр сущности.
     */
    public static <T extends BaseEntity> T newInstance(Class<T> entityClass) {
        try {
            return entityClass.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException ex) {
            throw new CliUsageException("Cannot create entity " + entityClass.getSimpleName()
                    + ": " + ex.getMessage());
        }
    }

    /**
     * Извлекает из аргументов CLI значения полей сущности.
     *
     * @param arguments разобранные аргументы командной строки
     * @return карта «имя поля — значение».
     */
    public static Map<String, String> parseFields(CliArguments arguments) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (String option : Arrays.asList("args", "arg", "field")) {
            for (String raw : arguments.values(option)) {
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                for (String part : raw.split(",")) {
                    String pair = part.trim();
                    if (pair.isEmpty()) {
                        continue;
                    }
                    int equals = pair.indexOf('=');
                    if (equals <= 0) {
                        throw new CliUsageException("Invalid field assignment: " + pair
                                + ". Expected name=value");
                    }
                    String name = pair.substring(0, equals).trim();
                    String value = pair.substring(equals + 1).trim();
                    if (name.isEmpty()) {
                        throw new CliUsageException("Field name cannot be empty: " + pair);
                    }
                    if ("id".equals(name)) {
                        throw new CliUsageException("Use --id instead of setting the id field");
                    }
                    fields.put(name, value);
                }
            }
        }
        if (fields.isEmpty()) {
            throw new CliUsageException("Missing required field assignment. Use --args name=value,...");
        }
        return fields;
    }

    /**
     * Применяет значения полей CLI к сущности через setter-методы.
     *
     * @param entity изменяемая сущность
     * @param fields значения полей для установки
     */
    public static void apply(BaseEntity entity, Map<String, String> fields) {
        Map<String, PropertyDescriptor> properties = properties(entity.getClass());
        for (Map.Entry<String, String> entry : fields.entrySet()) {
            String name = entry.getKey();
            PropertyDescriptor descriptor = properties.get(name);
            if (descriptor == null && name.startsWith("is") && name.length() > 2) {
                String alias = Character.toLowerCase(name.charAt(2)) + name.substring(3);
                descriptor = properties.get(alias);
            }
            if (descriptor == null) {
                throw new CliUsageException("Unknown field '" + name + "' for "
                        + entity.getClass().getSimpleName() + ". Available: "
                        + String.join(", ", properties.keySet()));
            }
            if ("id".equals(descriptor.getName())) {
                throw new CliUsageException("Use --id instead of setting the id field");
            }
            Object converted = convert(name, entry.getValue(), descriptor.getPropertyType());
            try {
                descriptor.getWriteMethod().invoke(entity, converted);
            } catch (IllegalAccessException | InvocationTargetException ex) {
                Throwable cause = ex instanceof InvocationTargetException
                        && ((InvocationTargetException) ex).getCause() != null
                        ? ((InvocationTargetException) ex).getCause() : ex;
                throw new CliUsageException("Cannot set field '" + name + "': "
                        + cause.getMessage());
            }
        }
    }

    private static Map<String, PropertyDescriptor> properties(Class<?> entityClass) {
        try {
            BeanInfo info = Introspector.getBeanInfo(entityClass);
            Map<String, PropertyDescriptor> sorted = new TreeMap<>();
            for (PropertyDescriptor descriptor : info.getPropertyDescriptors()) {
                if (!"class".equals(descriptor.getName())
                        && descriptor.getReadMethod() != null
                        && descriptor.getWriteMethod() != null) {
                    sorted.put(descriptor.getName(), descriptor);
                }
            }
            return sorted;
        } catch (IntrospectionException ex) {
            throw new CliUsageException("Cannot inspect entity " + entityClass.getSimpleName()
                    + ": " + ex.getMessage());
        }
    }

    private static Object convert(String field, String raw, Class<?> type) {
        String value = raw == null ? "" : raw.trim();
        try {
            if (type == String.class) {
                return value;
            }
            if (type == Long.class || type == long.class) {
                return Long.parseLong(value);
            }
            if (type == Integer.class || type == int.class) {
                return Integer.parseInt(value);
            }
            if (type == Boolean.class || type == boolean.class) {
                if ("true".equalsIgnoreCase(value)) {
                    return Boolean.TRUE;
                }
                if ("false".equalsIgnoreCase(value)) {
                    return Boolean.FALSE;
                }
                throw new CliUsageException("Field '" + field + "' must be true or false: " + raw);
            }
            if (type == BigDecimal.class) {
                return new BigDecimal(value);
            }
            if (type == LocalDateTime.class) {
                String normalized = value.length() > 10 && value.charAt(10) == ' '
                        ? value.substring(0, 10) + "T" + value.substring(11) : value;
                return LocalDateTime.parse(normalized);
            }
            if (type.isEnum()) {
                @SuppressWarnings({"unchecked", "rawtypes"})
                Class<? extends Enum> enumType = (Class<? extends Enum>) type;
                return parseEnum(enumType, field, value);
            }
        } catch (NumberFormatException ex) {
            throw new CliUsageException("Field '" + field + "' has invalid numeric value: " + raw);
        } catch (DateTimeParseException ex) {
            throw new CliUsageException("Field '" + field
                    + "' must be ISO date-time (yyyy-MM-ddTHH:mm:ss): " + raw);
        } catch (IllegalArgumentException ex) {
            throw new CliUsageException("Field '" + field + "' has invalid value: " + raw);
        }
        throw new CliUsageException("Unsupported field type " + type.getSimpleName()
                + " for field '" + field + "'");
    }

    private static Object parseEnum(Class<? extends Enum> enumType, String field, String value) {
        String normalized = value.trim().toUpperCase(Locale.ROOT)
                .replace('-', '_').replace(' ', '_');
        for (Enum<?> constant : enumType.getEnumConstants()) {
            if (constant.name().equals(normalized)) {
                return constant;
            }
        }
        List<String> allowed = Arrays.stream(enumType.getEnumConstants())
                .map(Enum::name).collect(Collectors.toList());
        throw new CliUsageException("Field '" + field + "' has invalid value: " + value
                + ". Allowed: " + String.join(", ", allowed));
    }
}
