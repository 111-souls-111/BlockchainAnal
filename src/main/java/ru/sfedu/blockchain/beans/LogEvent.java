package ru.sfedu.blockchain.beans;

/**
 * Сущность события журнала (лога) Ethereum.
 */
public class LogEvent extends BaseEntity {

    private String txHash;
    private String contractAddress;
    private String eventSignature;
    private String data;

    /**
     * Создаёт пустой экземпляр класса LogEvent.
     */
    public LogEvent() {
        super();
    }

    /**
     * Создаёт экземпляр класса LogEvent с заданными значениями полей.
     *
     * @param txHash хэш транзакции
     * @param contractAddress адрес контракта
     * @param eventSignature сигнатура события
     * @param data данные лога
     */
    public LogEvent(String txHash, String contractAddress, String eventSignature, String data) {
        super();
        this.txHash = txHash;
        this.contractAddress = contractAddress;
        this.eventSignature = eventSignature;
        this.data = data;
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
     * Возвращает адрес контракта.
     *
     * @return Адрес контракта.
     */
    public String getContractAddress() { return contractAddress; }
    /**
     * Задаёт адрес контракта.
     *
     * @param contractAddress адрес контракта
     */
    public void setContractAddress(String contractAddress) { this.contractAddress = contractAddress; }
    /**
     * Возвращает сигнатура события.
     *
     * @return Сигнатура события.
     */
    public String getEventSignature() { return eventSignature; }
    /**
     * Задаёт сигнатура события.
     *
     * @param eventSignature сигнатура события
     */
    public void setEventSignature(String eventSignature) { this.eventSignature = eventSignature; }
    /**
     * Возвращает данные лога.
     *
     * @return Данные лога.
     */
    public String getData() { return data; }
    /**
     * Задаёт данные лога.
     *
     * @param data данные лога
     */
    public void setData(String data) { this.data = data; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "LogEvent{txHash='" + txHash + "', contractAddress='" + contractAddress
                + "', eventSignature='" + eventSignature + "', data='" + data + "'}";
    }
}
