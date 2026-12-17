package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.beans.Address;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.service.AddressSummary;
import ru.sfedu.blockchain.util.JsonConversionException;
import ru.sfedu.blockchain.util.TableFormatter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TableFormatterTest extends TestBase {

    @Test
    public void testFormatEntityListPositive() {
        String table = TableFormatter.format(createBlocks());

        assertTrue(table.contains("| id "));
        assertTrue(table.contains("| blockNumber |"));
        assertTrue(table.contains("| blockHash"));
        assertTrue(table.contains("| 1 "));
        assertTrue(table.contains("| 2 "));
        assertTrue(table.contains("0xhash1"));
        assertTrue(table.contains("0xhash2"));
        assertTrue(table.startsWith("+"));
        assertTrue(table.endsWith("+"));
        assertFalse(table.contains("Block{"));
    }

    @Test
    public void testFormatSingleEntityPositive() {
        Block block = createBlock();

        String table = TableFormatter.format(block);

        assertTrue(table.contains("| Field"));
        assertTrue(table.contains("| Value"));
        assertTrue(table.contains("| blockNumber"));
        assertTrue(table.contains("| 1"));
        assertTrue(table.contains("0xhash1"));
        assertTrue(table.contains("\n"));
    }

    @Test
    public void testFormatAddressSummaryPositive() {
        AddressSummary summary = new AddressSummary(
                "0x" + "a".repeat(40), 2, 1, 1,
                new BigDecimal("10"), new BigDecimal("4"), new BigDecimal("-6"),
                1, true,
                LocalDateTime.of(2026, 1, 1, 10, 0),
                LocalDateTime.of(2026, 1, 1, 11, 0));

        String table = TableFormatter.format(summary);

        assertTrue(table.contains("firstSeen"));
        assertTrue(table.contains("2026-01-01T10:00"));
        assertTrue(table.contains("lastActive"));
        assertTrue(table.contains("2026-01-01T11:00"));
        assertFalse(table.contains("Optional"));
    }

    @Test
    public void testFormatMapAndNestedValuesPositive() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("hash", "0xabc");
        map.put("items", Collections.singletonList("a"));
        map.put("nested", Collections.singletonMap("k", 1));

        String table = TableFormatter.format(map);

        assertTrue(table.contains("| hash"));
        assertTrue(table.contains("[\"a\"]"));
        assertTrue(table.contains("{\"k\":1}"));
    }

    @Test
    public void testFormatScalarsListsAndEmptyPositive() {
        assertEquals("none", TableFormatter.format(null));
        assertEquals("[]", TableFormatter.format(Collections.emptyList()));
        assertEquals("{}", TableFormatter.format(Collections.emptyMap()));
        assertEquals("42", TableFormatter.format(42));
        assertEquals("text", TableFormatter.format("text"));

        String listTable = TableFormatter.format(Arrays.asList("a", "b"));
        assertTrue(listTable.contains("| value |"));
        assertTrue(listTable.contains("| a "));
        assertTrue(listTable.contains("| b "));

        String arrayTable = TableFormatter.format(new int[]{1, 2});
        assertTrue(arrayTable.contains("| value |"));
        assertTrue(arrayTable.contains("| 1 "));
    }

    @Test
    public void testFormatEntityWithNullFieldsPositive() {
        Address address = new Address("0x" + "c".repeat(40), Boolean.FALSE);
        address.setBalance(new BigDecimal("1.5"));

        String table = TableFormatter.format(address);

        assertTrue(table.contains("contract"));
        assertTrue(table.contains("1.5"));
    }

    @Test(expected = JsonConversionException.class)
    public void testFormatUnserializableObjectNegative() {
        TableFormatter.format(new BrokenBean());
    }

    public static class BrokenBean {

        public String getValue() {
            throw new IllegalStateException("broken getter");
        }
    }
}
