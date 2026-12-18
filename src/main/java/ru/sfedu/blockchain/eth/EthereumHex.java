package ru.sfedu.blockchain.eth;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Утилиты преобразования hex-значений Ethereum.
 */
public final class EthereumHex {

    private EthereumHex() {
    }

    /**
     * Преобразует hex-строку Ethereum в целое число.
     *
     * @param hex hex-строка с префиксом 0x или без него
     * @return числовое значение.
     */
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

    /**
     * Преобразует hex-строку Ethereum в вещественное число BigDecimal.
     *
     * @param hex hex-строка с префиксом 0x или без него
     * @return числовое значение.
     */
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

    /**
     * Преобразует hex-метку времени Unix в дату и время.
     *
     * @param hex hex-строка с меткой времени
     * @return дата и время, соответствующие метке.
     */
    public static LocalDateTime toDateTime(String hex) {
        return LocalDateTime.ofInstant(
                java.time.Instant.ofEpochSecond(toLong(hex)), ZoneOffset.UTC);
    }

    /**
     * Извлекает адрес Ethereum из 32-байтного topic лога.
     *
     * @param topic hex-значение topic (32 байта)
     * @return адрес в формате 0x с 40 hex-цифрами.
     */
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

    /**
     * Преобразует целое число в hex-строку Ethereum.
     *
     * @param value преобразуемое целое значение
     * @return hex-представление числа.
     */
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
