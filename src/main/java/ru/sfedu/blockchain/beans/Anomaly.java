package ru.sfedu.blockchain.beans;

import ru.sfedu.blockchain.beans.enums.AnomalyType;
import ru.sfedu.blockchain.beans.enums.EntityType;

/**
 * Сущность обнаруженной аномалии.
 */
public class Anomaly extends BaseEntity {

    private EntityType entityType;
    private String entityId;
    private AnomalyType anomalyType;
    private String description;

    /**
     * Создаёт пустой экземпляр класса Anomaly.
     */
    public Anomaly() {
    }

    /**
     * Создаёт экземпляр класса Anomaly с заданными значениями полей.
     *
     * @param entityType тип сущности, к которой относится аномалия
     * @param entityId идентификатор сущности
     * @param anomalyType тип аномалии
     * @param description описание аномалии
     */
    public Anomaly(EntityType entityType, String entityId, AnomalyType anomalyType, String description) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.anomalyType = anomalyType;
        this.description = description;
    }

    /**
     * Возвращает тип сущности, к которой относится аномалия.
     *
     * @return Тип сущности, к которой относится аномалия.
     */
    public EntityType getEntityType() { return entityType; }
    /**
     * Задаёт тип сущности, к которой относится аномалия.
     *
     * @param entityType тип сущности, к которой относится аномалия
     */
    public void setEntityType(EntityType entityType) { this.entityType = entityType; }
    /**
     * Возвращает идентификатор сущности.
     *
     * @return Идентификатор сущности.
     */
    public String getEntityId() { return entityId; }
    /**
     * Задаёт идентификатор сущности.
     *
     * @param entityId идентификатор сущности
     */
    public void setEntityId(String entityId) { this.entityId = entityId; }
    /**
     * Возвращает тип аномалии.
     *
     * @return Тип аномалии.
     */
    public AnomalyType getAnomalyType() { return anomalyType; }
    /**
     * Задаёт тип аномалии.
     *
     * @param anomalyType тип аномалии
     */
    public void setAnomalyType(AnomalyType anomalyType) { this.anomalyType = anomalyType; }
    /**
     * Возвращает описание аномалии.
     *
     * @return Описание аномалии.
     */
    public String getDescription() { return description; }
    /**
     * Задаёт описание аномалии.
     *
     * @param description описание аномалии
     */
    public void setDescription(String description) { this.description = description; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "Anomaly{entityType=" + entityType + ", entityId='" + entityId
                + "', anomalyType=" + anomalyType + ", description='" + description + "'}";
    }
}
