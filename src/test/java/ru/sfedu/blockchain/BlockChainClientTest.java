package ru.sfedu.blockchain;

import org.junit.Test;
import static org.junit.Assert.*;

public class BlockChainClientTest {

    @Test
    public void testConstructorAndLogging() {
        BlockchainClient client = new BlockchainClient();
        assertNotNull(client);
    }

    @Test
    public void testValidateAndFindBlockPositive() {
        BlockchainClient client = new BlockchainClient();
        String validHash = "0xabc123";

        String result = client.validateAndFindBlock(validHash);

        assertNotNull(result);
        assertTrue(result.contains(validHash));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testValidateAndFindBlockNegativeEmpty() {
        BlockchainClient client = new BlockchainClient();
        client.validateAndFindBlock("");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testValidateAndFindBlockNegativeNull() {
        BlockchainClient client = new BlockchainClient();
        client.validateAndFindBlock(null);
    }
}
