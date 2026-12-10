package ru.sfedu.blockchain;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import ru.sfedu.blockchain.config.ConfigException;
import ru.sfedu.blockchain.eth.EthereumConfig;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class EthereumConfigTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @After
    public void tearDown() {
        System.clearProperty(Constants.ETH_RPC_URL_PROPERTY);
        System.clearProperty(Constants.ETH_CHAIN_ID_PROPERTY);
        System.clearProperty(Constants.ETH_START_BLOCK_PROPERTY);
        System.clearProperty(Constants.ETH_BATCH_SIZE_PROPERTY);
        System.clearProperty(Constants.ETH_TIMEOUT_SECONDS_PROPERTY);
    }

    private File configFile(String... lines) throws IOException {
        File file = temporaryFolder.newFile("eth.properties");
        Files.write(file.toPath(), Arrays.asList(lines), StandardCharsets.UTF_8);
        return file;
    }

    @Test
    public void testLoadDefaultConfig() {
        EthereumConfig config = EthereumConfig.load();

        assertEquals(Constants.DEFAULT_ETH_RPC_URL, config.getRpcUrl());
        assertEquals(Constants.DEFAULT_ETH_CHAIN_ID, config.getChainId());
        assertEquals(Constants.DEFAULT_ETH_START_BLOCK, config.getStartBlock());
        assertEquals(Constants.DEFAULT_ETH_BATCH_SIZE, config.getBatchSize());
        assertEquals(Constants.DEFAULT_ETH_TIMEOUT_SECONDS, config.getTimeoutSeconds());
        System.out.println("Конфигурация Ethereum по умолчанию: " + config);
    }

    @Test
    public void testLoadFromConfigFile() throws IOException {
        File file = configFile(
                "settings.eth.rpc.url=http://localhost:8545",
                "settings.eth.chain.id=5",
                "settings.eth.start.block=100",
                "settings.eth.batch.size=25",
                "settings.eth.timeout.seconds=7");

        EthereumConfig config = EthereumConfig.load(file.getAbsolutePath());

        assertEquals("http://localhost:8545", config.getRpcUrl());
        assertEquals(5, config.getChainId());
        assertEquals(100, config.getStartBlock());
        assertEquals(25, config.getBatchSize());
        assertEquals(7, config.getTimeoutSeconds());
    }

    @Test
    public void testJvmPropertiesOverrideConfigFile() {
        System.setProperty(Constants.ETH_RPC_URL_PROPERTY, "https://example.org/rpc");
        System.setProperty(Constants.ETH_CHAIN_ID_PROPERTY, "11155111");
        System.setProperty(Constants.ETH_START_BLOCK_PROPERTY, "42");
        System.setProperty(Constants.ETH_BATCH_SIZE_PROPERTY, "3");
        System.setProperty(Constants.ETH_TIMEOUT_SECONDS_PROPERTY, "9");

        EthereumConfig config = EthereumConfig.load();

        assertEquals("https://example.org/rpc", config.getRpcUrl());
        assertEquals(11155111, config.getChainId());
        assertEquals(42, config.getStartBlock());
        assertEquals(3, config.getBatchSize());
        assertEquals(9, config.getTimeoutSeconds());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidUrl() throws IOException {
        File file = configFile("settings.eth.rpc.url=ftp://localhost/rpc");
        EthereumConfig.load(file.getAbsolutePath());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testUrlWithoutHost() throws IOException {
        File file = configFile("settings.eth.rpc.url=http://");
        EthereumConfig.load(file.getAbsolutePath());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNonNumericChainId() throws IOException {
        File file = configFile("settings.eth.chain.id=mainnet");
        EthereumConfig.load(file.getAbsolutePath());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNegativeStartBlock() throws IOException {
        File file = configFile("settings.eth.start.block=-1");
        EthereumConfig.load(file.getAbsolutePath());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testZeroBatchSize() throws IOException {
        File file = configFile("settings.eth.batch.size=0");
        EthereumConfig.load(file.getAbsolutePath());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testZeroTimeout() throws IOException {
        File file = configFile("settings.eth.timeout.seconds=0");
        EthereumConfig.load(file.getAbsolutePath());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEmptyConfigPath() {
        EthereumConfig.load("   ");
    }

    @Test(expected = ConfigException.class)
    public void testMissingConfigFile() {
        EthereumConfig.load("missing-eth-environment.properties");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testValidateWithoutUrl() {
        EthereumConfig config = new EthereumConfig(null, 1, 0, 10, 20);
        config.validate();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testValidateNonPositiveChainId() {
        EthereumConfig config = new EthereumConfig("https://example.org", 0, 0, 10, 20);
        config.validate();
    }
}
