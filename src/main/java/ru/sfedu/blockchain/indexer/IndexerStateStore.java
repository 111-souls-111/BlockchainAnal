package ru.sfedu.blockchain.indexer;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.enums.IndexerState;
import ru.sfedu.blockchain.db.IQueryProvider;

import java.util.List;
import java.util.Optional;

public class IndexerStateStore implements AutoCloseable {

    private static final Logger log = Logger.getLogger(IndexerStateStore.class);

    private final IQueryProvider<IndexerStatus> provider;
    private volatile IndexerStatus cached;

    public IndexerStateStore(IQueryProvider<IndexerStatus> provider) {
        if (provider == null) {
            log.error("IndexerStateStore[1]: error - status provider cannot be null.");
            throw new IllegalArgumentException("Status provider cannot be null");
        }
        this.provider = provider;
    }

    public synchronized void init() {
        log.debug("init[1]: initializing indexer state table.");
        provider.initDataSource();
    }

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

    public synchronized IndexerStatus save(long lastProcessedBlock, IndexerState state) {
        log.debug("save[1]: lastProcessedBlock=" + lastProcessedBlock + ", state=" + state);
        if (state == null) {
            log.error("save[2]: error - indexer state cannot be null.");
            throw new IllegalArgumentException("Indexer state cannot be null");
        }
        IndexerStatus status = load().orElseGet(IndexerStatus::new);
        status.setLastProcessedBlock(lastProcessedBlock);
        status.setStatus(state);
        IndexerStatus saved = provider.saveRecord(status);
        cached = saved;
        log.debug("save[3]: saved status: " + saved);
        return saved;
    }

    public synchronized long lastProcessedBlock(long fallback) {
        return load().map(IndexerStatus::getLastProcessedBlock).orElse(fallback);
    }

    public synchronized IndexerState state(IndexerState fallback) {
        return load().map(IndexerStatus::getStatus).orElse(fallback);
    }

    @Override
    public void close() {
        provider.close();
    }
}
