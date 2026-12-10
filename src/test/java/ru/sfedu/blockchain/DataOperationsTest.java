package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Тесты generic-методов класса {@link DataOperations}.
 * System.out.println разрешён только в тестах.
 */
public class DataOperationsTest {

    // --- ТЕСТ 1: Блоки (findInList, позитивный сценарий) ---
    @Test
    public void testFindBlockInList() {
        List<Block> blocks = new ArrayList<>();
        blocks.add(new Block(100L, "0xhash100"));
        blocks.add(new Block(200L, "0xhash200"));
        blocks.add(new Block(300L, "0xhash300"));

        Optional<Block> found = DataOperations.findInList(blocks, b -> b.getBlockNumber() == 200L);
        System.out.println("Найден блок: " + found.orElse(null));

        assertTrue(found.isPresent());
        assertEquals("0xhash200", found.get().getBlockHash());
    }

    // --- ТЕСТ 2: Транзакции (findInList, позитивный сценарий) ---
    @Test
    public void testFindTransactionInList() {
        List<Transaction> txs = new ArrayList<>();
        txs.add(new Transaction("0xhash1", new BigDecimal("10.5")));
        txs.add(new Transaction("0xhash2", new BigDecimal("99.9")));

        Optional<Transaction> found = DataOperations.findInList(
                txs, t -> t.getValue().compareTo(new BigDecimal("99.9")) == 0);
        System.out.println("Найдена транзакция: " + found.orElse(null));

        assertTrue(found.isPresent());
        assertEquals("0xhash2", found.get().getTxHash());
    }

    // --- ТЕСТ 3: Адреса (convertListToMap, позитивный сценарий) ---
    @Test
    public void testConvertAddressesToMap() {
        List<Address> addresses = new ArrayList<>();
        addresses.add(new Address("0xAddr1", false));
        addresses.add(new Address("0xAddr2", true));
        addresses.add(new Address("0xAddr3", false));

        Map<String, Boolean> contractMap = DataOperations.convertListToMap(
                addresses,
                Address::getAddress,
                Address::isContract
        );
        System.out.println("Карта адресов: " + contractMap);

        assertNotNull(contractMap);
        assertEquals(3, contractMap.size());
        assertFalse(contractMap.get("0xAddr1"));
        assertTrue(contractMap.get("0xAddr2"));
    }

    // --- ТЕСТ 4: Токены (findInList, позитивный сценарий) ---
    @Test
    public void testFindTokenInList() {
        List<Token> tokens = new ArrayList<>();
        tokens.add(new Token(1L, "0xcontract1", "USDT", "Tether", 6));
        tokens.add(new Token(2L, "0xcontract2", "BTC", "Bitcoin", 8));
        tokens.add(new Token(3L, "0xcontract3", "ETH", "Ethereum", 18));

        Optional<Token> found = DataOperations.findInList(tokens, t -> "ETH".equals(t.getSymbol()));
        System.out.println("Найденный токен: " + found.orElse(null));

        assertTrue(found.isPresent());
        assertEquals("0xcontract3", found.get().getContractAddress());
    }

    // --- ТЕСТ 5: Аномалии (convertListToMap, позитивный сценарий) ---
    @Test
    public void testConvertAnomaliesToMap() {
        List<Anomaly> anomalies = new ArrayList<>();
        anomalies.add(new Anomaly(EntityType.ADDRESS, "0xAddr1",
                AnomalyType.SUSPICIOUS_VOLUME, "High volume transfer"));
        anomalies.add(new Anomaly(EntityType.TRANSACTION, "0xTx1",
                AnomalyType.MIXER_INTERACTION, "Interaction with mixer"));

        Map<String, AnomalyType> anomalyMap = DataOperations.convertListToMap(
                anomalies,
                Anomaly::getEntityId,
                Anomaly::getAnomalyType
        );
        System.out.println("Карта аномалий: " + anomalyMap);

        assertNotNull(anomalyMap);
        assertEquals(2, anomalyMap.size());
        assertEquals(AnomalyType.SUSPICIOUS_VOLUME, anomalyMap.get("0xAddr1"));
        assertEquals(AnomalyType.MIXER_INTERACTION, anomalyMap.get("0xTx1"));
    }

    // --- ТЕСТ 6: findInList, негативные и граничные сценарии ---
    @Test
    public void testFindInListNotFound() {
        List<Block> blocks = new ArrayList<>();
        blocks.add(new Block(1L, "0xaaa"));

        Optional<Block> found = DataOperations.findInList(blocks, b -> b.getBlockNumber() == 999L);
        System.out.println("Результат поиска отсутствующего блока: " + found);

        assertFalse(found.isPresent());
    }

    @Test
    public void testFindInListNullOrEmpty() {
        assertFalse(DataOperations.findInList(null, b -> true).isPresent());
        assertFalse(DataOperations.findInList(new ArrayList<>(), b -> true).isPresent());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testFindInListNullPredicate() {
        DataOperations.findInList(new ArrayList<>(), null);
    }

    // --- ТЕСТ 7: convertListToMap, негативные и граничные сценарии ---
    @Test
    public void testConvertListToMapNullOrEmpty() {
        assertTrue(DataOperations.convertListToMap(null, Object::toString, Object::toString).isEmpty());
        assertTrue(DataOperations.convertListToMap(new ArrayList<>(), Object::toString, Object::toString).isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConvertListToMapNullKeyMapper() {
        List<Block> blocks = new ArrayList<>();
        blocks.add(new Block(1L, "0xaaa"));
        DataOperations.convertListToMap(blocks, null, Block::getBlockHash);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConvertListToMapNullValueMapper() {
        List<Block> blocks = new ArrayList<>();
        blocks.add(new Block(1L, "0xaaa"));
        DataOperations.convertListToMap(blocks, Block::getBlockNumber, null);
    }
}
