package ru.sfedu.blockchain;

import org.junit.Test;
import ru.sfedu.blockchain.eth.EthereumHex;
import ru.sfedu.blockchain.eth.RpcException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;

public class EthereumHexTest {

    @Test
    public void testToLong() {
        assertEquals(16L, EthereumHex.toLong("0x10"));
        assertEquals(16L, EthereumHex.toLong("0X10"));
        assertEquals(255L, EthereumHex.toLong("ff"));
    }

    @Test
    public void testToBigDecimal() {
        assertEquals(0, new BigDecimal("1000000000000000000")
                .compareTo(EthereumHex.toBigDecimal("0xde0b6b3a7640000")));
        assertEquals(BigDecimal.ZERO, EthereumHex.toBigDecimal("0x0"));
    }

    @Test
    public void testToDateTime() {
        assertEquals(LocalDateTime.of(1970, 1, 1, 0, 0), EthereumHex.toDateTime("0x0"));
        assertEquals(LocalDateTime.of(2024, 1, 1, 0, 0), EthereumHex.toDateTime("0x65920080"));
    }

    @Test
    public void testToAddress() {
        String topic = "0x000000000000000000000000abcdefabcdefabcdefabcdefabcdefabcdefabcd";
        assertEquals("0xabcdefabcdefabcdefabcdefabcdefabcdefabcd", EthereumHex.toAddress(topic));
    }

    @Test
    public void testFromLong() {
        assertEquals("0x10", EthereumHex.fromLong(16));
        assertEquals("0x0", EthereumHex.fromLong(0));
    }

    @Test(expected = RpcException.class)
    public void testNullHex() {
        EthereumHex.toLong(null);
    }

    @Test(expected = RpcException.class)
    public void testInvalidHex() {
        EthereumHex.toLong("0xzz");
    }

    @Test(expected = RpcException.class)
    public void testShortAddressTopic() {
        EthereumHex.toAddress("0x1234");
    }

    @Test(expected = RpcException.class)
    public void testNegativeLong() {
        EthereumHex.fromLong(-1);
    }
}
