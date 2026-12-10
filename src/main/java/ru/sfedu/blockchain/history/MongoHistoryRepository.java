package ru.sfedu.blockchain.history;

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

public class MongoHistoryRepository implements IHistoryRepository {

    private static final Logger log = Logger.getLogger(MongoHistoryRepository.class);

    private static final String ID_FIELD = "_id";

    private final MongoClient client;
    private final MongoCollection<Document> collection;
    private final boolean ownsClient;

    public MongoHistoryRepository(String uri, String database, String collectionName) {
        this(MongoClients.create(uri), database, collectionName, true);
    }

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

    @Override
    public void init() {
        log.debug("MongoHistoryRepository[4]: initializing collection " + collection.getNamespace());
    }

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
        collection.insertOne(toDocument(content));
        log.debug("MongoHistoryRepository[7]: saved history content with id=" + content.getId());
        return content;
    }

    @Override
    public Optional<HistoryContent> findById(String id) {
        log.debug("MongoHistoryRepository[8]: finding by id=" + id);
        if (id == null || id.isBlank()) {
            log.error("MongoHistoryRepository[9]: error - id cannot be null or empty.");
            throw new IllegalArgumentException("Id cannot be null or empty");
        }
        Document document = collection.find(eq(ID_FIELD, id)).first();
        if (document == null) {
            log.debug("MongoHistoryRepository[10]: history content not found.");
            return Optional.empty();
        }
        return Optional.of(toEntity(document));
    }

    @Override
    public List<HistoryContent> findByClassName(String className) {
        log.debug("MongoHistoryRepository[11]: finding by className=" + className);
        return findMany(eq("className", className));
    }

    @Override
    public List<HistoryContent> findByActor(String actor) {
        log.debug("MongoHistoryRepository[12]: finding by actor=" + actor);
        return findMany(eq("actor", actor));
    }

    @Override
    public List<HistoryContent> findByStatus(Status status) {
        log.debug("MongoHistoryRepository[13]: finding by status=" + status);
        if (status == null) {
            log.error("MongoHistoryRepository[14]: error - status cannot be null.");
            throw new IllegalArgumentException("Status cannot be null");
        }
        return findMany(eq("status", status.name()));
    }

    @Override
    public List<HistoryContent> findAll() {
        log.debug("MongoHistoryRepository[15]: finding all history records.");
        List<HistoryContent> result = new ArrayList<>();
        collection.find().into(new ArrayList<>()).forEach(document -> result.add(toEntity(document)));
        log.debug("MongoHistoryRepository[16]: found records = " + result.size());
        return result;
    }

    @Override
    public boolean deleteById(String id) {
        log.debug("MongoHistoryRepository[17]: deleting by id=" + id);
        if (id == null || id.isBlank()) {
            log.error("MongoHistoryRepository[18]: error - id cannot be null or empty.");
            throw new IllegalArgumentException("Id cannot be null or empty");
        }
        DeleteResult result = collection.deleteOne(eq(ID_FIELD, id));
        log.debug("MongoHistoryRepository[19]: deleted count = " + result.getDeletedCount());
        return result.getDeletedCount() > 0;
    }

    @Override
    public long count() {
        long count = collection.countDocuments();
        log.debug("MongoHistoryRepository[20]: count = " + count);
        return count;
    }

    @Override
    public void close() {
        if (ownsClient) {
            client.close();
            log.debug("MongoHistoryRepository[21]: MongoClient closed.");
        }
    }

    private List<HistoryContent> findMany(org.bson.conversions.Bson filter) {
        List<HistoryContent> result = new ArrayList<>();
        collection.find(filter).into(new ArrayList<>()).forEach(document -> result.add(toEntity(document)));
        log.debug("MongoHistoryRepository[22]: found records = " + result.size());
        return result;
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
