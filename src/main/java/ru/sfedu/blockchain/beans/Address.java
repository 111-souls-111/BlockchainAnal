package ru.sfedu.blockchain.beans;

/**
 * Сущность Адрес.
 */
public class Address {
    private String addressId;
    private boolean isContract;

    public Address(String addressId, boolean isContract) {
        this.addressId = addressId;
        this.isContract = isContract;
    }

    public String getAddressId() { return addressId; }
    public void setAddressId(String addressId) { this.addressId = addressId; }
    public boolean isContract() { return isContract; }
    public void setContract(boolean contract) { isContract = contract; }

    @Override
    public String toString() {
        return "Address{id='" + addressId + "', isContract=" + isContract + "}";
    }
}
