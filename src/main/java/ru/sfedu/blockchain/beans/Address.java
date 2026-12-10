package ru.sfedu.blockchain.beans;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Сущность Адрес.
 * Описывает адрес в блокчейне и агрегированную информацию о нём.
 */
public class Address extends BaseEntity {

    private String address;
    private Boolean isContract;
    private BigDecimal balance;
    private LocalDateTime firstSeen;
    private LocalDateTime lastActive;

    public Address() {
        super();
    }

    public Address(String address, Boolean isContract) {
        super();
        this.address = address;
        this.isContract = isContract;
    }

    public Address(String address, Boolean isContract, BigDecimal balance,
                   LocalDateTime firstSeen, LocalDateTime lastActive) {
        super();
        this.address = address;
        this.isContract = isContract;
        this.balance = balance;
        this.firstSeen = firstSeen;
        this.lastActive = lastActive;
    }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Boolean isContract() { return isContract; }
    public void setContract(Boolean contract) { isContract = contract; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public LocalDateTime getFirstSeen() { return firstSeen; }
    public void setFirstSeen(LocalDateTime firstSeen) { this.firstSeen = firstSeen; }
    public LocalDateTime getLastActive() { return lastActive; }
    public void setLastActive(LocalDateTime lastActive) { this.lastActive = lastActive; }

    @Override
    public String toString() {
        return "Address{address='" + address + "', isContract=" + isContract
                + ", balance=" + balance + ", firstSeen=" + firstSeen
                + ", lastActive=" + lastActive + '}';
    }
}
