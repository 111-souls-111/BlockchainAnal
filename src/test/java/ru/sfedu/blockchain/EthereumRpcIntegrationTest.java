package ru.sfedu.blockchain;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.BeforeClass;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.eth.EthereumConfig;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.EthereumRpcClient;
import ru.sfedu.blockchain.eth.IEthereumRpcClient;

import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

public class EthereumRpcIntegrationTest {

    private static IEthereumRpcClient client;

    @BeforeClass
    public static void setUp() {
        assumeTrue("Интеграционный тест выключен. Включите -Dblockchain.eth.it=true",
                Boolean.getBoolean("blockchain.eth.it"));
        client = new EthereumRpcClient(EthereumConfig.load());
    }

    @Test
    public void testChainId() {
        assertEquals(1L, client.getChainId());
    }

    @Test
    public void testLatestBlock() {
        long latest = client.getBlockNumber();

        assertTrue(latest > 0);
        System.out.println("Последний блок Ethereum: " + latest);
    }

    @Test
    public void testLatestBlockMapping() {
        long latest = client.getBlockNumber();
        Optional<JsonNode> json = client.getBlockByNumber(latest, false);

        assertTrue(json.isPresent());
        Block block = new EthereumMapper().mapBlock(json.get());
        assertEquals(Long.valueOf(latest), block.getBlockNumber());
        assertTrue(block.getTxCount() >= 0);
        assertTrue(block.getBlockHash().startsWith("0x"));
    }
}
