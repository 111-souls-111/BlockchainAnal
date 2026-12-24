package ru.sfedu.blockchain.eth;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.log4j.Logger;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * HTTP-клиент Ethereum JSON-RPC.
 */
public class EthereumRpcClient implements IEthereumRpcClient {

    private static final Logger log = Logger.getLogger(EthereumRpcClient.class);

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final EthereumConfig config;
    private final HttpClient httpClient;
    private final AtomicLong requestId = new AtomicLong();

    /**
     * Создаёт экземпляр класса EthereumRpcClient с заданными значениями полей.
     *
     * @param config конфигурация
     */
    public EthereumRpcClient(EthereumConfig config) {
        if (config == null) {
            log.error("EthereumRpcClient[1]: error - ethereum config cannot be null.");
            throw new IllegalArgumentException("Ethereum config cannot be null");
        }
        config.validate();
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                .build();
        log.debug("EthereumRpcClient[2]: created for " + config.getRpcUrl());
    }

    /**
     * Запрашивает идентификатор сети Ethereum методом eth_chainId.
     *
     * @return идентификатор сети.
     */
    @Override
    public long getChainId() {
        log.debug("getChainId[1]: requesting chain id.");
        JsonNode result = request("eth_chainId", new ArrayList<>());
        long chainId = EthereumHex.toLong(result.asText());
        log.debug("getChainId[2]: chain id = " + chainId);
        return chainId;
    }

    /**
     * Запрашивает номер последнего блока сети методом eth_blockNumber.
     *
     * @return номер последнего блока.
     */
    @Override
    public long getBlockNumber() {
        log.debug("getBlockNumber[1]: requesting latest block number.");
        JsonNode result = request("eth_blockNumber", new ArrayList<>());
        long blockNumber = EthereumHex.toLong(result.asText());
        log.debug("getBlockNumber[2]: latest block = " + blockNumber);
        return blockNumber;
    }

    /**
     * Загружает блок по номеру методом eth_getBlockByNumber.
     *
     * @param blockNumber номер запрашиваемого блока
     * @param fullTransactions true — загружать полные транзакции, false — только хэши
     * @return Optional с JSON-узлом блока или пустой Optional, если блок не найден.
     */
    @Override
    public Optional<JsonNode> getBlockByNumber(long blockNumber, boolean fullTransactions) {
        log.debug("getBlockByNumber[1]: block=" + blockNumber + ", fullTransactions=" + fullTransactions);
        if (blockNumber < 0) {
            log.error("getBlockByNumber[2]: error - block number cannot be negative.");
            throw new IllegalArgumentException("Block number cannot be negative: " + blockNumber);
        }
        List<Object> params = new ArrayList<>();
        params.add(EthereumHex.fromLong(blockNumber));
        params.add(fullTransactions);

        JsonNode result = request("eth_getBlockByNumber", params);
        if (result.isNull()) {
            log.debug("getBlockByNumber[3]: block not found.");
            return Optional.empty();
        }
        log.debug("getBlockByNumber[4]: block found.");
        return Optional.of(result);
    }

    /**
     * Загружает блок по хэшу методом eth_getBlockByHash.
     *
     * @param blockHash хэш блока
     * @param fullTransactions true — загружать полные транзакции, false — только хэши
     * @return Optional с JSON-узлом блока или пустой Optional, если блок не найден.
     */
    @Override
    public Optional<JsonNode> getBlockByHash(String blockHash, boolean fullTransactions) {
        log.debug("getBlockByHash[1]: hash=" + blockHash + ", fullTransactions=" + fullTransactions);
        if (blockHash == null || blockHash.isBlank()) {
            log.error("getBlockByHash[2]: error - block hash cannot be null or empty.");
            throw new IllegalArgumentException("Block hash cannot be null or empty");
        }
        List<Object> params = new ArrayList<>();
        params.add(blockHash.trim());
        params.add(fullTransactions);

        JsonNode result = request("eth_getBlockByHash", params);
        if (result.isNull()) {
            log.debug("getBlockByHash[3]: block not found.");
            return Optional.empty();
        }
        log.debug("getBlockByHash[4]: block found.");
        return Optional.of(result);
    }

    /**
     * Загружает квитанцию транзакции методом eth_getTransactionReceipt.
     *
     * @param transactionHash хэш транзакции
     * @return Optional с JSON-узлом квитанции или пустой Optional.
     */
    @Override
    public Optional<JsonNode> getTransactionReceipt(String transactionHash) {
        log.debug("getTransactionReceipt[1]: transaction=" + transactionHash);
        if (transactionHash == null || transactionHash.isBlank()) {
            log.error("getTransactionReceipt[2]: error - transaction hash cannot be null or empty.");
            throw new IllegalArgumentException("Transaction hash cannot be null or empty");
        }
        List<Object> params = new ArrayList<>();
        params.add(transactionHash.trim());

        JsonNode result = request("eth_getTransactionReceipt", params);
        if (result.isNull()) {
            log.debug("getTransactionReceipt[3]: receipt not found.");
            return Optional.empty();
        }
        log.debug("getTransactionReceipt[4]: receipt found.");
        return Optional.of(result);
    }

    /**
     * Загружает логи событий в диапазоне блоков методом eth_getLogs.
     *
     * @param fromBlock начальный номер блока включительно
     * @param toBlock конечный номер блока включительно
     * @param address адрес контракта для фильтрации или null
     * @return список JSON-узлов логов.
     */
    @Override
    public List<JsonNode> getLogs(long fromBlock, long toBlock, String address) {
        log.debug("getLogs[1]: blocks " + fromBlock + ".." + toBlock + ", address=" + address);
        if (fromBlock < 0) {
            log.error("getLogs[2]: error - from block cannot be negative.");
            throw new IllegalArgumentException("From block cannot be negative: " + fromBlock);
        }
        if (toBlock < fromBlock) {
            log.error("getLogs[3]: error - to block is less than from block.");
            throw new IllegalArgumentException("To block cannot be less than from block");
        }

        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("fromBlock", EthereumHex.fromLong(fromBlock));
        filter.put("toBlock", EthereumHex.fromLong(toBlock));
        if (address != null && !address.isBlank()) {
            filter.put("address", address.trim());
        }

        List<Object> params = new ArrayList<>();
        params.add(filter);

        JsonNode result = request("eth_getLogs", params);
        if (!result.isArray()) {
            log.error("getLogs[4]: error - result is not an array.");
            throw new RpcException("eth_getLogs result is not an array");
        }

        List<JsonNode> logs = new ArrayList<>();
        result.forEach(logs::add);
        log.debug("getLogs[5]: logs = " + logs.size());
        return logs;
    }

    private JsonNode request(String method, List<Object> params) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("jsonrpc", "2.0");
        payload.put("id", requestId.incrementAndGet());
        payload.put("method", method);
        payload.put("params", params);

        String body;
        try {
            body = MAPPER.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            log.error("request[1]: error - cannot build request for " + method + ": " + ex.getMessage(), ex);
            throw new RpcException("Cannot build Ethereum RPC request: " + method, ex);
        }

        HttpRequest request = HttpRequest.newBuilder(URI.create(config.getRpcUrl()))
                .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            log.error("request[2]: error - " + method + " failed: " + ex.getMessage(), ex);
            throw new RpcException("Ethereum RPC call failed: " + method, ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.error("request[3]: error - " + method + " was interrupted.", ex);
            throw new RpcException("Ethereum RPC call was interrupted: " + method, ex);
        }

        if (response.statusCode() != 200) {
            String details = httpErrorDetails(response.body());
            log.error("request[4]: error - " + method + " returned HTTP "
                    + response.statusCode() + details);
            throw new RpcException("Ethereum RPC returned HTTP " + response.statusCode()
                    + " for method " + method + details);
        }

        JsonNode root;
        try {
            root = MAPPER.readTree(response.body());
        } catch (JsonProcessingException ex) {
            log.error("request[5]: error - invalid JSON from " + method + ": " + ex.getMessage(), ex);
            throw new RpcException("Invalid JSON from Ethereum RPC: " + method, ex);
        }
        if (root == null || !root.isObject()) {
            log.error("request[6]: error - empty JSON-RPC response from " + method);
            throw new RpcException("Empty JSON-RPC response from Ethereum RPC: " + method);
        }

        JsonNode error = root.get("error");
        if (error != null && !error.isNull()) {
            int code = error.path("code").asInt();
            String message = error.path("message").asText();
            log.error("request[7]: error - " + method + " code=" + code + ", message=" + message);
            throw new RpcException("Ethereum RPC error " + code + ": " + message, code);
        }

        JsonNode result = root.get("result");
        if (result == null) {
            log.error("request[8]: error - response has no result for " + method);
            throw new RpcException("Ethereum RPC response has no result: " + method);
        }
        return result;
    }

    private String httpErrorDetails(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        try {
            JsonNode root = MAPPER.readTree(body);
            JsonNode error = root.path("error");
            if (!error.isObject()) {
                return "";
            }
            String message = error.path("message").asText("");
            if (message.isBlank()) {
                return "";
            }
            int code = error.path("code").asInt();
            return ": " + message + " (code " + code + ")";
        } catch (JsonProcessingException ex) {
            log.debug("httpErrorDetails[1]: cannot parse error response", ex);
            return "";
        }
    }
}
