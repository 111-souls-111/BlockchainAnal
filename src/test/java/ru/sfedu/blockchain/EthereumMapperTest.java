package ru.sfedu.blockchain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.eth.EthereumMapper;
import ru.sfedu.blockchain.eth.RpcException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class EthereumMapperTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private final EthereumMapper mapper = new EthereumMapper();

    private JsonNode blockJson() throws Exception {
        String json = new String(Files.readAllBytes(
                Paths.get("src/test/resources/eth/block.json")), StandardCharsets.UTF_8);
        return JSON.readTree(json);
    }

    private JsonNode logsJson() throws Exception {
        String json = new String(Files.readAllBytes(
                Paths.get("src/test/resources/eth/logs.json")), StandardCharsets.UTF_8);
        return JSON.readTree(json);
    }

    @Test
    public void testMapBlock() throws Exception {
        Block block = mapper.mapBlock(blockJson());

        assertEquals(Long.valueOf(16), block.getBlockNumber());
        assertEquals("0xblockhash", block.getBlockHash());
        assertEquals("0xparenthash", block.getParentHash());
        assertEquals(LocalDateTime.of(2024, 1, 1, 0, 0), block.getTimestamp());
        assertEquals(Integer.valueOf(2), block.getTxCount());
        System.out.println("Смапленный блок: " + block);
    }

    @Test
    public void testMapTransactionsSkipsHashesOnly() throws Exception {
        List<Transaction> transactions = mapper.mapTransactions(blockJson());

        assertEquals(1, transactions.size());
        Transaction transaction = transactions.get(0);
        assertEquals("0xtx1", transaction.getTxHash());
        assertEquals(Long.valueOf(16), transaction.getBlockNumber());
        assertEquals("0xfrom", transaction.getFromAddress());
        assertEquals("0xto", transaction.getToAddress());
        assertEquals(0, new BigDecimal("1000000000000000000")
                .compareTo(transaction.getValue()));
        assertEquals(LocalDateTime.of(2024, 1, 1, 0, 0), transaction.getTimestamp());
        assertNull(transaction.getStatus());
    }

    @Test
    public void testMapTransactionWithOnlyHash() throws Exception {
        JsonNode node = JSON.readTree("{\"hash\":\"0xminimal\"}");

        Transaction transaction = mapper.mapTransaction(node, null);

        assertEquals("0xminimal", transaction.getTxHash());
        assertNull(transaction.getBlockNumber());
        assertNull(transaction.getFromAddress());
        assertNull(transaction.getToAddress());
        assertNull(transaction.getValue());
        assertNull(transaction.getTimestamp());
        assertNull(transaction.getStatus());
    }

    @Test
    public void testMapTransactionWithoutToAddress() throws Exception {
        JsonNode node = JSON.readTree("{\"hash\":\"0xcreate\",\"value\":\"0x1\"}");

        Transaction transaction = mapper.mapTransaction(node, null);

        assertNull(transaction.getToAddress());
        assertEquals(BigDecimal.ONE, transaction.getValue());
        assertNull(transaction.getBlockNumber());
    }

    @Test
    public void testMapLogs() throws Exception {
        List<JsonNode> nodes = new java.util.ArrayList<>();
        logsJson().forEach(nodes::add);

        List<LogEvent> events = mapper.mapLogs(nodes);

        assertEquals(2, events.size());
        assertEquals("0xtx1", events.get(0).getTxHash());
        assertEquals("0xcontract", events.get(0).getContractAddress());
        assertEquals(EthereumMapper.ERC20_TRANSFER_TOPIC, events.get(0).getEventSignature());
        assertEquals("0x64", events.get(0).getData());
    }

    @Test
    public void testMapTokenTransfers() throws Exception {
        List<JsonNode> nodes = new java.util.ArrayList<>();
        logsJson().forEach(nodes::add);

        List<TokenTransfer> transfers = mapper.mapTokenTransfers(nodes);

        assertEquals(1, transfers.size());
        TokenTransfer transfer = transfers.get(0);
        assertEquals("0xtx1", transfer.getTxHash());
        assertEquals("0xcontract", transfer.getContractAddress());
        assertEquals("0x1111111111111111111111111111111111111111", transfer.getFromAddress());
        assertEquals("0x2222222222222222222222222222222222222222", transfer.getToAddress());
        assertEquals(BigDecimal.valueOf(100), transfer.getAmount());
        assertNull(transfer.getTokenId());
    }

    @Test
    public void testIsTransferLog() throws Exception {
        List<JsonNode> nodes = new java.util.ArrayList<>();
        logsJson().forEach(nodes::add);

        assertTrue(mapper.isTransferLog(nodes.get(0)));
        assertFalse(mapper.isTransferLog(nodes.get(1)));
        assertFalse(mapper.isTransferLog(null));
    }

    @Test
    public void testErc721TransferLogSupported() throws Exception {
        String from = "0x" + "0".repeat(24) + "a".repeat(40);
        String to = "0x" + "0".repeat(24) + "b".repeat(40);
        JsonNode erc721 = JSON.readTree("{\"address\":\"0xnft\",\"topics\":[\""
                + EthereumMapper.ERC20_TRANSFER_TOPIC + "\",\"" + from + "\",\""
                + to + "\",\"0x1\"],"
                + "\"data\":\"0x\",\"transactionHash\":\"0xtx\"}");
        List<JsonNode> nodes = Collections.singletonList(erc721);

        assertTrue(mapper.isTransferLog(erc721));
        List<TokenTransfer> transfers = mapper.mapTokenTransfers(nodes);
        assertEquals(1, transfers.size());
        TokenTransfer transfer = transfers.get(0);
        assertEquals("0x" + "a".repeat(40), transfer.getFromAddress());
        assertEquals("0x" + "b".repeat(40), transfer.getToAddress());
        assertEquals(BigDecimal.ONE, transfer.getAmount());
        assertEquals("0xnft", transfer.getContractAddress());
        assertNull(transfer.getTokenId());
    }

    @Test
    public void testTransferLogWithoutDataIsSkipped() throws Exception {
        JsonNode noData = JSON.readTree("{\"address\":\"0xtoken\",\"topics\":[\""
                + EthereumMapper.ERC20_TRANSFER_TOPIC + "\",\"0xfrom\",\"0xto\"],"
                + "\"transactionHash\":\"0xtx\"}");
        JsonNode emptyData = JSON.readTree("{\"address\":\"0xtoken\",\"topics\":[\""
                + EthereumMapper.ERC20_TRANSFER_TOPIC + "\",\"0xfrom\",\"0xto\"],"
                + "\"data\":\"0x\",\"transactionHash\":\"0xtx\"}");

        assertFalse(mapper.isTransferLog(noData));
        assertFalse(mapper.isTransferLog(emptyData));
    }

    @Test
    public void testApplyReceiptSuccess() {
        Transaction transaction = new Transaction("0xtx1", BigDecimal.TEN);
        JsonNode receipt = JSON.createObjectNode().put("status", "0x1");

        mapper.applyReceipt(transaction, receipt);

        assertEquals(Boolean.TRUE, transaction.getStatus());
    }

    @Test
    public void testApplyReceiptFailure() {
        Transaction transaction = new Transaction("0xtx1", BigDecimal.TEN);
        JsonNode receipt = JSON.createObjectNode().put("status", "0x0");

        mapper.applyReceipt(transaction, receipt);

        assertEquals(Boolean.FALSE, transaction.getStatus());
    }

    @Test
    public void testMapBlockWithoutTransactions() throws Exception {
        JsonNode node = JSON.readTree("{\"number\":\"0x1\",\"hash\":\"0xh\","
                + "\"parentHash\":\"0xp\",\"timestamp\":\"0x0\"}");

        Block block = mapper.mapBlock(node);

        assertEquals(Integer.valueOf(0), block.getTxCount());
        assertEquals(Long.valueOf(1), block.getBlockNumber());
    }

    @Test(expected = RpcException.class)
    public void testMapBlockNull() {
        mapper.mapBlock(null);
    }

    @Test(expected = RpcException.class)
    public void testMapBlockWithoutNumber() throws Exception {
        mapper.mapBlock(JSON.readTree("{\"hash\":\"0xh\"}"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testMapLogsNull() {
        mapper.mapLogs(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testMapTokenTransfersNull() {
        mapper.mapTokenTransfers(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testApplyReceiptNullTransaction() {
        mapper.applyReceipt(null, JSON.createObjectNode());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testApplyReceiptNullReceipt() {
        mapper.applyReceipt(new Transaction(), null);
    }

    @Test
    public void testMapLogsFromEmptyList() {
        assertEquals(Collections.emptyList(), mapper.mapLogs(Collections.emptyList()));
        assertEquals(Collections.emptyList(), mapper.mapTokenTransfers(Collections.emptyList()));
    }
}
