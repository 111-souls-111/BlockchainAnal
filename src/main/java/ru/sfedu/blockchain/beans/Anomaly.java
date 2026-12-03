package ru.sfedu.blockchain.beans;

/**
 * Сущность Аномалия (сигнал о подозрительной активности).
 */
public class Anomaly {
    private String entityId;
    private String anomalyType;

    public Anomaly(String entityId, String anomalyType) {
        this.entityId = entityId;
        this.anomalyType = anomalyType;
    }

    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public String getAnomalyType() { return anomalyType; }
    public void setAnomalyType(String anomalyType) { this.anomalyType = anomalyType; }

    @Override
    public String toString() {
        return "Anomaly{id='" + entityId + "', type='" + anomalyType + "'}";
    }
}
