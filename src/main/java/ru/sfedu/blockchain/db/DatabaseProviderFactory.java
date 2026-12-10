package ru.sfedu.blockchain.db;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.dataprovider.IDataProvider;

import java.sql.Connection;

public final class DatabaseProviderFactory {

    private static final Logger log = Logger.getLogger(DatabaseProviderFactory.class);

    private DatabaseProviderFactory() {
    }

    public static <T extends BaseEntity> IDataProvider<T> create(Class<T> entityClass) {
        return create(DatabaseConfig.load(), entityClass);
    }

    public static <T extends BaseEntity> IDataProvider<T> create(DatabaseConfig config,
                                                                 Class<T> entityClass) {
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
        log.debug("create[4]: provider created for " + entityClass.getSimpleName()
                + ", platform=" + config.getPlatform());
        return provider;
    }
}
