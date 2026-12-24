package ru.sfedu.blockchain.eth;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Преобразование JSON-ответов Ethereum в сущности предметной области.
 */
public class EthereumMapper {

    private static final Logger log = Logger.getLogger(EthereumMapper.class);

    public static final String ERC20_TRANSFER_TOPIC =
            "0xddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef";

    /**
     * Преобразует JSON-узел блока Ethereum в сущность Block.
     *
     * @param node JSON-узел ответа eth_getBlockByNumber
     * @return сущность блока.
     */
    public Block mapBlock(JsonNode node) {
        requireObject(node, "block");
        Block block = new Block();
        block.setBlockNumber(EthereumHex.toLong(text(node, "number")));
        block.setBlockHash(text(node, "hash"));
        block.setParentHash(text(node, "parentHash"));
        block.setTimestamp(EthereumHex.toDateTime(text(node, "timestamp")));

        JsonNode transactions = node.get("transactions");
        block.setTxCount(transactions != null && transactions.isArray() ? transactions.size() : 0);
        log.debug("mapBlock[1]: mapped block " + block.getBlockNumber());
        return block;
    }

    /**
     * Преобразует список транзакций из JSON-узла блока в сущности Transaction.
     *
     * @param blockNode JSON-узел блока с массивом transactions
     * @return список транзакций блока.
     */
    public List<Transaction> mapTransactions(JsonNode blockNode) {
        requireObject(blockNode, "block");
        List<Transaction> transactions = new ArrayList<>();
        JsonNode items = blockNode.get("transactions");
        if (items == null || !items.isArray()) {
            log.debug("mapTransactions[1]: block has no transactions.");
            return transactions;
        }

        LocalDateTime blockTimestamp = EthereumHex.toDateTime(text(blockNode, "timestamp"));
        for (JsonNode item : items) {
            if (item.isObject()) {
                transactions.add(mapTransaction(item, blockTimestamp));
            }
        }
        log.debug("mapTransactions[2]: mapped transactions = " + transactions.size());
        return transactions;
    }

    /**
     * Преобразует JSON-узел транзакции в сущность Transaction.
     *
     * @param node JSON-узел транзакции
     * @param blockTimestamp временная метка блока для транзакции
     * @return сущность транзакции.
     */
    public Transaction mapTransaction(JsonNode node, LocalDateTime blockTimestamp) {
        requireObject(node, "transaction");
        Transaction transaction = new Transaction();
        transaction.setTxHash(text(node, "hash"));
        optionalLong(node, "blockNumber").ifPresent(transaction::setBlockNumber);
        optionalText(node, "from").ifPresent(transaction::setFromAddress);
        optionalText(node, "to").ifPresent(transaction::setToAddress);
        optionalDecimal(node, "value").ifPresent(transaction::setValue);
        if (blockTimestamp != null) {
            transaction.setTimestamp(blockTimestamp);
        } else {
            optionalDateTime(node, "blockTimestamp").ifPresent(transaction::setTimestamp);
        }
        log.debug("mapTransaction[1]: mapped transaction " + transaction.getTxHash());
        return transaction;
    }

    /**
     * Преобразует JSON-логи квитанций в сущности LogEvent.
     *
     * @param logs список JSON-узлов логов
     * @return список событий журнала.
     */
    public List<LogEvent> mapLogs(List<JsonNode> logs) {
        if (logs == null) {
            log.error("mapLogs[1]: error - logs cannot be null.");
            throw new IllegalArgumentException("Logs cannot be null");
        }
        List<LogEvent> events = new ArrayList<>();
        for (JsonNode item : logs) {
            requireObject(item, "log");
            LogEvent event = new LogEvent();
            optionalText(item, "transactionHash").ifPresent(event::setTxHash);
            optionalText(item, "address").ifPresent(event::setContractAddress);
            JsonNode topics = item.get("topics");
            if (topics != null && topics.isArray() && topics.size() > 0) {
                event.setEventSignature(topics.get(0).asText());
            }
            optionalText(item, "data").ifPresent(event::setData);
            events.add(event);
        }
        log.debug("mapLogs[2]: mapped logs = " + events.size());
        return events;
    }

    /**
     * Выделяет переводы токенов ERC-20 и ERC-721 из логов и преобразует их в сущности.
     *
     * @param logs список JSON-узлов логов
     * @return список переводов токенов.
     */
    public List<TokenTransfer> mapTokenTransfers(List<JsonNode> logs) {
        if (logs == null) {
            log.error("mapTokenTransfers[1]: error - logs cannot be null.");
            throw new IllegalArgumentException("Logs cannot be null");
        }
        List<TokenTransfer> transfers = new ArrayList<>();
        for (JsonNode item : logs) {
            if (!isTransferLog(item)) {
                continue;
            }
            JsonNode topics = item.get("topics");
            TokenTransfer transfer = new TokenTransfer();
            optionalText(item, "transactionHash").ifPresent(transfer::setTxHash);
            optionalText(item, "address").ifPresent(transfer::setContractAddress);
            transfer.setFromAddress(EthereumHex.toAddress(topics.get(1).asText()));
            transfer.setToAddress(EthereumHex.toAddress(topics.get(2).asText()));
            if (topics.size() == 4) {
                transfer.setAmount(BigDecimal.ONE);
            } else {
                transfer.setAmount(EthereumHex.toBigDecimal(text(item, "data")));
            }
            transfers.add(transfer);
        }
        log.debug("mapTokenTransfers[2]: mapped transfers = " + transfers.size());
        return transfers;
    }

    /**
     * Проверяет, является ли лог событием перевода токена (Transfer) ERC-20 или ERC-721.
     *
     * @param log JSON-узел лога
     * @return true, если лог содержит сигнатуру Transfer и корректные topic/данные перевода.
     */
    public boolean isTransferLog(JsonNode log) {
        if (log == null || !log.isObject()) {
            return false;
        }
        JsonNode topics = log.get("topics");
        if (topics == null || !topics.isArray() || topics.size() < 3 || topics.size() > 4
                || !ERC20_TRANSFER_TOPIC.equalsIgnoreCase(topics.get(0).asText())) {
            return false;
        }
        for (int index = 1; index < topics.size(); index++) {
            JsonNode topic = topics.get(index);
            if (topic == null || topic.isNull() || topic.asText().isBlank()) {
                return false;
            }
        }
        JsonNode data = log.get("data");
        String value = data == null || data.isNull() ? "" : data.asText();
        if (topics.size() == 4) {
            return value.isBlank() || "0x".equalsIgnoreCase(value)
                    || (value.startsWith("0x") && value.length() > 2);
        }
        return value.startsWith("0x") && value.length() > 2;
    }

    /**
     * Дополняет транзакцию данными квитанции (статусом выполнения).
     *
     * @param transaction транзакция для обновления
     * @param receipt JSON-узел квитанции транзакции
     */
    public void applyReceipt(Transaction transaction, JsonNode receipt) {
        if (transaction == null) {
            log.error("applyReceipt[1]: error - transaction cannot be null.");
            throw new IllegalArgumentException("Transaction cannot be null");
        }
        if (receipt == null || !receipt.isObject()) {
            log.error("applyReceipt[2]: error - receipt cannot be null.");
            throw new IllegalArgumentException("Receipt cannot be null");
        }
        JsonNode status = receipt.get("status");
        if (status != null && !status.isNull()) {
            transaction.setStatus(!("0x0".equalsIgnoreCase(status.asText())));
        }
        log.debug("applyReceipt[3]: status=" + transaction.getStatus()
                + " for " + transaction.getTxHash());
    }

    private void requireObject(JsonNode node, String name) {
        if (node == null || !node.isObject()) {
            log.error("requireObject[1]: error - " + name + " JSON is missing or not an object.");
            throw new RpcException("Ethereum " + name + " JSON is missing or not an object");
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) {
            log.error("text[1]: error - field " + field + " is missing.");
            throw new RpcException("Ethereum JSON field is missing: " + field);
        }
        return value.asText();
    }

    private Optional<String> optionalText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(value.asText());
    }

    private Optional<Long> optionalLong(JsonNode node, String field) {
        return optionalText(node, field).map(EthereumHex::toLong);
    }

    private Optional<BigDecimal> optionalDecimal(JsonNode node, String field) {
        return optionalText(node, field).map(EthereumHex::toBigDecimal);
    }

    private Optional<LocalDateTime> optionalDateTime(JsonNode node, String field) {
        return optionalText(node, field).map(EthereumHex::toDateTime);
    }
}
