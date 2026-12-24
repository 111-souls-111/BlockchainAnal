package ru.sfedu.blockchain.history;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.result.DeleteResult;
import org.apache.log4j.Logger;
import org.bson.Document;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.util.JsonConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.mongodb.client.model.Filters.eq;

/**
 * Репозиторий истории изменений в MongoDB.
 */
public class MongoHistoryRepository implements IHistoryRepository {

    private static final Logger log = Logger.getLogger(MongoHistoryRepository.class);

    private static final String ID_FIELD = "_id";

    private final MongoClient client;
    private final MongoCollection<Document> collection;
    private final boolean ownsClient;

    /**
     * Создаёт экземпляр класса MongoHistoryRepository с заданными значениями полей.
     *
     * @param uri URI подключения к MongoDB
     * @param database имя базы данных
     * @param collectionName имя коллекции MongoDB
     */
    public MongoHistoryRepository(String uri, String database, String collectionName) {
        this(MongoClients.create(uri), database, collectionName, true);
    }

    /**
     * Создаёт экземпляр класса MongoHistoryRepository с заданными значениями полей.
     *
     * @param client клиент MongoDB
     * @param database имя базы данных
     * @param collectionName имя коллекции MongoDB
     */
    public MongoHistoryRepository(MongoClient client, String database, String collectionName) {
        this(client, database, collectionName, false);
    }

    private MongoHistoryRepository(MongoClient client, String database, String collectionName, boolean ownsClient) {
        if (client == null) {
            log.error("MongoHistoryRepository[1]: error - MongoClient cannot be null.");
            throw new IllegalArgumentException("MongoClient cannot be null");
        }
        if (database == null || database.isBlank() || collectionName == null || collectionName.isBlank()) {
            log.error("MongoHistoryRepository[2]: error - database and collection names are required.");
            throw new IllegalArgumentException("Database and collection names are required");
        }
        this.client = client;
        this.collection = client.getDatabase(database).getCollection(collectionName);
        this.ownsClient = ownsClient;
        log.debug("MongoHistoryRepository[3]: created for " + database + "." + collectionName);
    }

    /**
     * Проверяет подключение к MongoDB и подготавливает коллекцию истории.
     */
    @Override
    public void init() {
        log.debug("MongoHistoryRepository[4]: initializing collection " + collection.getNamespace());
    }

    /**
     * Сохраняет запись истории изменений.
     *
     * @param content запись истории изменений
     * @return сохранённая запись истории.
     */
    @Override
    public HistoryContent save(HistoryContent content) {
        log.debug("MongoHistoryRepository[5]: saving history content.");
        if (content == null) {
            log.error("MongoHistoryRepository[6]: error - content cannot be null.");
            throw new IllegalArgumentException("History content cannot be null");
        }
        if (content.getId() == null || content.getId().isBlank()) {
            content.setId(UUID.randomUUID().toString());
        }
        try {
            collection.insertOne(toDocument(content));
            log.debug("MongoHistoryRepository[7]: saved history content with id=" + content.getId());
            return content;
        } catch (MongoException ex) {
            log.error("MongoHistoryRepository[8]: error - cannot save history: " + ex.getMessage(), ex);
            throw new HistoryException("Cannot save history content", ex);
        }
    }

    /**
     * Находит запись истории по идентификатору.
     *
     * @param id идентификатор записи истории
     * @return Optional с найденной записью или пустой Optional.
     */
    @Override
    public Optional<HistoryContent> findById(String id) {
        log.debug("MongoHistoryRepository[9]: finding by id=" + id);
        if (id == null || id.isBlank()) {
            log.error("MongoHistoryRepository[10]: error - id cannot be null or empty.");
            throw new IllegalArgumentException("Id cannot be null or empty");
        }
        try {
            Document document = collection.find(eq(ID_FIELD, id)).first();
            if (document == null) {
                log.debug("MongoHistoryRepository[11]: history content not found.");
                return Optional.empty();
            }
            return Optional.of(toEntity(document));
        } catch (MongoException ex) {
            log.error("MongoHistoryRepository[12]: error - cannot find history: " + ex.getMessage(), ex);
            throw new HistoryException("Cannot find history content by id: " + id, ex);
        }
    }

    /**
     * Находит записи истории по имени класса изменённого объекта.
     *
     * @param className имя класса объекта
     * @return список записей истории.
     */
    @Override
    public List<HistoryContent> findByClassName(String className) {
        log.debug("MongoHistoryRepository[13]: finding by className=" + className);
        if (className == null || className.isBlank()) {
            log.error("MongoHistoryRepository[13]: error - className cannot be null or empty.");
            throw new IllegalArgumentException("Class name cannot be null or empty");
        }
        return findMany(eq("className", className.trim()));
    }

    /**
     * Находит записи истории по автору изменения.
     *
     * @param actor имя автора изменения
     * @return список записей истории.
     */
    @Override
    public List<HistoryContent> findByActor(String actor) {
        log.debug("MongoHistoryRepository[14]: finding by actor=" + actor);
        if (actor == null || actor.isBlank()) {
            log.error("MongoHistoryRepository[14]: error - actor cannot be null or empty.");
            throw new IllegalArgumentException("Actor cannot be null or empty");
        }
        return findMany(eq("actor", actor.trim()));
    }

    /**
     * Находит записи истории по статусу операции.
     *
     * @param status статус операции
     * @return список записей истории.
     */
    @Override
    public List<HistoryContent> findByStatus(Status status) {
        log.debug("MongoHistoryRepository[15]: finding by status=" + status);
        if (status == null) {
            log.error("MongoHistoryRepository[16]: error - status cannot be null.");
            throw new IllegalArgumentException("Status cannot be null");
        }
        return findMany(eq("status", status.name()));
    }

    /**
     * Возвращает все записи источника данных.
     *
     * @return список всех записей.
     */
    @Override
    public List<HistoryContent> findAll() {
        log.debug("MongoHistoryRepository[17]: finding all history records.");
        try {
            List<HistoryContent> result = new ArrayList<>();
            collection.find().into(new ArrayList<>()).forEach(document -> result.add(toEntity(document)));
            log.debug("MongoHistoryRepository[18]: found records = " + result.size());
            return result;
        } catch (MongoException ex) {
            log.error("MongoHistoryRepository[19]: error - cannot find all history: " + ex.getMessage(), ex);
            throw new HistoryException("Cannot find all history content", ex);
        }
    }

    /**
     * Удаляет запись истории по идентификатору.
     *
     * @param id идентификатор записи истории
     * @return true, если запись была найдена и удалена.
     */
    @Override
    public boolean deleteById(String id) {
        log.debug("MongoHistoryRepository[20]: deleting by id=" + id);
        if (id == null || id.isBlank()) {
            log.error("MongoHistoryRepository[21]: error - id cannot be null or empty.");
            throw new IllegalArgumentException("Id cannot be null or empty");
        }
        try {
            DeleteResult result = collection.deleteOne(eq(ID_FIELD, id));
            log.debug("MongoHistoryRepository[22]: deleted count = " + result.getDeletedCount());
            return result.getDeletedCount() > 0;
        } catch (MongoException ex) {
            log.error("MongoHistoryRepository[23]: error - cannot delete history: " + ex.getMessage(), ex);
            throw new HistoryException("Cannot delete history content by id: " + id, ex);
        }
    }

    /**
     * Возвращает общее количество записей.
     *
     * @return количество записей.
     */
    @Override
    public long count() {
        try {
            long count = collection.countDocuments();
            log.debug("MongoHistoryRepository[24]: count = " + count);
            return count;
        } catch (MongoException ex) {
            log.error("MongoHistoryRepository[25]: error - cannot count history: " + ex.getMessage(), ex);
            throw new HistoryException("Cannot count history content", ex);
        }
    }

    /**
     * Закрывает клиент MongoDB, если он был создан репозиторием.
     */
    @Override
    public void close() {
        if (ownsClient) {
            try {
                client.close();
                log.debug("MongoHistoryRepository[26]: MongoClient closed.");
            } catch (MongoException ex) {
                log.error("MongoHistoryRepository[27]: error - cannot close MongoClient: " + ex.getMessage(), ex);
            }
        }
    }

    private List<HistoryContent> findMany(org.bson.conversions.Bson filter) {
        try {
            List<HistoryContent> result = new ArrayList<>();
            collection.find(filter).into(new ArrayList<>()).forEach(document -> result.add(toEntity(document)));
            log.debug("MongoHistoryRepository[28]: found records = " + result.size());
            return result;
        } catch (MongoException ex) {
            log.error("MongoHistoryRepository[29]: error - cannot find history: " + ex.getMessage(), ex);
            throw new HistoryException("Cannot find history content", ex);
        }
    }

    private Document toDocument(HistoryContent content) {
        Document document = Document.parse(JsonConverter.objectToJson(content));
        document.put(ID_FIELD, content.getId());
        document.remove("id");
        return document;
    }

    private HistoryContent toEntity(Document document) {
        Document copy = new Document(document);
        Object id = copy.remove(ID_FIELD);
        if (id != null) {
            copy.put("id", id.toString());
        }
        return JsonConverter.jsonToObject(copy.toJson(), HistoryContent.class);
    }
}
