package ru.sfedu.blockchain.beans;

/**
 * Сущность Токен.
 * Описывает токен (смарт-контракт стандарта ERC-20 и подобных).
 */
public class Token {

    private Long tokenId;
    private String contractAddress;
    private String symbol;
    private String name;
    private Integer decimals;

    public Token() {
    }

    public Token(Long tokenId, String contractAddress, String symbol, String name, Integer decimals) {
        this.tokenId = tokenId;
        this.contractAddress = contractAddress;
        this.symbol = symbol;
        this.name = name;
        this.decimals = decimals;
    }

    public Long getTokenId() { return tokenId; }
    public void setTokenId(Long tokenId) { this.tokenId = tokenId; }
    public String getContractAddress() { return contractAddress; }
    public void setContractAddress(String contractAddress) { this.contractAddress = contractAddress; }
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getDecimals() { return decimals; }
    public void setDecimals(Integer decimals) { this.decimals = decimals; }

    @Override
    public String toString() {
        return "Token{tokenId=" + tokenId + ", contractAddress='" + contractAddress
                + "', symbol='" + symbol + "', name='" + name + "', decimals=" + decimals + '}';
    }
}
