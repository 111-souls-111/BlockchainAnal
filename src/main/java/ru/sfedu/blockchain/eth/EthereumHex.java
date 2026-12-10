package ru.sfedu.blockchain.eth;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

public final class EthereumHex {

    private EthereumHex() {
    }

    public static long toLong(String hex) {
        if (hex == null || hex.isBlank()) {
            throw new RpcException("Hex value cannot be null or empty");
        }
        try {
            return Long.parseLong(strip(hex), 16);
        } catch (NumberFormatException ex) {
            throw new RpcException("Invalid hex number: " + hex, ex);
        }
    }

    public static BigDecimal toBigDecimal(String hex) {
        if (hex == null || hex.isBlank()) {
            throw new RpcException("Hex value cannot be null or empty");
        }
        try {
            return new BigDecimal(new BigInteger(strip(hex), 16));
        } catch (NumberFormatException ex) {
            throw new RpcException("Invalid hex number: " + hex, ex);
        }
    }

    public static LocalDateTime toDateTime(String hex) {
        return LocalDateTime.ofInstant(
                java.time.Instant.ofEpochSecond(toLong(hex)), ZoneOffset.UTC);
    }

    public static String toAddress(String topic) {
        if (topic == null || topic.isBlank()) {
            throw new RpcException("Topic cannot be null or empty");
        }
        String value = strip(topic);
        if (value.length() < 40) {
            throw new RpcException("Invalid address topic: " + topic);
        }
        return "0x" + value.substring(value.length() - 40);
    }

    public static String fromLong(long value) {
        if (value < 0) {
            throw new RpcException("Value cannot be negative: " + value);
        }
        return "0x" + Long.toHexString(value);
    }

    private static String strip(String hex) {
        return hex.startsWith("0x") || hex.startsWith("0X") ? hex.substring(2) : hex;
    }
}
