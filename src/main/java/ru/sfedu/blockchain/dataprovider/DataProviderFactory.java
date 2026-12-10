package ru.sfedu.blockchain.dataprovider;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.Constants;
import ru.sfedu.blockchain.beans.BaseEntity;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

public final class DataProviderFactory {

    private static final Logger log = Logger.getLogger(DataProviderFactory.class);

    private DataProviderFactory() {
    }

    public static <T extends BaseEntity> IDataProvider<T> create(ProviderType type,
                                                                 Class<T> entityClass,
                                                                 Path directory) {
        log.debug("create[1]: type=" + type + ", entity="
                + (entityClass != null ? entityClass.getSimpleName() : "null"));
        if (type == null) {
            log.error("create[2]: error - provider type cannot be null.");
            throw new IllegalArgumentException("Provider type cannot be null");
        }
        if (entityClass == null) {
            log.error("create[3]: error - entity class cannot be null.");
            throw new IllegalArgumentException("Entity class cannot be null");
        }
        if (directory == null) {
            log.error("create[4]: error - directory cannot be null.");
            throw new IllegalArgumentException("Directory cannot be null");
        }

        Path file = directory.resolve(fileName(entityClass, type));
        log.debug("create[5]: resolved file = " + file);

        switch (type) {
            case CSV:
                return new CsvDataProvider<>(entityClass, file);
            case XML:
                return new XmlDataProvider<>(entityClass, file);
            default:
                log.error("create[6]: error - unsupported provider type: " + type);
                throw new IllegalArgumentException("Unsupported provider type: " + type);
        }
    }

    public static <T extends BaseEntity> IDataProvider<T> create(ProviderType type, Class<T> entityClass) {
        String directory = System.getProperty(Constants.DATA_DIR_PROPERTY, Constants.DEFAULT_DATA_DIR);
        return create(type, entityClass, Paths.get(directory));
    }

    private static String fileName(Class<?> entityClass, ProviderType type) {
        return entityClass.getSimpleName().toLowerCase(Locale.ROOT)
                + "." + type.name().toLowerCase(Locale.ROOT);
    }
}
