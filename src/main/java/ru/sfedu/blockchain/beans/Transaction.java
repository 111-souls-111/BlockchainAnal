package ru.sfedu.blockchain.beans;

import java.math.BigDecimal;

public class Transaction {
    private String txHash;
    private BigDecimal value;

    public Transaction(String txHash, BigDecimal value) {
        this.txHash = txHash;
        this.value = value;
    }

    public String getTxHash() { return txHash; }
    public void setTxHash(String txHash) { this.txHash = txHash; }
    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }

    @Override
    public String toString() {
        return "Transaction{hash='" + txHash + "', value=" + value + "}";
    }
}
