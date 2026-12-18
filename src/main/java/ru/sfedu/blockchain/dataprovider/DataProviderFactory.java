package ru.sfedu.blockchain.dataprovider;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.Constants;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.history.HistoryRecorder;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

/**
 * Фабрика файловых провайдеров данных.
 */
public final class DataProviderFactory {

    private static final Logger log = Logger.getLogger(DataProviderFactory.class);

    private DataProviderFactory() {
    }

    /**
     * Создаёт файловый провайдер данных выбранного типа для указанной сущности.
     *
     * @param type тип файлового источника данных
     * @param entityClass класс сущности
     * @param directory каталог для хранения файлов данных
     * @return экземпляр файлового провайдера данных.
     */
    public static <T extends BaseEntity> IDataProvider<T> create(ProviderType type,
                                                                 Class<T> entityClass,
                                                                 Path directory) {
        return create(type, entityClass, directory, null);
    }

    /**
     * Создаёт файловый провайдер данных выбранного типа с записью истории изменений.
     *
     * @param type тип файлового источника данных
     * @param entityClass класс сущности
     * @param directory каталог для хранения файлов данных
     * @param recorder регистратор истории изменений
     * @return провайдер данных, обёрнутый в HistoryAwareDataProvider при наличии регистратора.
     */
    public static <T extends BaseEntity> IDataProvider<T> create(ProviderType type,
                                                                 Class<T> entityClass,
                                                                 Path directory,
                                                                 HistoryRecorder recorder) {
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

        IDataProvider<T> provider;
        switch (type) {
            case CSV:
                provider = new CsvDataProvider<>(entityClass, file);
                break;
            case XML:
                provider = new XmlDataProvider<>(entityClass, file);
                break;
            default:
                log.error("create[6]: error - unsupported provider type: " + type);
                throw new IllegalArgumentException("Unsupported provider type: " + type);
        }
        if (recorder != null) {
            log.debug("create[7]: wrapping provider with history recorder.");
            return new HistoryAwareDataProvider<>(provider, recorder);
        }
        return provider;
    }

    /**
     * Создаёт файловый провайдер данных в каталоге по умолчанию.
     *
     * @param type тип файлового источника данных
     * @param entityClass класс сущности
     * @return экземпляр файлового провайдера данных.
     */
    public static <T extends BaseEntity> IDataProvider<T> create(ProviderType type, Class<T> entityClass) {
        String directory = System.getProperty(Constants.DATA_DIR_PROPERTY, Constants.DEFAULT_DATA_DIR);
        return create(type, entityClass, Paths.get(directory), null);
    }

    /**
     * Создаёт файловый провайдер данных в каталоге по умолчанию с записью истории изменений.
     *
     * @param type тип файлового источника данных
     * @param entityClass класс сущности
     * @param recorder регистратор истории изменений
     * @return провайдер данных, обёрнутый в HistoryAwareDataProvider при наличии регистратора.
     */
    public static <T extends BaseEntity> IDataProvider<T> create(ProviderType type,
                                                                 Class<T> entityClass,
                                                                 HistoryRecorder recorder) {
        String directory = System.getProperty(Constants.DATA_DIR_PROPERTY, Constants.DEFAULT_DATA_DIR);
        return create(type, entityClass, Paths.get(directory), recorder);
    }

    private static String fileName(Class<?> entityClass, ProviderType type) {
        return entityClass.getSimpleName().toLowerCase(Locale.ROOT)
                + "." + type.name().toLowerCase(Locale.ROOT);
    }
}
