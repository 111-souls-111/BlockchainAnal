package ru.sfedu.blockchain.dataprovider;

import org.apache.log4j.Logger;
import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.beans.enums.Status;
import ru.sfedu.blockchain.history.HistoryRecorder;

import java.util.List;
import java.util.Optional;

public class HistoryAwareDataProvider<T extends BaseEntity> implements IDataProvider<T> {

    private static final Logger log = Logger.getLogger(HistoryAwareDataProvider.class);

    private final IDataProvider<T> delegate;
    private final HistoryRecorder recorder;

    public HistoryAwareDataProvider(IDataProvider<T> delegate, HistoryRecorder recorder) {
        if (delegate == null) {
            log.error("HistoryAwareDataProvider[1]: error - delegate cannot be null.");
            throw new IllegalArgumentException("Delegate provider cannot be null");
        }
        if (recorder == null) {
            log.error("HistoryAwareDataProvider[2]: error - history recorder cannot be null.");
            throw new IllegalArgumentException("History recorder cannot be null");
        }
        this.delegate = delegate;
        this.recorder = recorder;
    }

    @Override
    public void initDataSource() {
        delegate.initDataSource();
    }

    @Override
    public T saveRecord(T record) {
        log.debug("saveRecord[1]: saving record with history: " + record);
        try {
            T saved = delegate.saveRecord(record);
            recorder.record("saveRecord", Status.SUCCESS, saved);
            return saved;
        } catch (RuntimeException ex) {
            if (record != null) {
                recorder.record("saveRecord", Status.FAULT, record);
            }
            throw ex;
        }
    }

    @Override
    public boolean deleteRecord(T record) {
        log.debug("deleteRecord[1]: deleting record with history: " + record);
        try {
            boolean removed = delegate.deleteRecord(record);
            if (record != null) {
                recorder.record("deleteRecord", removed ? Status.SUCCESS : Status.FAULT, record);
            }
            return removed;
        } catch (RuntimeException ex) {
            if (record != null) {
                recorder.record("deleteRecord", Status.FAULT, record);
            }
            throw ex;
        }
    }

    @Override
    public Optional<T> getRecordById(long id) {
        return delegate.getRecordById(id);
    }

    @Override
    public List<T> findAll() {
        return delegate.findAll();
    }

    @Override
    public void close() {
        delegate.close();
    }
}
