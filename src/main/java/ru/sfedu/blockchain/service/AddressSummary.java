package ru.sfedu.blockchain.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Сводка активности адреса.
 */
public class AddressSummary {

    private final String address;
    private final long transactionCount;
    private final long sentCount;
    private final long receivedCount;
    private final BigDecimal totalSent;
    private final BigDecimal totalReceived;
    private final BigDecimal netBalance;
    private final long tokenTransferCount;
    private final boolean contract;
    private final LocalDateTime firstSeen;
    private final LocalDateTime lastActive;

    /**
     * Создаёт экземпляр класса AddressSummary с заданными значениями полей.
     *
     * @param address адрес Ethereum
     * @param transactionCount количество уникальных транзакций
     * @param sentCount количество исходящих транзакций
     * @param receivedCount количество входящих транзакций
     * @param totalSent суммарный объём исходящих переводов
     * @param totalReceived суммарный объём входящих переводов
     * @param netBalance баланс адреса
     * @param tokenTransferCount количество переводов токенов
     * @param contract признак контракта
     * @param firstSeen дата первого появления адреса
     * @param lastActive дата последней активности адреса
     */
    public AddressSummary(String address,
                          long transactionCount,
                          long sentCount,
                          long receivedCount,
                          BigDecimal totalSent,
                          BigDecimal totalReceived,
                          BigDecimal netBalance,
                          long tokenTransferCount,
                          boolean contract,
                          LocalDateTime firstSeen,
                          LocalDateTime lastActive) {
        this.address = address == null ? "" : address;
        this.transactionCount = transactionCount;
        this.sentCount = sentCount;
        this.receivedCount = receivedCount;
        this.totalSent = totalSent == null ? BigDecimal.ZERO : totalSent;
        this.totalReceived = totalReceived == null ? BigDecimal.ZERO : totalReceived;
        this.netBalance = netBalance == null ? BigDecimal.ZERO : netBalance;
        this.tokenTransferCount = tokenTransferCount;
        this.contract = contract;
        this.firstSeen = firstSeen;
        this.lastActive = lastActive;
    }

    /**
     * Возвращает адрес Ethereum.
     *
     * @return Адрес Ethereum.
     */
    public String getAddress() {
        return address;
    }

    /**
     * Возвращает количество уникальных транзакций.
     *
     * @return Количество уникальных транзакций.
     */
    public long getTransactionCount() {
        return transactionCount;
    }

    /**
     * Возвращает количество исходящих транзакций.
     *
     * @return Количество исходящих транзакций.
     */
    public long getSentCount() {
        return sentCount;
    }

    /**
     * Возвращает количество входящих транзакций.
     *
     * @return Количество входящих транзакций.
     */
    public long getReceivedCount() {
        return receivedCount;
    }

    /**
     * Возвращает суммарный объём исходящих переводов.
     *
     * @return Суммарный объём исходящих переводов.
     */
    public BigDecimal getTotalSent() {
        return totalSent;
    }

    /**
     * Возвращает суммарный объём входящих переводов.
     *
     * @return Суммарный объём входящих переводов.
     */
    public BigDecimal getTotalReceived() {
        return totalReceived;
    }

    /**
     * Возвращает баланс адреса.
     *
     * @return Баланс адреса.
     */
    public BigDecimal getNetBalance() {
        return netBalance;
    }

    /**
     * Возвращает количество переводов токенов.
     *
     * @return Количество переводов токенов.
     */
    public long getTokenTransferCount() {
        return tokenTransferCount;
    }

    /**
     * Проверяет признак контракта.
     *
     * @return true, если признак контракта.
     */
    public boolean isContract() {
        return contract;
    }

    /**
     * Возвращает дата первого появления адреса.
     *
     * @return Дата первого появления адреса.
     */
    public Optional<LocalDateTime> getFirstSeen() {
        return Optional.ofNullable(firstSeen);
    }

    /**
     * Возвращает дата последней активности адреса.
     *
     * @return Дата последней активности адреса.
     */
    public Optional<LocalDateTime> getLastActive() {
        return Optional.ofNullable(lastActive);
    }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "AddressSummary{address='" + address + "', transactionCount=" + transactionCount
                + ", sentCount=" + sentCount + ", receivedCount=" + receivedCount
                + ", totalSent=" + totalSent + ", totalReceived=" + totalReceived
                + ", netBalance=" + netBalance + ", tokenTransferCount=" + tokenTransferCount
                + ", contract=" + contract + ", firstSeen=" + firstSeen
                + ", lastActive=" + lastActive + '}';
    }
}
