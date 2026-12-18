package ru.sfedu.blockchain.beans;

import java.time.LocalDateTime;

/**
 * Базовый класс сущностей предметной области с идентификатором и датой создания.
 */
public abstract class BaseEntity {

    private Long id;
    private LocalDateTime createdDate;

    /**
     * Создаёт пустой экземпляр класса BaseEntity.
     */
    public BaseEntity() {
        this.createdDate = LocalDateTime.now();
    }

    /**
     * Возвращает идентификатор записи.
     *
     * @return Идентификатор записи.
     */
    public Long getId() { return id; }
    /**
     * Задаёт идентификатор записи.
     *
     * @param id идентификатор записи
     */
    public void setId(Long id) { this.id = id; }
    /**
     * Возвращает дата и время создания записи.
     *
     * @return Дата и время создания записи.
     */
    public LocalDateTime getCreatedDate() { return createdDate; }
    /**
     * Задаёт дата и время создания записи.
     *
     * @param createdDate дата и время создания записи
     */
    public void setCreatedDate(LocalDateTime createdDate) { this.createdDate = createdDate; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "BaseEntity{id=" + id + ", createdDate=" + createdDate + '}';
    }
}
