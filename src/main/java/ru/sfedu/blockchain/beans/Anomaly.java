package ru.sfedu.blockchain.beans;

import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;

/**
 * Сущность Аномалия.
 * Описывает сигнал о подозрительной активности, найденный при анализе.
 */
public class Anomaly {

    private EntityType entityType;
    private String entityId;
    private AnomalyType anomalyType;
    private String description;

    public Anomaly() {
    }

    public Anomaly(EntityType entityType, String entityId, AnomalyType anomalyType, String description) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.anomalyType = anomalyType;
        this.description = description;
    }

    public EntityType getEntityType() { return entityType; }
    public void setEntityType(EntityType entityType) { this.entityType = entityType; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public AnomalyType getAnomalyType() { return anomalyType; }
    public void setAnomalyType(AnomalyType anomalyType) { this.anomalyType = anomalyType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return "Anomaly{entityType=" + entityType + ", entityId='" + entityId
                + "', anomalyType=" + anomalyType + ", description='" + description + "'}";
    }
}
