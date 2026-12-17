package ru.sfedu.blockchain.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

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

    public String getAddress() {
        return address;
    }

    public long getTransactionCount() {
        return transactionCount;
    }

    public long getSentCount() {
        return sentCount;
    }

    public long getReceivedCount() {
        return receivedCount;
    }

    public BigDecimal getTotalSent() {
        return totalSent;
    }

    public BigDecimal getTotalReceived() {
        return totalReceived;
    }

    public BigDecimal getNetBalance() {
        return netBalance;
    }

    public long getTokenTransferCount() {
        return tokenTransferCount;
    }

    public boolean isContract() {
        return contract;
    }

    public Optional<LocalDateTime> getFirstSeen() {
        return Optional.ofNullable(firstSeen);
    }

    public Optional<LocalDateTime> getLastActive() {
        return Optional.ofNullable(lastActive);
    }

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
