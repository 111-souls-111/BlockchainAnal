package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Reorganization;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;
import ru.sfedu.blockchain.beans.enums.IndexerState;
import ru.sfedu.blockchain.beans.enums.Status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class BeansModelTest {

    @Test
    public void testBaseEntityInheritance() {
        LocalDateTime created = LocalDateTime.of(2026, 1, 15, 12, 0);
        Block block = new Block(10L, "0xblock");

        assertTrue("Block должен наследоваться от BaseEntity", block instanceof BaseEntity);
        block.setId(1L);
        block.setCreatedDate(created);

        assertEquals(Long.valueOf(1L), block.getId());
        assertEquals(created, block.getCreatedDate());
        System.out.println("Block с унаследованными полями: id=" + block.getId()
                + ", createdDate=" + block.getCreatedDate());
    }

    @Test
    public void testAllBlockchainEntitiesExtendBaseEntity() {
        assertTrue(new Block() instanceof BaseEntity);
        assertTrue(new Transaction() instanceof BaseEntity);
        assertTrue(new Address() instanceof BaseEntity);
        assertTrue(new TokenTransfer() instanceof BaseEntity);
        assertTrue(new LogEvent() instanceof BaseEntity);
        assertTrue(new Token() instanceof BaseEntity);
        assertTrue(new Anomaly() instanceof BaseEntity);
        assertTrue(new Reorganization() instanceof BaseEntity);
        assertTrue(new IndexerStatus() instanceof BaseEntity);
        assertFalse("HistoryContent хранится в MongoDB отдельно",
                BaseEntity.class.isAssignableFrom(HistoryContent.class));
    }

    @Test
    public void testQueryEntitiesInheritBaseEntityFields() {
        LocalDateTime created = LocalDateTime.of(2026, 1, 15, 12, 0);
        Token token = new Token();
        token.setId(5L);
        token.setCreatedDate(created);
        Anomaly anomaly = new Anomaly();
        anomaly.setId(6L);
        Reorganization reorg = new Reorganization();
        reorg.setId(7L);
        IndexerStatus status = new IndexerStatus();
        status.setId(8L);

        assertEquals(Long.valueOf(5L), token.getId());
        assertEquals(created, token.getCreatedDate());
        assertEquals(Long.valueOf(6L), anomaly.getId());
        assertEquals(Long.valueOf(7L), reorg.getId());
        assertEquals(Long.valueOf(8L), status.getId());
    }

    @Test
    public void testBlockGettersAndSetters() {
        Block block = new Block();
        block.setBlockNumber(42L);
        block.setBlockHash("0xhash");
        block.setParentHash("0xparent");
        block.setTimestamp(LocalDateTime.of(2026, 2, 1, 10, 30));
        block.setTxCount(7);

        assertEquals(Long.valueOf(42L), block.getBlockNumber());
        assertEquals("0xhash", block.getBlockHash());
        assertEquals("0xparent", block.getParentHash());
        assertEquals(Integer.valueOf(7), block.getTxCount());
        assertNotNull(block.getTimestamp());
    }

    @Test
    public void testTransactionGettersAndSetters() {
        Transaction tx = new Transaction("0xtx", new BigDecimal("15.75"));
        tx.setValue(new BigDecimal("20.00"));
        tx.setBlockNumber(5L);
        tx.setFromAddress("0xfrom");
        tx.setToAddress("0xto");
        tx.setStatus(Boolean.TRUE);

        assertEquals("0xtx", tx.getTxHash());
        assertEquals(new BigDecimal("20.00"), tx.getValue());
        assertEquals(Long.valueOf(5L), tx.getBlockNumber());
        assertEquals("0xfrom", tx.getFromAddress());
        assertEquals("0xto", tx.getToAddress());
        assertTrue(tx.getStatus());
    }

    @Test
    public void testAddressGettersAndSetters() {
        Address address = new Address();
        address.setAddress("0xaddr");
        address.setContract(Boolean.TRUE);
        address.setBalance(new BigDecimal("100.00"));
        address.setFirstSeen(LocalDateTime.of(2026, 3, 1, 9, 0));
        address.setLastActive(LocalDateTime.of(2026, 3, 2, 9, 0));

        assertEquals("0xaddr", address.getAddress());
        assertEquals(Boolean.TRUE, address.getContract());
        assertTrue(address.isContract());
        assertEquals(new BigDecimal("100.00"), address.getBalance());
        assertNotNull(address.getFirstSeen());
        assertNotNull(address.getLastActive());
    }

    @Test
    public void testTokenTransferGettersAndSetters() {
        TokenTransfer transfer = new TokenTransfer();
        transfer.setTxHash("0xtx");
        transfer.setTokenId(1L);
        transfer.setContractAddress("0xcontract");
        transfer.setFromAddress("0xfrom");
        transfer.setToAddress("0xto");
        transfer.setAmount(new BigDecimal("2.5"));

        assertEquals("0xtx", transfer.getTxHash());
        assertEquals(Long.valueOf(1L), transfer.getTokenId());
        assertEquals("0xcontract", transfer.getContractAddress());
        assertEquals("0xfrom", transfer.getFromAddress());
        assertEquals("0xto", transfer.getToAddress());
        assertEquals(new BigDecimal("2.5"), transfer.getAmount());
    }

    @Test
    public void testLogEventGettersAndSetters() {
        LogEvent event = new LogEvent();
        event.setTxHash("0xtx");
        event.setContractAddress("0xcontract");
        event.setEventSignature("Transfer(address,address,uint256)");
        event.setData("0xdata");

        assertEquals("0xtx", event.getTxHash());
        assertEquals("0xcontract", event.getContractAddress());
        assertNotNull(event.getEventSignature());
        assertEquals("0xdata", event.getData());
    }

    @Test
    public void testTokenGettersAndSetters() {
        Token token = new Token();
        token.setTokenId(1L);
        token.setContractAddress("0xcontract");
        token.setSymbol("USDT");
        token.setName("Tether");
        token.setDecimals(6);

        assertEquals(Long.valueOf(1L), token.getTokenId());
        assertEquals("0xcontract", token.getContractAddress());
        assertEquals("USDT", token.getSymbol());
        assertEquals("Tether", token.getName());
        assertEquals(Integer.valueOf(6), token.getDecimals());
    }

    @Test
    public void testAnomalyUsesEnums() {
        Anomaly anomaly = new Anomaly();
        anomaly.setEntityType(EntityType.ADDRESS);
        anomaly.setEntityId("0xaddr");
        anomaly.setAnomalyType(AnomalyType.HIGH_FREQUENCY);
        anomaly.setDescription("Too many transfers");

        assertEquals(EntityType.ADDRESS, anomaly.getEntityType());
        assertEquals("0xaddr", anomaly.getEntityId());
        assertNull(anomaly.getTransactionTxHash());
        assertEquals(AnomalyType.HIGH_FREQUENCY, anomaly.getAnomalyType());
        assertEquals("Too many transfers", anomaly.getDescription());
    }

    @Test
    public void testAnomalyTransactionReferenceInvariant() {
        Anomaly transactionAnomaly = new Anomaly(EntityType.TRANSACTION, "0xtx",
                AnomalyType.SUSPICIOUS_VOLUME, "large value");
        assertEquals("0xtx", transactionAnomaly.getTransactionTxHash());
        transactionAnomaly.setEntityId("0xtx2");
        assertEquals("0xtx2", transactionAnomaly.getTransactionTxHash());
        transactionAnomaly.setTransactionTxHash("0xtx2");
        assertEquals("0xtx2", transactionAnomaly.getTransactionTxHash());
        try {
            transactionAnomaly.setTransactionTxHash("0xother");
            fail("Mismatched transactionTxHash must be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("must match entityId"));
        }

        Anomaly addressAnomaly = new Anomaly();
        addressAnomaly.setEntityId("0xaddr");
        addressAnomaly.setEntityType(EntityType.ADDRESS);
        assertNull(addressAnomaly.getTransactionTxHash());
        try {
            addressAnomaly.setTransactionTxHash("0xtx");
            fail("transactionTxHash must be rejected for ADDRESS anomaly");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("only for TRANSACTION"));
        }

        Anomaly changedType = new Anomaly();
        changedType.setEntityId("0xtx3");
        changedType.setEntityType(EntityType.TRANSACTION);
        assertEquals("0xtx3", changedType.getTransactionTxHash());
        changedType.setEntityType(EntityType.BLOCK);
        assertNull(changedType.getTransactionTxHash());
    }

    @Test
    public void testHistoryContentDefaults() {
        HistoryContent history = new HistoryContent();
        assertNotNull("createdDate должна заполняться автоматически", history.getCreatedDate());

        history.setId("uuid-1");
        history.setClassName("Block");
        history.setActor("system");
        history.setMethodName("saveBlock");
        history.setObject(Collections.singletonMap("blockNumber", 1L));
        history.setStatus(Status.SUCCESS);

        assertEquals("uuid-1", history.getId());
        assertEquals("Block", history.getClassName());
        assertEquals(Status.SUCCESS, history.getStatus());
        assertFalse(history.getObject().isEmpty());
    }

    @Test
    public void testReorganizationAndIndexerStatus() {
        Reorganization reorg = new Reorganization();
        reorg.setBlockNumber(100L);
        reorg.setOldHash("0xold");
        reorg.setNewHash("0xnew");
        assertEquals(Long.valueOf(100L), reorg.getBlockNumber());
        assertEquals("0xold", reorg.getOldHash());
        assertEquals("0xnew", reorg.getNewHash());

        IndexerStatus indexer = new IndexerStatus();
        indexer.setLastProcessedBlock(250L);
        indexer.setStatus(IndexerState.SYNCING);
        assertEquals(Long.valueOf(250L), indexer.getLastProcessedBlock());
        assertEquals(IndexerState.SYNCING, indexer.getStatus());
        indexer.setLastProcessedBlock(null);
        assertNull(indexer.getLastProcessedBlock());
    }

    @Test
    public void testEnumValues() {
        assertEquals(3, AnomalyType.values().length);
        assertEquals(3, EntityType.values().length);
        assertEquals(2, Status.values().length);
        assertEquals(3, IndexerState.values().length);
    }
}
