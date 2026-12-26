package ru.sfedu.blockchain.db;

import org.apache.log4j.Logger;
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
import ru.sfedu.blockchain.dataprovider.DataProviderException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Идемпотентная миграция реляционной схемы PostgreSQL: уникальные ключи, NOT NULL,
 * внешние ключи, индексы, CHECK-ограничения и заполнение ссылочных сущностей.
 */
final class RelationalSchemaManager {

    private static final Logger log = Logger.getLogger(RelationalSchemaManager.class);

    private RelationalSchemaManager() {
    }

    /**
     * Применяет ограничения целостности и миграции к таблице сущности в PostgreSQL.
     *
     * @param connection соединение с базой данных
     * @param entityClass класс инициализируемой сущности
     */
    static synchronized void apply(Connection connection, Class<? extends BaseEntity> entityClass) {
        if (connection == null || entityClass == null) {
            log.error("apply[1]: error - connection and entity class are required.");
            throw new IllegalArgumentException("Connection and entity class are required");
        }
        try {
            if (!isPostgres(connection)) {
                log.debug("apply[2]: relational constraints are skipped for non-PostgreSQL database.");
                return;
            }
            String tableName = tableName(entityClass);
            log.debug("apply[3]: ensuring relational schema for table " + tableName);
            if (entityClass == Address.class) {
                migrateAddress(connection);
            } else if (entityClass == Block.class) {
                migrateBlock(connection);
            } else if (entityClass == Transaction.class) {
                migrateTransaction(connection);
            } else if (entityClass == Token.class) {
                migrateToken(connection);
            } else if (entityClass == LogEvent.class) {
                migrateLogEvent(connection);
            } else if (entityClass == TokenTransfer.class) {
                migrateTokenTransfer(connection);
            } else if (entityClass == Anomaly.class) {
                migrateAnomaly(connection);
            } else if (entityClass == Reorganization.class) {
                migrateReorganization(connection);
            } else if (entityClass == IndexerStatus.class) {
                migrateIndexerStatus(connection);
            }
            log.debug("apply[4]: relational schema ready for table " + tableName);
        } catch (SQLException ex) {
            log.error("apply[5]: error - " + ex.getMessage(), ex);
            throw new DataProviderException("Cannot migrate relational schema for "
                    + entityClass.getSimpleName() + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Проверяет, что соединение открыто к PostgreSQL.
     *
     * @param connection соединение с базой данных
     * @return true, если СУБД является PostgreSQL.
     * @throws SQLException при ошибке чтения метаданных соединения
     */
    static boolean isPostgres(Connection connection) throws SQLException {
        String product = connection.getMetaData().getDatabaseProductName();
        return product != null && product.toLowerCase(Locale.ROOT).contains("postgresql");
    }

    private static void migrateAddress(Connection connection) throws SQLException {
        ensureNotNull(connection, "address", "address");
        ensureUniqueConstraint(connection, "uq_address_address", "address", "address");
        ensureIndex(connection, "idx_address_contract", "address", "contract");
    }

    private static void migrateBlock(Connection connection) throws SQLException {
        ensureNotNull(connection, "block", "blockNumber");
        ensureNotNull(connection, "block", "blockHash");
        ensureCheckConstraint(connection, "ck_block_block_number_non_negative", "block",
                "\"blockNumber\" >= 0");
        ensureCheckConstraint(connection, "ck_block_tx_count_non_negative", "block",
                "\"txCount\" IS NULL OR \"txCount\" >= 0");
        ensureUniqueConstraint(connection, "uq_block_block_number", "block", "blockNumber");
        ensureUniqueConstraint(connection, "uq_block_block_hash", "block", "blockHash");
    }

    private static void migrateTransaction(Connection connection) throws SQLException {
        initializeParent(connection, Block.class);
        initializeParent(connection, Address.class);
        backfillAddresses(connection, "transaction", "fromAddress", false);
        backfillAddresses(connection, "transaction", "toAddress", false);
        ensureNotNull(connection, "transaction", "txHash");
        ensureNotNull(connection, "transaction", "blockNumber");
        ensureNotNull(connection, "transaction", "fromAddress");
        ensureCheckConstraint(connection, "ck_transaction_block_number_non_negative",
                "transaction", "\"blockNumber\" >= 0");
        ensureCheckConstraint(connection, "ck_transaction_value_non_negative",
                "transaction", "\"value\" IS NULL OR \"value\" >= 0");
        ensureUniqueConstraint(connection, "uq_transaction_tx_hash", "transaction", "txHash");
        ensureForeignKey(connection, "fk_transaction_block", "transaction", "blockNumber",
                "block", "blockNumber", "CASCADE");
        ensureForeignKey(connection, "fk_transaction_from_address", "transaction", "fromAddress",
                "address", "address", "RESTRICT");
        ensureForeignKey(connection, "fk_transaction_to_address", "transaction", "toAddress",
                "address", "address", "RESTRICT");
    }

    private static void migrateToken(Connection connection) throws SQLException {
        initializeParent(connection, Address.class);
        backfillAddresses(connection, "token", "contractAddress", true);
        ensureNotNull(connection, "token", "contractAddress");
        ensureCheckConstraint(connection, "ck_token_decimals_non_negative", "token",
                "\"decimals\" IS NULL OR \"decimals\" >= 0");
        ensureUniqueConstraint(connection, "uq_token_contract_address", "token", "contractAddress");
        ensureForeignKey(connection, "fk_token_contract_address", "token", "contractAddress",
                "address", "address", "RESTRICT");
    }

    private static void migrateLogEvent(Connection connection) throws SQLException {
        initializeParent(connection, Transaction.class);
        initializeParent(connection, Address.class);
        backfillAddresses(connection, "logevent", "contractAddress", true);
        ensureNotNull(connection, "logevent", "txHash");
        ensureNotNull(connection, "logevent", "contractAddress");
        ensureForeignKey(connection, "fk_logevent_transaction", "logevent", "txHash",
                "transaction", "txHash", "CASCADE");
        ensureForeignKey(connection, "fk_logevent_contract_address", "logevent",
                "contractAddress", "address", "address", "RESTRICT");
    }

    private static void migrateTokenTransfer(Connection connection) throws SQLException {
        initializeParent(connection, Transaction.class);
        initializeParent(connection, Token.class);
        initializeParent(connection, Address.class);
        fillTransferContractFromToken(connection);
        backfillAddresses(connection, "tokentransfer", "contractAddress", true);
        backfillAddresses(connection, "tokentransfer", "fromAddress", false);
        backfillAddresses(connection, "tokentransfer", "toAddress", false);
        backfillTokens(connection);
        synchronizeTransferTokenIds(connection);
        ensureNotNull(connection, "tokentransfer", "txHash");
        ensureNotNull(connection, "tokentransfer", "tokenId");
        ensureNotNull(connection, "tokentransfer", "contractAddress");
        ensureNotNull(connection, "tokentransfer", "fromAddress");
        ensureNotNull(connection, "tokentransfer", "toAddress");
        ensureNotNull(connection, "tokentransfer", "amount");
        ensureCheckConstraint(connection, "ck_tokentransfer_amount_non_negative",
                "tokentransfer", "\"amount\" >= 0");
        ensureIndex(connection, "idx_tokentransfer_token_id", "tokentransfer", "tokenId");
        ensureForeignKey(connection, "fk_tokentransfer_transaction", "tokentransfer", "txHash",
                "transaction", "txHash", "CASCADE");
        ensureForeignKey(connection, "fk_tokentransfer_token_id", "tokentransfer", "tokenId",
                "token", "id", "RESTRICT");
        ensureForeignKey(connection, "fk_tokentransfer_token_contract", "tokentransfer",
                "contractAddress", "token", "contractAddress", "RESTRICT");
        ensureForeignKey(connection, "fk_tokentransfer_from_address", "tokentransfer",
                "fromAddress", "address", "address", "RESTRICT");
        ensureForeignKey(connection, "fk_tokentransfer_to_address", "tokentransfer",
                "toAddress", "address", "address", "RESTRICT");
    }

    private static void migrateAnomaly(Connection connection) throws SQLException {
        initializeParent(connection, Transaction.class);
        ensureNotNull(connection, "anomaly", "entityType");
        ensureNotNull(connection, "anomaly", "entityId");
        ensureNotNull(connection, "anomaly", "anomalyType");
        ensureNotNull(connection, "anomaly", "description");
        ensureCheckConstraint(connection, "ck_anomaly_entity_type", "anomaly",
                "\"entityType\" IN ('BLOCK', 'TRANSACTION', 'ADDRESS')");
        ensureCheckConstraint(connection, "ck_anomaly_anomaly_type", "anomaly",
                "\"anomalyType\" IN ('SUSPICIOUS_VOLUME', 'MIXER_INTERACTION', 'HIGH_FREQUENCY')");
        executeUpdate(connection, "UPDATE \"anomaly\" a SET \"transactionTxHash\" = a.\"entityId\" "
                + "WHERE a.\"entityType\" = 'TRANSACTION' AND a.\"transactionTxHash\" IS NULL "
                + "AND EXISTS (SELECT 1 FROM \"transaction\" t WHERE t.\"txHash\" = a.\"entityId\")");
        long invalidAnomalies = queryLong(connection,
                "SELECT COUNT(*) FROM \"anomaly\" a WHERE "
                        + "(a.\"entityType\" = 'TRANSACTION' AND (a.\"transactionTxHash\" IS NULL "
                        + "OR a.\"transactionTxHash\" <> a.\"entityId\" "
                        + "OR NOT EXISTS (SELECT 1 FROM \"transaction\" t "
                        + "WHERE t.\"txHash\" = a.\"transactionTxHash\"))) "
                        + "OR (a.\"entityType\" <> 'TRANSACTION' "
                        + "AND a.\"transactionTxHash\" IS NOT NULL)");
        if (invalidAnomalies > 0) {
            log.error("migrateAnomaly[1]: error - " + invalidAnomalies
                    + " anomaly rows violate TRANSACTION reference invariant.");
            throw new DataProviderException("Cannot migrate anomaly: " + invalidAnomalies
                    + " row(s) reference missing transactions or set transactionTxHash "
                    + "for non-TRANSACTION entity");
        }
        ensureCheckConstraint(connection, "ck_anomaly_transaction_reference", "anomaly",
                "(\"entityType\" = 'TRANSACTION' AND \"transactionTxHash\" IS NOT NULL "
                        + "AND \"transactionTxHash\" = \"entityId\") OR "
                        + "(\"entityType\" <> 'TRANSACTION' AND \"transactionTxHash\" IS NULL)");
        ensureIndex(connection, "idx_anomaly_entity", "anomaly", "entityType", "entityId");
        ensureIndex(connection, "idx_anomaly_transaction", "anomaly", "transactionTxHash");
        ensureForeignKey(connection, "fk_anomaly_transaction", "anomaly", "transactionTxHash",
                "transaction", "txHash", "CASCADE");
    }

    private static void migrateReorganization(Connection connection) throws SQLException {
        initializeParent(connection, Block.class);
        ensureNotNull(connection, "reorganization", "blockNumber");
        ensureNotNull(connection, "reorganization", "oldHash");
        ensureCheckConstraint(connection, "ck_reorganization_block_number_non_negative",
                "reorganization", "\"blockNumber\" >= 0");
        long orphanReorganizations = queryLong(connection,
                "SELECT COUNT(*) FROM \"reorganization\" r WHERE NOT EXISTS "
                        + "(SELECT 1 FROM \"block\" b WHERE b.\"blockNumber\" = r.\"blockNumber\")");
        if (orphanReorganizations > 0) {
            log.error("migrateReorganization[1]: error - " + orphanReorganizations
                    + " reorganization rows reference missing blocks.");
            throw new DataProviderException("Cannot migrate reorganization: "
                    + orphanReorganizations + " row(s) reference missing block numbers");
        }
        ensureIndex(connection, "idx_reorganization_old_hash", "reorganization", "oldHash");
        ensureIndex(connection, "idx_reorganization_new_hash", "reorganization", "newHash");
        ensureForeignKey(connection, "fk_reorganization_block", "reorganization",
                "blockNumber", "block", "blockNumber", "CASCADE");
    }

    private static void migrateIndexerStatus(Connection connection) throws SQLException {
        initializeParent(connection, Block.class);
        ensureNullable(connection, "indexerstatus", "lastProcessedBlock");
        executeUpdate(connection, "UPDATE \"indexerstatus\" SET \"lastProcessedBlock\" = NULL "
                + "WHERE \"lastProcessedBlock\" < 0");
        long orphanStatuses = queryLong(connection,
                "SELECT COUNT(*) FROM \"indexerstatus\" s WHERE s.\"lastProcessedBlock\" IS NOT NULL "
                        + "AND NOT EXISTS (SELECT 1 FROM \"block\" b "
                        + "WHERE b.\"blockNumber\" = s.\"lastProcessedBlock\")");
        if (orphanStatuses > 0) {
            log.error("migrateIndexerStatus[1]: error - " + orphanStatuses
                    + " indexer status rows reference missing blocks.");
            throw new DataProviderException("Cannot migrate indexerstatus: "
                    + orphanStatuses + " row(s) reference missing block numbers");
        }
        ensureNotNull(connection, "indexerstatus", "status");
        String blockCheck = "\"lastProcessedBlock\" IS NULL OR \"lastProcessedBlock\" >= 0";
        String existingCheck = constraintDefinition(connection, "indexerstatus",
                "ck_indexerstatus_block_non_negative");
        if (existingCheck != null && !checkDefinitionMatches(existingCheck, blockCheck)) {
            execute(connection, "ALTER TABLE \"indexerstatus\" DROP CONSTRAINT "
                    + "\"ck_indexerstatus_block_non_negative\"");
            log.debug("migrateIndexerStatus[2]: replaced outdated block check constraint.");
        }
        ensureCheckConstraint(connection, "ck_indexerstatus_block_non_negative",
                "indexerstatus", blockCheck);
        ensureCheckConstraint(connection, "ck_indexerstatus_state", "indexerstatus",
                "\"status\" IN ('SYNCING', 'LAG', 'ERROR')");
        ensureIndex(connection, "idx_indexerstatus_last_processed_block", "indexerstatus",
                "lastProcessedBlock");
        ensureForeignKey(connection, "fk_indexerstatus_block", "indexerstatus",
                "lastProcessedBlock", "block", "blockNumber", "SET NULL");
    }

    private static <T extends BaseEntity> void initializeParent(Connection connection, Class<T> parentClass) {
        try (JdbcDataProvider<T> provider = new JdbcDataProvider<>(parentClass, connection, false)) {
            provider.initDataSource();
        }
    }

    private static void backfillAddresses(Connection connection, String sourceTable, String column,
                                          boolean contract) throws SQLException {
        String sql = "INSERT INTO \"address\" (\"address\", \"contract\", \"createdDate\") "
                + "SELECT DISTINCT src." + quote(column) + ", " + (contract ? "TRUE" : "FALSE")
                + ", CURRENT_TIMESTAMP FROM " + quote(sourceTable) + " src "
                + "WHERE src." + quote(column) + " IS NOT NULL "
                + "AND NOT EXISTS (SELECT 1 FROM \"address\" a WHERE a.\"address\" = src."
                + quote(column) + ")";
        int inserted = executeUpdate(connection, sql);
        if (contract) {
            String update = "UPDATE \"address\" SET \"contract\" = TRUE WHERE \"address\" IN "
                    + "(SELECT DISTINCT " + quote(column) + " FROM " + quote(sourceTable)
                    + " WHERE " + quote(column) + " IS NOT NULL)";
            executeUpdate(connection, update);
        }
        log.debug("backfillAddresses[1]: source=" + sourceTable + "." + column
                + ", contract=" + contract + ", inserted=" + inserted);
    }

    private static void fillTransferContractFromToken(Connection connection) throws SQLException {
        String sql = "UPDATE \"tokentransfer\" tt SET \"contractAddress\" = k.\"contractAddress\" "
                + "FROM \"token\" k WHERE tt.\"contractAddress\" IS NULL AND tt.\"tokenId\" = k.\"id\"";
        int updated = executeUpdate(connection, sql);
        if (updated > 0) {
            log.info("fillTransferContractFromToken[1]: restored contractAddress for "
                    + updated + " transfers.");
        }
    }

    private static void backfillTokens(Connection connection) throws SQLException {
        String sql = "INSERT INTO \"token\" (\"contractAddress\", \"createdDate\") "
                + "SELECT DISTINCT tt.\"contractAddress\", CURRENT_TIMESTAMP "
                + "FROM \"tokentransfer\" tt WHERE tt.\"contractAddress\" IS NOT NULL "
                + "AND NOT EXISTS (SELECT 1 FROM \"token\" k "
                + "WHERE k.\"contractAddress\" = tt.\"contractAddress\")";
        int inserted = executeUpdate(connection, sql);
        log.debug("backfillTokens[1]: inserted=" + inserted);
    }

    private static void synchronizeTransferTokenIds(Connection connection) throws SQLException {
        String sql = "UPDATE \"tokentransfer\" tt SET \"tokenId\" = k.\"id\" FROM \"token\" k "
                + "WHERE tt.\"contractAddress\" = k.\"contractAddress\" "
                + "AND (tt.\"tokenId\" IS NULL OR tt.\"tokenId\" <> k.\"id\")";
        int updated = executeUpdate(connection, sql);
        log.debug("synchronizeTransferTokenIds[1]: updated=" + updated);
    }

    private static void ensureNullable(Connection connection, String table, String column)
            throws SQLException {
        String sql = "SELECT is_nullable FROM information_schema.columns "
                + "WHERE table_schema = current_schema() AND table_name = ? AND column_name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, table);
            statement.setString(2, column);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next() && "YES".equalsIgnoreCase(resultSet.getString(1))) {
                    return;
                }
            }
        }
        execute(connection, "ALTER TABLE " + quote(table) + " ALTER COLUMN " + quote(column)
                + " DROP NOT NULL");
        log.debug("ensureNullable[1]: " + table + "." + column + " is nullable.");
    }

    private static void ensureNotNull(Connection connection, String table, String column)
            throws SQLException {
        String sql = "SELECT is_nullable FROM information_schema.columns "
                + "WHERE table_schema = current_schema() AND table_name = ? AND column_name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, table);
            statement.setString(2, column);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next() && "NO".equalsIgnoreCase(resultSet.getString(1))) {
                    return;
                }
            }
        }
        execute(connection, "ALTER TABLE " + quote(table) + " ALTER COLUMN " + quote(column)
                + " SET NOT NULL");
        log.debug("ensureNotNull[1]: " + table + "." + column + " is NOT NULL.");
    }

    private static void ensureUniqueConstraint(Connection connection, String constraintName,
                                               String table, String... columns) throws SQLException {
        if (constraintExists(connection, table, constraintName)) {
            return;
        }
        List<String> columnList = List.of(columns);
        assertUnique(connection, table, columnList, constraintName);
        String sql = "ALTER TABLE " + quote(table) + " ADD CONSTRAINT " + quote(constraintName)
                + " UNIQUE (" + columnList.stream().map(RelationalSchemaManager::quote)
                .collect(Collectors.joining(", ")) + ")";
        execute(connection, sql);
        log.debug("ensureUniqueConstraint[1]: constraint " + constraintName + " ready.");
    }

    private static void ensureIndex(Connection connection, String indexName, String table,
                                    String... columns) throws SQLException {
        String columnList = List.of(columns).stream().map(RelationalSchemaManager::quote)
                .collect(Collectors.joining(", "));
        String sql = "CREATE INDEX IF NOT EXISTS " + quote(indexName) + " ON " + quote(table)
                + " (" + columnList + ")";
        execute(connection, sql);
    }

    private static void assertUnique(Connection connection, String table, List<String> columns,
                                     String indexName) throws SQLException {
        String columnList = columns.stream().map(RelationalSchemaManager::quote)
                .collect(Collectors.joining(", "));
        String sql = "SELECT " + columnList + ", COUNT(*) FROM " + quote(table)
                + " GROUP BY " + columnList + " HAVING COUNT(*) > 1 LIMIT 1";
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                log.error("assertUnique[1]: error - duplicate values while creating " + indexName);
                throw new DataProviderException("Cannot create unique constraint " + indexName
                        + ": duplicate values in table " + table + " by columns " + columns);
            }
        }
    }

    private static void ensureForeignKey(Connection connection, String constraintName,
                                         String childTable, String childColumn,
                                         String parentTable, String parentColumn,
                                         String onDelete) throws SQLException {
        if (constraintExists(connection, childTable, constraintName)) {
            return;
        }
        String sql = "ALTER TABLE " + quote(childTable) + " ADD CONSTRAINT " + quote(constraintName)
                + " FOREIGN KEY (" + quote(childColumn) + ") REFERENCES " + quote(parentTable)
                + " (" + quote(parentColumn) + ") ON DELETE " + onDelete;
        execute(connection, sql);
        log.debug("ensureForeignKey[1]: constraint " + constraintName + " ready.");
    }

    private static void ensureCheckConstraint(Connection connection, String constraintName,
                                              String table, String expression) throws SQLException {
        if (constraintExists(connection, table, constraintName)) {
            return;
        }
        String sql = "ALTER TABLE " + quote(table) + " ADD CONSTRAINT " + quote(constraintName)
                + " CHECK (" + expression + ")";
        execute(connection, sql);
        log.debug("ensureCheckConstraint[1]: constraint " + constraintName + " ready.");
    }

    private static boolean constraintExists(Connection connection, String table,
                                            String constraintName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.table_constraints "
                + "WHERE table_schema = current_schema() AND table_name = ? "
                + "AND constraint_name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, table);
            statement.setString(2, constraintName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getLong(1) > 0;
            }
        }
    }

    private static String constraintDefinition(Connection connection, String table,
                                               String constraintName) throws SQLException {
        String sql = "SELECT pg_get_constraintdef(c.oid) FROM pg_constraint c "
                + "JOIN pg_class t ON t.oid = c.conrelid "
                + "JOIN pg_namespace n ON n.oid = t.relnamespace "
                + "WHERE n.nspname = current_schema() AND t.relname = ? AND c.conname = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, table);
            statement.setString(2, constraintName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
    }

    private static boolean checkDefinitionMatches(String definition, String expression) {
        String actual = normalizeSql(definition);
        if (actual.startsWith("check")) {
            actual = actual.substring("check".length());
        }
        return actual.equals(normalizeSql(expression));
    }

    private static String normalizeSql(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[\\s\"()]", "");
    }

    private static long queryLong(Connection connection, String sql) throws SQLException {
        log.debug("queryLong[1]: " + sql);
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        log.debug("execute[1]: " + sql);
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static int executeUpdate(Connection connection, String sql) throws SQLException {
        log.debug("executeUpdate[1]: " + sql);
        try (Statement statement = connection.createStatement()) {
            return statement.executeUpdate(sql);
        }
    }

    private static String tableName(Class<? extends BaseEntity> entityClass) {
        return entityClass.getSimpleName().toLowerCase(Locale.ROOT);
    }

    private static String quote(String identifier) {
        return '"' + identifier + '"';
    }
}
