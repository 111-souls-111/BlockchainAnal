package ru.sfedu.blockchain.db;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.dataprovider.HistoryAwareDataProvider;
import ru.sfedu.blockchain.dataprovider.IDataProvider;
import ru.sfedu.blockchain.history.HistoryRecorder;

import java.sql.Connection;

public final class DatabaseProviderFactory {

    private static final Logger log = Logger.getLogger(DatabaseProviderFactory.class);

    private DatabaseProviderFactory() {
    }

    public static <T extends BaseEntity> IDataProvider<T> create(Class<T> entityClass) {
        return create(DatabaseConfig.load(), entityClass, null);
    }

    public static <T extends BaseEntity> IDataProvider<T> create(DatabaseConfig config,
                                                                 Class<T> entityClass) {
        return create(config, entityClass, null);
    }

    public static <T extends BaseEntity> IDataProvider<T> create(DatabaseConfig config,
                                                                 Class<T> entityClass,
                                                                 HistoryRecorder recorder) {
        log.debug("create[1]: creating database provider for "
                + (entityClass != null ? entityClass.getSimpleName() : "null"));
        if (config == null) {
            log.error("create[2]: error - database config cannot be null.");
            throw new IllegalArgumentException("Database config cannot be null");
        }
        if (entityClass == null) {
            log.error("create[3]: error - entity class cannot be null.");
            throw new IllegalArgumentException("Entity class cannot be null");
        }

        Connection connection = DbConnectionFactory.open(config);
        IDataProvider<T> provider = new JdbcDataProvider<>(entityClass, connection);
        if (recorder != null) {
            provider = new HistoryAwareDataProvider<>(provider, recorder);
        }
        log.debug("create[4]: provider created for " + entityClass.getSimpleName()
                + ", platform=" + config.getPlatform());
        return provider;
    }

    public static <T extends BaseEntity> IQueryProvider<T> createQuery(Class<T> entityClass) {
        return createQuery(DatabaseConfig.load(), entityClass);
    }

    public static <T extends BaseEntity> IQueryProvider<T> createQuery(DatabaseConfig config,
                                                                      Class<T> entityClass) {
        log.debug("createQuery[1]: creating query provider for "
                + (entityClass != null ? entityClass.getSimpleName() : "null"));
        if (config == null) {
            log.error("createQuery[2]: error - database config cannot be null.");
            throw new IllegalArgumentException("Database config cannot be null");
        }
        if (entityClass == null) {
            log.error("createQuery[3]: error - entity class cannot be null.");
            throw new IllegalArgumentException("Entity class cannot be null");
        }
        Connection connection = DbConnectionFactory.open(config);
        IQueryProvider<T> provider = new JdbcDataProvider<>(entityClass, connection);
        log.debug("createQuery[4]: query provider created for " + entityClass.getSimpleName()
                + ", platform=" + config.getPlatform());
        return provider;
    }
}
