package ru.sfedu.blockchain.beans;

/**
 * Сущность Событие лога.
 * Описывает событие, сгенерированное смарт-контрактом.
 */
public class LogEvent extends BaseEntity {

    private String txHash;
    private String contractAddress;
    private String eventSignature;
    private String data;

    public LogEvent() {
        super();
    }

    public LogEvent(String txHash, String contractAddress, String eventSignature, String data) {
        super();
        this.txHash = txHash;
        this.contractAddress = contractAddress;
        this.eventSignature = eventSignature;
        this.data = data;
    }

    public String getTxHash() { return txHash; }
    public void setTxHash(String txHash) { this.txHash = txHash; }
    public String getContractAddress() { return contractAddress; }
    public void setContractAddress(String contractAddress) { this.contractAddress = contractAddress; }
    public String getEventSignature() { return eventSignature; }
    public void setEventSignature(String eventSignature) { this.eventSignature = eventSignature; }
    public String getData() { return data; }
    public void setData(String data) { this.data = data; }

    @Override
    public String toString() {
        return "LogEvent{txHash='" + txHash + "', contractAddress='" + contractAddress
                + "', eventSignature='" + eventSignature + "', data='" + data + "'}";
    }
}
