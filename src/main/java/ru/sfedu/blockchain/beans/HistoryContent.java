package ru.sfedu.blockchain.beans;

import ru.sfedu.blockchain.beans.enums.Status;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Сущность запись истории изменений объекта.
 * Хранится в MongoDB (NoSQL) для ретроспективного анализа операций.
 */
public class HistoryContent {

    private String id;
    private String className;
    private LocalDateTime createdDate;
    private String actor;
    private String methodName;
    private Map<String, Object> object;
    private Status status;

    public HistoryContent() {
        this.createdDate = LocalDateTime.now();
    }

    public HistoryContent(String id, String className, String actor, String methodName,
                          Map<String, Object> object, Status status) {
        this.id = id;
        this.className = className;
        this.createdDate = LocalDateTime.now();
        this.actor = actor;
        this.methodName = methodName;
        this.object = object;
        this.status = status;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public LocalDateTime getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDateTime createdDate) { this.createdDate = createdDate; }
    public String getActor() { return actor; }
    public void setActor(String actor) { this.actor = actor; }
    public String getMethodName() { return methodName; }
    public void setMethodName(String methodName) { this.methodName = methodName; }
    public Map<String, Object> getObject() { return object; }
    public void setObject(Map<String, Object> object) { this.object = object; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    @Override
    public String toString() {
        return "HistoryContent{id='" + id + "', className='" + className
                + "', createdDate=" + createdDate + ", actor='" + actor
                + "', methodName='" + methodName + "', object=" + object
                + ", status=" + status + '}';
    }
}
