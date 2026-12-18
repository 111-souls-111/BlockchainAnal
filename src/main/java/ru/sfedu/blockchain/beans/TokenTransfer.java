package ru.sfedu.blockchain.beans;

import java.math.BigDecimal;

/**
 * Сущность перевода токенов между адресами.
 */
public class TokenTransfer extends BaseEntity {

    private String txHash;
    private Long tokenId;
    private String contractAddress;
    private String fromAddress;
    private String toAddress;
    private BigDecimal amount;

    /**
     * Создаёт пустой экземпляр класса TokenTransfer.
     */
    public TokenTransfer() {
        super();
    }

    /**
     * Создаёт экземпляр класса TokenTransfer с заданными значениями полей.
     *
     * @param txHash хэш транзакции
     * @param tokenId идентификатор токена
     * @param contractAddress адрес контракта токена
     * @param fromAddress адрес отправителя
     * @param toAddress адрес получателя
     * @param amount объём перевода
     */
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

    /**
     * Возвращает хэш транзакции.
     *
     * @return Хэш транзакции.
     */
    public String getTxHash() { return txHash; }
    /**
     * Задаёт хэш транзакции.
     *
     * @param txHash хэш транзакции
     */
    public void setTxHash(String txHash) { this.txHash = txHash; }
    /**
     * Возвращает идентификатор токена.
     *
     * @return Идентификатор токена.
     */
    public Long getTokenId() { return tokenId; }
    /**
     * Задаёт идентификатор токена.
     *
     * @param tokenId идентификатор токена
     */
    public void setTokenId(Long tokenId) { this.tokenId = tokenId; }
    /**
     * Возвращает адрес контракта токена.
     *
     * @return Адрес контракта токена.
     */
    public String getContractAddress() { return contractAddress; }
    /**
     * Задаёт адрес контракта токена.
     *
     * @param contractAddress адрес контракта токена
     */
    public void setContractAddress(String contractAddress) { this.contractAddress = contractAddress; }
    /**
     * Возвращает адрес отправителя.
     *
     * @return Адрес отправителя.
     */
    public String getFromAddress() { return fromAddress; }
    /**
     * Задаёт адрес отправителя.
     *
     * @param fromAddress адрес отправителя
     */
    public void setFromAddress(String fromAddress) { this.fromAddress = fromAddress; }
    /**
     * Возвращает адрес получателя.
     *
     * @return Адрес получателя.
     */
    public String getToAddress() { return toAddress; }
    /**
     * Задаёт адрес получателя.
     *
     * @param toAddress адрес получателя
     */
    public void setToAddress(String toAddress) { this.toAddress = toAddress; }
    /**
     * Возвращает объём перевода.
     *
     * @return Объём перевода.
     */
    public BigDecimal getAmount() { return amount; }
    /**
     * Задаёт объём перевода.
     *
     * @param amount объём перевода
     */
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "TokenTransfer{txHash='" + txHash + "', tokenId=" + tokenId
                + ", contractAddress='" + contractAddress + "', from='" + fromAddress
                + "', to='" + toAddress + "', amount=" + amount + '}';
    }
}
