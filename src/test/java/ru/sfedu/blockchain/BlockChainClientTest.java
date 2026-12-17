package ru.sfedu.blockchain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;
import ru.sfedu.blockchain.eth.RpcException;
import ru.sfedu.blockchain.service.FileService;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class BlockChainClientTest {

    private static final String VALID_HASH =
            "0x" + "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    public void testConstructorAndLogging() {
        BlockchainClient client = new BlockchainClient();

        assertNotNull(client);
    }

    @Test
    public void testFindBlockByHashPositive() throws Exception {
        JsonNode blockJson = JSON.readTree("{\"number\":\"0x10\",\"hash\":\"" + VALID_HASH
                + "\",\"parentHash\":\"0xparent\",\"timestamp\":\"0x65f00000\","
                + "\"transactions\":[]}");
        StubRpcClient rpc = new StubRpcClient(() -> Optional.of(blockJson));
        BlockchainClient client = new BlockchainClient(new FileService(), rpc, new EthereumMapper());

        OperationResult<Block> result = client.findBlockByHash(VALID_HASH);

        assertTrue(result.isSuccess());
        assertEquals(OperationResult.ResultStatus.SUCCESS, result.getStatus());
        Block block = result.getData().get();
        assertEquals(Long.valueOf(16L), block.getBlockNumber());
        assertEquals(VALID_HASH, block.getBlockHash());
        assertEquals("0xparent", block.getParentHash());
        assertEquals(Integer.valueOf(0), block.getTxCount());
        assertEquals(VALID_HASH, rpc.lastHash);
        assertFalse(rpc.lastFullTransactions);
        System.out.println("Найден блок: " + block);
    }

    @Test
    public void testFindBlockByHashNotFound() {
        StubRpcClient rpc = new StubRpcClient(Optional::empty);
        BlockchainClient client = new BlockchainClient(new FileService(), rpc, new EthereumMapper());

        OperationResult<Block> result = client.findBlockByHash(VALID_HASH);

        assertEquals(OperationResult.ResultStatus.NOT_FOUND, result.getStatus());
        assertFalse(result.getData().isPresent());
        assertTrue(result.getMessage().contains("not found"));
        assertEquals(VALID_HASH, rpc.lastHash);
    }

    @Test
    public void testFindBlockByHashInvalidHash() {
        StubRpcClient rpc = new StubRpcClient(Optional::empty);
        BlockchainClient client = new BlockchainClient(new FileService(), rpc, new EthereumMapper());

        OperationResult<Block> result = client.findBlockByHash("0xabc123");

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertFalse(result.getData().isPresent());
        assertTrue(result.getMessage().contains("Invalid block hash"));
        assertEquals(null, rpc.lastHash);
    }

    @Test
    public void testFindBlockByHashNullHash() {
        StubRpcClient rpc = new StubRpcClient(Optional::empty);
        BlockchainClient client = new BlockchainClient(new FileService(), rpc, new EthereumMapper());

        OperationResult<Block> result = client.findBlockByHash(null);

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertTrue(result.getMessage().contains("Invalid block hash"));
        assertEquals(null, rpc.lastHash);
    }

    @Test
    public void testFindBlockByHashEmptyHash() {
        StubRpcClient rpc = new StubRpcClient(Optional::empty);
        BlockchainClient client = new BlockchainClient(new FileService(), rpc, new EthereumMapper());

        OperationResult<Block> result = client.findBlockByHash("");

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertEquals(null, rpc.lastHash);
    }

    @Test
    public void testFindBlockByHashRpcError() {
        StubRpcClient rpc = new StubRpcClient(() -> {
            throw new RpcException("node is down");
        });
        BlockchainClient client = new BlockchainClient(new FileService(), rpc, new EthereumMapper());

        OperationResult<Block> result = client.findBlockByHash(VALID_HASH);

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertFalse(result.getData().isPresent());
        assertTrue(result.getMessage().contains("node is down"));
    }

    @Test
    public void testFindBlockByHashMalformedBlock() throws Exception {
        JsonNode malformed = JSON.readTree("{\"hash\":\"" + VALID_HASH + "\"}");
        StubRpcClient rpc = new StubRpcClient(() -> Optional.of(malformed));
        BlockchainClient client = new BlockchainClient(new FileService(), rpc, new EthereumMapper());

        OperationResult<Block> result = client.findBlockByHash(VALID_HASH);

        assertEquals(OperationResult.ResultStatus.ERROR, result.getStatus());
        assertFalse(result.getData().isPresent());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullFileService() {
        new BlockchainClient(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNullMapper() {
        new BlockchainClient(new FileService(), null, null);
    }

    private static class StubRpcClient implements IEthereumRpcClient {

        private final Supplier<Optional<JsonNode>> blockResponse;
        private String lastHash;
        private boolean lastFullTransactions;

        private StubRpcClient(Supplier<Optional<JsonNode>> blockResponse) {
            this.blockResponse = blockResponse;
        }

        @Override
        public long getChainId() {
            return 1L;
        }

        @Override
        public long getBlockNumber() {
            return 0L;
        }

        @Override
        public Optional<JsonNode> getBlockByNumber(long blockNumber, boolean fullTransactions) {
            return Optional.empty();
        }

        @Override
        public Optional<JsonNode> getBlockByHash(String blockHash, boolean fullTransactions) {
            this.lastHash = blockHash;
            this.lastFullTransactions = fullTransactions;
            return blockResponse.get();
        }

        @Override
        public Optional<JsonNode> getTransactionReceipt(String transactionHash) {
            return Optional.empty();
        }

        @Override
        public List<JsonNode> getLogs(long fromBlock, long toBlock, String address) {
            return Collections.emptyList();
        }
    }
}
