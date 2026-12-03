package ru.sfedu.blockchain.beans;

import java.time.LocalDateTime;

/**
 * Базовый класс для всех сущностей предметной области.
 * Содержит суррогатный ключ и дату создания записи.
 */
public abstract class BaseEntity {

    private Long id;
    private LocalDateTime createdDate;

    public BaseEntity() {
        this.createdDate = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDateTime createdDate) { this.createdDate = createdDate; }

    @Override
    public String toString() {
        return "BaseEntity{id=" + id + ", createdDate=" + createdDate + '}';
    }
}
