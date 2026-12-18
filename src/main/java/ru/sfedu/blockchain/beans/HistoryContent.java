package ru.sfedu.blockchain.beans;

import ru.sfedu.blockchain.beans.enums.Status;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Запись истории изменения объекта, хранимая в MongoDB.
 */
public class HistoryContent {

    private String id;
    private String className;
    private LocalDateTime createdDate;
    private String actor;
    private String methodName;
    private Map<String, Object> object;
    private Status status;

    /**
     * Создаёт пустой экземпляр класса HistoryContent.
     */
    public HistoryContent() {
        this.createdDate = LocalDateTime.now();
    }

    /**
     * Создаёт экземпляр класса HistoryContent с заданными значениями полей.
     *
     * @param id идентификатор записи истории
     * @param className имя класса изменённого объекта
     * @param actor автор изменения
     * @param methodName имя метода, изменившего объект
     * @param object снимок объекта в виде карты полей
     * @param status статус выполнения операции
     */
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

    /**
     * Возвращает идентификатор записи истории.
     *
     * @return Идентификатор записи истории.
     */
    public String getId() { return id; }
    /**
     * Задаёт идентификатор записи истории.
     *
     * @param id идентификатор записи истории
     */
    public void setId(String id) { this.id = id; }
    /**
     * Возвращает имя класса изменённого объекта.
     *
     * @return Имя класса изменённого объекта.
     */
    public String getClassName() { return className; }
    /**
     * Задаёт имя класса изменённого объекта.
     *
     * @param className имя класса изменённого объекта
     */
    public void setClassName(String className) { this.className = className; }
    /**
     * Возвращает дата и время создания записи истории.
     *
     * @return Дата и время создания записи истории.
     */
    public LocalDateTime getCreatedDate() { return createdDate; }
    /**
     * Задаёт дата и время создания записи истории.
     *
     * @param createdDate дата и время создания записи истории
     */
    public void setCreatedDate(LocalDateTime createdDate) { this.createdDate = createdDate; }
    /**
     * Возвращает автор изменения.
     *
     * @return Автор изменения.
     */
    public String getActor() { return actor; }
    /**
     * Задаёт автор изменения.
     *
     * @param actor автор изменения
     */
    public void setActor(String actor) { this.actor = actor; }
    /**
     * Возвращает имя метода, изменившего объект.
     *
     * @return Имя метода, изменившего объект.
     */
    public String getMethodName() { return methodName; }
    /**
     * Задаёт имя метода, изменившего объект.
     *
     * @param methodName имя метода, изменившего объект
     */
    public void setMethodName(String methodName) { this.methodName = methodName; }
    /**
     * Возвращает снимок объекта в виде карты полей.
     *
     * @return Снимок объекта в виде карты полей.
     */
    public Map<String, Object> getObject() { return object; }
    /**
     * Задаёт снимок объекта в виде карты полей.
     *
     * @param object снимок объекта в виде карты полей
     */
    public void setObject(Map<String, Object> object) { this.object = object; }
    /**
     * Возвращает статус выполнения операции.
     *
     * @return Статус выполнения операции.
     */
    public Status getStatus() { return status; }
    /**
     * Задаёт статус выполнения операции.
     *
     * @param status статус выполнения операции
     */
    public void setStatus(Status status) { this.status = status; }

    /**
     * Возвращает строковое представление объекта.
     *
     * @return строковое представление объекта.
     */
    @Override
    public String toString() {
        return "HistoryContent{id='" + id + "', className='" + className
                + "', createdDate=" + createdDate + ", actor='" + actor
                + "', methodName='" + methodName + "', object=" + object
                + ", status=" + status + '}';
    }
}
