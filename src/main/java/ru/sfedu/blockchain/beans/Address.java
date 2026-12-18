package ru.sfedu.blockchain.beans;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Сущность адреса Ethereum: признак контракта, баланс и временные метки активности.
 */
public class Address extends BaseEntity {

    private String address;
    private Boolean isContract;
    private BigDecimal balance;
    private LocalDateTime firstSeen;
    private LocalDateTime lastActive;

    /**
     * Создаёт пустой экземпляр класса Address.
     */
    public Address() {
        super();
    }

    /**
     * Создаёт экземпляр класса Address с заданными значениями полей.
     *
     * @param address адрес Ethereum
     * @param isContract признак того, является ли адрес контрактом
     */
    public Address(String address, Boolean isContract) {
        super();
        this.address = address;
        this.isContract = isContract;
    }

    /**
     * Создаёт экземпляр класса Address с заданными значениями полей.
     *
     * @param address адрес Ethereum
     * @param isContract признак того, является ли адрес контрактом
     * @param balance баланс адреса
     * @param firstSeen дата первого появления адреса
     * @param lastActive дата последней активности адреса
     */
    public Address(String address, Boolean isContract, BigDecimal balance,
                   LocalDateTime firstSeen, LocalDateTime lastActive) {
        super();
        this.address = address;
        this.isContract = isContract;
        this.balance = balance;
        this.firstSeen = firstSeen;
        this.lastActive = lastActive;
    }

    /**
     * Возвращает адрес Ethereum.
     *
     * @return Адрес Ethereum.
     */
    public String getAddress() { return address; }
    /**
     * Задаёт адрес Ethereum.
     *
     * @param address адрес Ethereum
     */
    public void setAddress(String address) { this.address = address; }
    /**
     * Возвращает признак того, является ли адрес смарт-контрактом.
     *
     * @return true, если адрес является контрактом, иначе false.
     */
    public Boolean getContract() { return isContract; }
    /**
     * Проверяет, является ли адрес смарт-контрактом.
     *
     * @return true для контракта, false для обычного адреса.
     */
    public Boolean isContract() { return isContract; }
    /**
     * Задаёт признак того, является ли адрес смарт-контрактом.
     *
     * @param contract признак контракта
     */
    public void setContract(Boolean contract) { isContract = contract; }
    /**
     * Возвращает баланс адреса.
     *
     * @return Баланс адреса.
     */
    public BigDecimal getBalance() { return balance; }
    /**
     * Задаёт баланс адреса.
     *
     * @param balance баланс адреса
     */
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    /**
     * Возвращает дата первого появления адреса.
     *
     * @return Дата первого появления адреса.
     */
    public LocalDateTime getFirstSeen() { return firstSeen; }
    /**
     * Задаёт дата первого появления адреса.
     *
     * @param firstSeen дата первого появления адреса
     */
    public void setFirstSeen(LocalDateTime firstSeen) { this.firstSeen = firstSeen; }
    /**
     * Возвращает дата последней активности адреса.
     *
     * @return Дата последней активности адреса.
     */
    public LocalDateTime getLastActive() { return lastActive; }
    /**
     * Задаёт дата последней активности адреса.
     *
     * @param lastActive дата последней активности адреса
     */
    public void setLastActive(LocalDateTime lastActive) { this.lastActive = lastActive; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "Address{address='" + address + "', isContract=" + isContract
                + ", balance=" + balance + ", firstSeen=" + firstSeen
                + ", lastActive=" + lastActive + '}';
    }
}
