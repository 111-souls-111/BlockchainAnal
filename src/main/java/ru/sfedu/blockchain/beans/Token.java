package ru.sfedu.blockchain.beans;

/**
 * Сущность токена Ethereum (ERC-20/ERC-721).
 */
public class Token extends BaseEntity {

    private Long tokenId;
    private String contractAddress;
    private String symbol;
    private String name;
    private Integer decimals;

    /**
     * Создаёт пустой экземпляр класса Token.
     */
    public Token() {
    }

    /**
     * Создаёт экземпляр класса Token с заданными значениями полей.
     *
     * @param tokenId идентификатор токена
     * @param contractAddress адрес контракта токена
     * @param symbol символ токена
     * @param name название токена
     * @param decimals количество знаков после запятой
     */
    public Token(Long tokenId, String contractAddress, String symbol, String name, Integer decimals) {
        this.tokenId = tokenId;
        this.contractAddress = contractAddress;
        this.symbol = symbol;
        this.name = name;
        this.decimals = decimals;
    }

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
     * Возвращает символ токена.
     *
     * @return Символ токена.
     */
    public String getSymbol() { return symbol; }
    /**
     * Задаёт символ токена.
     *
     * @param symbol символ токена
     */
    public void setSymbol(String symbol) { this.symbol = symbol; }
    /**
     * Возвращает название токена.
     *
     * @return Название токена.
     */
    public String getName() { return name; }
    /**
     * Задаёт название токена.
     *
     * @param name название токена
     */
    public void setName(String name) { this.name = name; }
    /**
     * Возвращает количество знаков после запятой.
     *
     * @return Количество знаков после запятой.
     */
    public Integer getDecimals() { return decimals; }
    /**
     * Задаёт количество знаков после запятой.
     *
     * @param decimals количество знаков после запятой
     */
    public void setDecimals(Integer decimals) { this.decimals = decimals; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "Token{tokenId=" + tokenId + ", contractAddress='" + contractAddress
                + "', symbol='" + symbol + "', name='" + name + "', decimals=" + decimals + '}';
    }
}
