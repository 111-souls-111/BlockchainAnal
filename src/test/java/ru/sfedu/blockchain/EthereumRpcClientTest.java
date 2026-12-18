package ru.sfedu.blockchain;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import ru.sfedu.blockchain.eth.EthereumConfig;
import ru.sfedu.blockchain.eth.EthereumRpcClient;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.eth.RpcException;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EthereumRpcClientTest {

    private static final String OK = "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":\"0x10\"}";

    private HttpServer server;
    private IEthereumRpcClient client;
    private final AtomicReference<String> responseBody = new AtomicReference<>(OK);
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private final AtomicLong delayMillis = new AtomicLong(0);
    private final List<String> requests = Collections.synchronizedList(new ArrayList<>());

    @Before
    public void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.add(body);
            try {
                long delay = delayMillis.get();
                if (delay > 0) {
                    Thread.sleep(delay);
                }
                byte[] bytes = responseBody.get().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(responseStatus.get(), bytes.length);
                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(bytes);
                }
            } catch (IOException | InterruptedException ex) {
                exchange.close();
            }
        });
        server.start();
        client = new EthereumRpcClient(new EthereumConfig(
                "http://127.0.0.1:" + server.getAddress().getPort(), 1, 0, 10, 5));
    }

    @After
    public void tearDown() {
        server.stop(0);
    }

    private void respond(String body) {
        responseBody.set(body);
    }

    @Test
    public void testGetChainId() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":\"0x1\"}");

        assertEquals(1L, client.getChainId());
        assertTrue(requests.get(0).contains("eth_chainId"));
    }

    @Test
    public void testGetBlockNumber() {
        assertEquals(16L, client.getBlockNumber());
        assertTrue(requests.get(0).contains("eth_blockNumber"));
        System.out.println("Запрос к ноде: " + requests.get(0));
    }

    @Test
    public void testGetBlockByNumber() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"number\":\"0x10\"}}");

        Optional<JsonNode> block = client.getBlockByNumber(16, true);

        assertTrue(block.isPresent());
        assertEquals("0x10", block.get().get("number").asText());
        String request = requests.get(0);
        assertTrue(request.contains("eth_getBlockByNumber"));
        assertTrue(request.contains("0x10"));
        assertTrue(request.contains("true"));
    }

    @Test
    public void testGetBlockByNumberNotFound() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":null}");

        assertFalse(client.getBlockByNumber(999, false).isPresent());
    }

    @Test
    public void testGetBlockByHash() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"hash\":\"0xabc\",\"number\":\"0x10\"}}");

        Optional<JsonNode> block = client.getBlockByHash("0xabc", true);

        assertTrue(block.isPresent());
        assertEquals("0x10", block.get().get("number").asText());
        String request = requests.get(0);
        assertTrue(request.contains("eth_getBlockByHash"));
        assertTrue(request.contains("0xabc"));
        assertTrue(request.contains("true"));
    }

    @Test
    public void testGetBlockByHashNotFound() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":null}");

        assertFalse(client.getBlockByHash("0xmissing", false).isPresent());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBlankBlockHash() {
        client.getBlockByHash(" ", false);
    }

    @Test
    public void testGetTransactionReceipt() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"status\":\"0x1\"}}");

        Optional<JsonNode> receipt = client.getTransactionReceipt("0xtx");

        assertTrue(receipt.isPresent());
        assertTrue(requests.get(0).contains("eth_getTransactionReceipt"));
        assertTrue(requests.get(0).contains("0xtx"));
    }

    @Test
    public void testGetTransactionReceiptNotFound() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":null}");

        assertFalse(client.getTransactionReceipt("0xmissing").isPresent());
    }

    @Test
    public void testGetLogs() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":[{\"address\":\"0xa\"},{\"address\":\"0xb\"}]}");

        List<JsonNode> logs = client.getLogs(1, 2, "0xcontract");

        assertEquals(2, logs.size());
        String request = requests.get(0);
        assertTrue(request.contains("eth_getLogs"));
        assertTrue(request.contains("\"fromBlock\":\"0x1\""));
        assertTrue(request.contains("\"toBlock\":\"0x2\""));
        assertTrue(request.contains("\"address\":\"0xcontract\""));
    }

    @Test
    public void testGetLogsWithoutAddress() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":[]}");

        assertTrue(client.getLogs(0, 0, "  ").isEmpty());
        assertFalse(requests.get(0).contains("\"address\""));
    }

    @Test
    public void testRpcError() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"error\":{\"code\":-32000,\"message\":\"boom\"}}");

        try {
            client.getBlockNumber();
        } catch (RpcException ex) {
            assertEquals(Integer.valueOf(-32000), ex.getCode());
            assertTrue(ex.getMessage().contains("boom"));
            return;
        }
        throw new AssertionError("RpcException expected");
    }

    @Test(expected = RpcException.class)
    public void testHttpError() {
        responseStatus.set(500);
        client.getBlockNumber();
    }

    @Test
    public void testHttpErrorIncludesRpcMessage() {
        responseStatus.set(403);
        respond("{\"jsonrpc\":\"2.0\",\"id\":1,\"error\":{\"code\":-32602,"
                + "\"message\":\"Archive requests require a personal token\"}}");

        try {
            client.getLogs(19_000_000L, 19_000_001L, null);
        } catch (RpcException ex) {
            assertTrue(ex.getMessage().contains("HTTP 403"));
            assertTrue(ex.getMessage().contains("Archive requests require a personal token"));
            assertTrue(ex.getMessage().contains("-32602"));
            return;
        }
        throw new AssertionError("RpcException expected");
    }

    @Test(expected = RpcException.class)
    public void testInvalidJson() {
        respond("not a json");
        client.getBlockNumber();
    }

    @Test(expected = RpcException.class)
    public void testResponseWithoutResult() {
        respond("{\"jsonrpc\":\"2.0\",\"id\":1}");
        client.getBlockNumber();
    }

    @Test(expected = RpcException.class)
    public void testTimeout() {
        delayMillis.set(1500);
        EthereumConfig config = new EthereumConfig(
                "http://127.0.0.1:" + server.getAddress().getPort(), 1, 0, 10, 1);
        new EthereumRpcClient(config).getBlockNumber();
    }

    @Test(expected = RpcException.class)
    public void testConnectionRefused() {
        server.stop(0);
        client.getBlockNumber();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNegativeBlockNumber() {
        client.getBlockByNumber(-1, false);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBlankTransactionHash() {
        client.getTransactionReceipt(" ");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testLogsRangeIsInvalid() {
        client.getLogs(10, 5, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNegativeFromBlock() {
        client.getLogs(-1, 5, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullConfig() {
        new EthereumRpcClient(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidConfig() {
        new EthereumRpcClient(new EthereumConfig("ftp://example.org", 1, 0, 10, 5));
    }
}
