package ru.sfedu.blockchain.indexer;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.enums.IndexerState;
import ru.sfedu.blockchain.db.IQueryProvider;

import java.util.List;
import java.util.Optional;

/**
 * Хранилище состояния индексатора в базе данных.
 */
public class IndexerStateStore implements AutoCloseable {

    private static final Logger log = Logger.getLogger(IndexerStateStore.class);

    private final IQueryProvider<IndexerStatus> provider;
    private volatile IndexerStatus cached;

    /**
     * Создаёт экземпляр класса IndexerStateStore с заданными значениями полей.
     *
     * @param provider провайдер данных
     */
    public IndexerStateStore(IQueryProvider<IndexerStatus> provider) {
        if (provider == null) {
            log.error("IndexerStateStore[1]: error - status provider cannot be null.");
            throw new IllegalArgumentException("Status provider cannot be null");
        }
        this.provider = provider;
    }

    /**
     * Инициализирует источник данных для хранения состояния индексатора.
     */
    public synchronized void init() {
        log.debug("init[1]: initializing indexer state table.");
        provider.initDataSource();
    }

    /**
     * Загружает последнее сохранённое состояние индексатора из БД.
     *
     * @return Optional с состоянием индексатора или пустой Optional.
     */
    public synchronized Optional<IndexerStatus> load() {
        if (cached != null) {
            return Optional.of(cached);
        }
        List<IndexerStatus> statuses = provider.findAll();
        if (statuses.isEmpty()) {
            return Optional.empty();
        }
        cached = statuses.get(0);
        return Optional.of(cached);
    }

    /**
     * Сохраняет состояние индексатора с указанным последним обработанным блоком.
     *
     * @param lastProcessedBlock номер последнего обработанного блока
     * @param state новое состояние индексатора
     * @return сохранённая запись состояния индексатора.
     */
    public synchronized IndexerStatus save(long lastProcessedBlock, IndexerState state) {
        log.debug("save[1]: lastProcessedBlock=" + lastProcessedBlock + ", state=" + state);
        if (state == null) {
            log.error("save[2]: error - indexer state cannot be null.");
            throw new IllegalArgumentException("Indexer state cannot be null");
        }
        IndexerStatus status = load().orElseGet(IndexerStatus::new);
        status.setLastProcessedBlock(lastProcessedBlock < 0 ? null : lastProcessedBlock);
        status.setStatus(state);
        IndexerStatus saved = provider.saveRecord(status);
        cached = saved;
        log.debug("save[3]: saved status: " + saved);
        return saved;
    }

    /**
     * Возвращает номер последнего обработанного блока или значение по умолчанию.
     *
     * @param fallback значение, если состояние ещё не сохранено
     * @return номер последнего обработанного блока.
     */
    public synchronized long lastProcessedBlock(long fallback) {
        Optional<IndexerStatus> status = load();
        if (!status.isPresent()) {
            return fallback;
        }
        Long lastProcessedBlock = status.get().getLastProcessedBlock();
        return lastProcessedBlock == null ? -1L : lastProcessedBlock;
    }

    /**
     * Возвращает состояние индексатора или значение по умолчанию.
     *
     * @param fallback значение, если состояние ещё не сохранено
     * @return текущее состояние индексатора.
     */
    public synchronized IndexerState state(IndexerState fallback) {
        return load().map(IndexerStatus::getStatus).orElse(fallback);
    }

    /**
     * Закрывает провайдер данных состояния индексатора.
     */
    @Override
    public void close() {
        provider.close();
    }
}
