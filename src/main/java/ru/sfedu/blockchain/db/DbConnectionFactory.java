package ru.sfedu.blockchain.db;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.dataprovider.DataProviderException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Создание JDBC-подключений по конфигурации.
 */
public final class DbConnectionFactory {

    private static final Logger log = Logger.getLogger(DbConnectionFactory.class);

    private DbConnectionFactory() {
    }

    /**
     * Открывает JDBC-соединение по параметрам конфигурации.
     *
     * @param config конфигурация подключения к БД
     * @return открытое соединение с базой данных.
     */
    public static Connection open(DatabaseConfig config) {
        log.debug("open[1]: opening connection: " + config);
        if (config == null) {
            log.error("open[2]: error - database config cannot be null.");
            throw new IllegalArgumentException("Database config cannot be null");
        }
        config.validate();

        try {
            Class.forName(config.getPlatform().getDriverClass());
            Connection connection = DriverManager.getConnection(
                    config.getUrl(), config.getUser(), config.getPassword());
            log.debug("open[3]: connected to " + config.getUrl());
            return connection;
        } catch (ClassNotFoundException ex) {
            log.error("open[4]: error - JDBC driver not found: "
                    + config.getPlatform().getDriverClass(), ex);
            throw new DataProviderException(
                    "JDBC driver not found: " + config.getPlatform().getDriverClass(), ex);
        } catch (SQLException ex) {
            log.error("open[5]: error - cannot connect to " + config.getUrl() + ": " + ex.getMessage(), ex);
            throw new DataProviderException("Cannot connect to database: " + config.getUrl(), ex);
        }
    }
}
