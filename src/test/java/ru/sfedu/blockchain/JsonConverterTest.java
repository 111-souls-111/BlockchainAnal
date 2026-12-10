package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.util.JsonConversionException;
import ru.sfedu.blockchain.util.JsonConverter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class JsonConverterTest {

    @Test
    public void testObjectToMap() {
        Block block = new Block(7L, "0xabc");

        Map<String, Object> map = JsonConverter.objectToMap(block);

        assertEquals(7, ((Number) map.get("blockNumber")).intValue());
        assertEquals("0xabc", map.get("blockHash"));
        System.out.println("Block как Map: " + map);
    }

    @Test
    public void testObjectToJsonAndBack() {
        Transaction transaction = new Transaction("0xhash", new BigDecimal("12.75"));
        transaction.setTimestamp(LocalDateTime.of(2026, 5, 1, 10, 15));

        String json = JsonConverter.objectToJson(transaction);
        Transaction restored = JsonConverter.jsonToObject(json, Transaction.class);

        assertEquals("0xhash", restored.getTxHash());
        assertEquals(0, new BigDecimal("12.75").compareTo(restored.getValue()));
        assertEquals(transaction.getTimestamp(), restored.getTimestamp());
        System.out.println("Transaction JSON: " + json);
    }

    @Test
    public void testJsonArrayToObjectListFromMaps() {
        List<Map<String, Object>> maps = new ArrayList<>();
        maps.add(JsonConverter.objectToMap(new Block(1L, "0xa")));
        maps.add(JsonConverter.objectToMap(new Block(2L, "0xb")));

        List<Block> blocks = JsonConverter.jsonArrayToObjectList(maps, Block.class);

        assertEquals(2, blocks.size());
        assertEquals(Long.valueOf(2L), blocks.get(1).getBlockNumber());
    }

    @Test
    public void testJsonArrayToObjectListFromJson() {
        String json = "[{\"blockNumber\":1,\"blockHash\":\"0xa\"},"
                + "{\"blockNumber\":2,\"blockHash\":\"0xb\"}]";

        List<Block> blocks = JsonConverter.jsonArrayToObjectList(json, Block.class);

        assertEquals(2, blocks.size());
        assertEquals("0xa", blocks.get(0).getBlockHash());
    }

    @Test
    public void testEmptyJsonArray() {
        List<Block> blocks = JsonConverter.jsonArrayToObjectList("[]", Block.class);
        assertTrue(blocks.isEmpty());
    }

    @Test(expected = JsonConversionException.class)
    public void testObjectToMapNull() {
        JsonConverter.objectToMap(null);
    }

    @Test(expected = JsonConversionException.class)
    public void testObjectToJsonNull() {
        JsonConverter.objectToJson(null);
    }

    @Test(expected = JsonConversionException.class)
    public void testJsonToObjectNullJson() {
        JsonConverter.jsonToObject(null, Block.class);
    }

    @Test(expected = JsonConversionException.class)
    public void testJsonToObjectEmptyJson() {
        JsonConverter.jsonToObject("  ", Block.class);
    }

    @Test(expected = JsonConversionException.class)
    public void testJsonToObjectNullType() {
        JsonConverter.jsonToObject("{}", null);
    }

    @Test(expected = JsonConversionException.class)
    public void testJsonToObjectInvalidJson() {
        JsonConverter.jsonToObject("not a json", Block.class);
    }

    @Test(expected = JsonConversionException.class)
    public void testJsonArrayToObjectListNullJson() {
        JsonConverter.jsonArrayToObjectList((String) null, Block.class);
    }

    @Test
    public void testBlockMapContainsAllFields() {
        Block block = new Block(3L, "0xc", "0xp", LocalDateTime.of(2026, 1, 1, 0, 0), 5);
        Map<String, Object> map = JsonConverter.objectToMap(block);

        assertNotNull(map.get("timestamp"));
        assertEquals(5, ((Number) map.get("txCount")).intValue());
        assertEquals("0xp", map.get("parentHash"));
    }
}
