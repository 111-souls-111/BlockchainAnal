package ru.sfedu.blockchain.beans;

public class Token {
    private String contractAddress;
    private String symbol;

    public Token(String contractAddress, String symbol) {
        this.contractAddress = contractAddress;
        this.symbol = symbol;
    }

    public String getContractAddress() { return contractAddress; }
    public void setContractAddress(String contractAddress) { this.contractAddress = contractAddress; }
    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }

    @Override
    public String toString() {
        return "Token{symbol='" + symbol + "'}";
    }
}
