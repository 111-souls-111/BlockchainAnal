package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;
import ru.sfedu.blockchain.cli.CliArguments;
import ru.sfedu.blockchain.cli.CliEntities;
import ru.sfedu.blockchain.cli.CliUsageException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CliEntitiesTest {

    @Test
    public void testResolveAliases() {
        assertEquals(Block.class, CliEntities.resolve("Block"));
        assertEquals(Transaction.class, CliEntities.resolve("tx"));
        assertEquals(Address.class, CliEntities.resolve("ADDRESS"));
        assertEquals(TokenTransfer.class, CliEntities.resolve("token_transfer"));
        assertEquals(IndexerStatus.class, CliEntities.resolve("indexer-status"));
    }

    @Test(expected = CliUsageException.class)
    public void testResolveNull() {
        CliEntities.resolve(null);
    }

    @Test(expected = CliUsageException.class)
    public void testResolveBlank() {
        CliEntities.resolve("  ");
    }

    @Test(expected = CliUsageException.class)
    public void testResolveUnknown() {
        CliEntities.resolve("account");
    }

    @Test
    public void testNewInstancePositive() {
        Block block = CliEntities.newInstance(Block.class);

        assertNotNull(block);
        assertTrue(block instanceof BaseEntity);
    }

    @Test(expected = CliUsageException.class)
    public void testNewInstanceAbstractEntityNegative() {
        CliEntities.newInstance(BaseEntity.class);
    }

    @Test
    public void testParseFieldsPositive() {
        CliArguments arguments = CliArguments.parse(new String[]{
                "--args", "blockNumber=10,blockHash=0xabc",
                "--arg", "txCount=2", "--field", "parentHash=0xparent"});

        Map<String, String> fields = CliEntities.parseFields(arguments);

        assertEquals("10", fields.get("blockNumber"));
        assertEquals("0xabc", fields.get("blockHash"));
        assertEquals("2", fields.get("txCount"));
        assertEquals("0xparent", fields.get("parentHash"));
    }

    @Test(expected = CliUsageException.class)
    public void testParseFieldsMissingEquals() {
        CliEntities.parseFields(CliArguments.parse(new String[]{"--args", "blockNumber"}));
    }

    @Test(expected = CliUsageException.class)
    public void testParseFieldsBlankName() {
        CliEntities.parseFields(CliArguments.parse(new String[]{"--args", "=1"}));
    }

    @Test(expected = CliUsageException.class)
    public void testParseFieldsIdRejected() {
        CliEntities.parseFields(CliArguments.parse(new String[]{"--args", "id=1"}));
    }

    @Test(expected = CliUsageException.class)
    public void testParseFieldsEmpty() {
        CliEntities.parseFields(CliArguments.parse(new String[]{"--provider", "csv"}));
    }

    @Test
    public void testApplyPositiveAllSupportedTypes() {
        Block block = new Block();
        Map<String, String> blockFields = Map.of(
                "blockNumber", "15",
                "blockHash", "0xhash",
                "timestamp", "2026-02-03 04:05:06",
                "txCount", "7");
        CliEntities.apply(block, blockFields);
        assertEquals(Long.valueOf(15), block.getBlockNumber());
        assertEquals("0xhash", block.getBlockHash());
        assertEquals(LocalDateTime.of(2026, 2, 3, 4, 5, 6), block.getTimestamp());
        assertEquals(Integer.valueOf(7), block.getTxCount());

        Transaction transaction = CliEntities.newInstance(Transaction.class);
        CliEntities.apply(transaction, Map.of("value", "12.500000"));
        assertEquals(0, new BigDecimal("12.5").compareTo(transaction.getValue()));

        Address address = CliEntities.newInstance(Address.class);
        CliEntities.apply(address, Map.of("contract", "true"));
        assertEquals(Boolean.TRUE, address.getContract());

        Anomaly anomaly = CliEntities.newInstance(Anomaly.class);
        CliEntities.apply(anomaly, Map.of("entityType", "address",
                "anomalyType", "high-frequency", "description", "many"));
        assertEquals(EntityType.ADDRESS, anomaly.getEntityType());
        assertEquals(AnomalyType.HIGH_FREQUENCY, anomaly.getAnomalyType());
        assertEquals("many", anomaly.getDescription());

        Anomaly transactionAnomaly = CliEntities.newInstance(Anomaly.class);
        CliEntities.apply(transactionAnomaly, Map.of("entityType", "transaction",
                "entityId", "0xtx", "anomalyType", "suspicious-volume",
                "description", "large value"));
        assertEquals(EntityType.TRANSACTION, transactionAnomaly.getEntityType());
        assertEquals("0xtx", transactionAnomaly.getTransactionTxHash());

        TokenTransfer transfer = CliEntities.newInstance(TokenTransfer.class);
        CliEntities.apply(transfer, Map.of("amount", "100000000000000000000",
                "fromAddress", "0xfrom"));
        assertEquals(0, new BigDecimal("100000000000000000000")
                .compareTo(transfer.getAmount()));
        assertEquals("0xfrom", transfer.getFromAddress());

        IndexerStatus status = CliEntities.newInstance(IndexerStatus.class);
        CliEntities.apply(status, Map.of("lastProcessedBlock", "4", "status", "syncing"));
        assertEquals(Long.valueOf(4), status.getLastProcessedBlock());
        assertEquals(ru.sfedu.blockchain.beans.enums.IndexerState.SYNCING, status.getStatus());
    }

    @Test(expected = CliUsageException.class)
    public void testApplyUnknownField() {
        CliEntities.apply(new Block(), Map.of("unknownField", "1"));
    }

    @Test(expected = CliUsageException.class)
    public void testApplyIdFieldRejected() {
        CliEntities.apply(new Block(), Map.of("id", "1"));
    }

    @Test(expected = CliUsageException.class)
    public void testApplyInvalidNumber() {
        CliEntities.apply(new Block(), Map.of("blockNumber", "abc"));
    }

    @Test(expected = CliUsageException.class)
    public void testApplyInvalidBoolean() {
        CliEntities.apply(new Address(), Map.of("contract", "maybe"));
    }

    @Test(expected = CliUsageException.class)
    public void testApplyInvalidDateTime() {
        CliEntities.apply(new Block(), Map.of("timestamp", "yesterday"));
    }

    @Test(expected = CliUsageException.class)
    public void testApplyInvalidEnum() {
        CliEntities.apply(new Anomaly(), Map.of("entityType", "planet"));
    }
}
