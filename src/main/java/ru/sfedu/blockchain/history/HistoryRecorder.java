package ru.sfedu.blockchain.history;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.Constants;
import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.util.JsonConverter;

import java.util.Optional;
import java.util.UUID;

/**
 * Запись снимков объектов в историю изменений.
 */
public class HistoryRecorder {

    private static final Logger log = Logger.getLogger(HistoryRecorder.class);

    private final IHistoryRepository repository;
    private final String actor;

    /**
     * Создаёт экземпляр класса HistoryRecorder с заданными значениями полей.
     *
     * @param repository репозиторий истории
     * @param actor имя автора изменения
     */
    public HistoryRecorder(IHistoryRepository repository, String actor) {
        if (repository == null) {
            log.error("HistoryRecorder[1]: error - repository cannot be null.");
            throw new IllegalArgumentException("Repository cannot be null");
        }
        this.repository = repository;
        this.actor = actor == null || actor.isBlank() ? Constants.DEFAULT_ACTOR : actor;
        log.debug("HistoryRecorder[2]: created with actor=" + this.actor);
    }

    /**
     * Формирует запись истории об изменении объекта и сохраняет её в репозиторий.
     *
     * @param methodName имя метода, изменившего объект
     * @param status статус выполнения операции
     * @param object объект, снимок которого записывается в историю
     * @return Optional с сохранённой записью истории или пустой Optional при ошибке.
     */
    public Optional<HistoryContent> record(String methodName, Status status, Object object) {
        log.debug("record[1]: started. methodName=" + methodName + ", status=" + status
                + ", object=" + (object != null ? object.getClass().getSimpleName() : "null"));
        if (methodName == null || methodName.isBlank()) {
            log.error("record[2]: error - methodName cannot be null or empty.");
            throw new IllegalArgumentException("Method name cannot be null or empty");
        }
        if (status == null) {
            log.error("record[3]: error - status cannot be null.");
            throw new IllegalArgumentException("Status cannot be null");
        }
        if (object == null) {
            log.error("record[4]: error - object cannot be null.");
            throw new IllegalArgumentException("Object cannot be null");
        }

        HistoryContent content = new HistoryContent(
                UUID.randomUUID().toString(),
                object.getClass().getSimpleName(),
                actor,
                methodName,
                null,
                status);

        try {
            content.setObject(JsonConverter.objectToMap(object));
            HistoryContent saved = repository.save(content);
            log.info("record[5]: history saved for " + content.getClassName()
                    + ", method=" + methodName + ", status=" + status);
            return Optional.of(saved);
        } catch (RuntimeException ex) {
            log.error("record[6]: history is unavailable, operation continues: " + ex.getMessage(), ex);
            return Optional.empty();
        }
    }
}
