package ru.sfedu.blockchain.beans;

import java.math.BigDecimal;

/**
 * Сущность Перевод токена.
 * Описывает событие перевода токена в рамках транзакции.
 */
public class TokenTransfer extends BaseEntity {

    private String txHash;
    private Long tokenId;
    private String contractAddress;
    private String fromAddress;
    private String toAddress;
    private BigDecimal amount;

    public TokenTransfer() {
        super();
    }

    public TokenTransfer(String txHash, Long tokenId, String contractAddress,
                         String fromAddress, String toAddress, BigDecimal amount) {
        super();
        this.txHash = txHash;
        this.tokenId = tokenId;
        this.contractAddress = contractAddress;
        this.fromAddress = fromAddress;
        this.toAddress = toAddress;
        this.amount = amount;
    }

    public String getTxHash() { return txHash; }
    public void setTxHash(String txHash) { this.txHash = txHash; }
    public Long getTokenId() { return tokenId; }
    public void setTokenId(Long tokenId) { this.tokenId = tokenId; }
    public String getContractAddress() { return contractAddress; }
    public void setContractAddress(String contractAddress) { this.contractAddress = contractAddress; }
    public String getFromAddress() { return fromAddress; }
    public void setFromAddress(String fromAddress) { this.fromAddress = fromAddress; }
    public String getToAddress() { return toAddress; }
    public void setToAddress(String toAddress) { this.toAddress = toAddress; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    @Override
    public String toString() {
        return "TokenTransfer{txHash='" + txHash + "', tokenId=" + tokenId
                + ", contractAddress='" + contractAddress + "', from='" + fromAddress
                + "', to='" + toAddress + "', amount=" + amount + '}';
    }
}
