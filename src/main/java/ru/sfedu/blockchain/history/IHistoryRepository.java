package ru.sfedu.blockchain.history;

import ru.sfedu.blockchain.beans.HistoryContent;
import ru.sfedu.blockchain.beans.enums.Status;

import java.util.List;
import java.util.Optional;

public interface IHistoryRepository extends AutoCloseable {

    void init();

    HistoryContent save(HistoryContent content);

    Optional<HistoryContent> findById(String id);

    List<HistoryContent> findByClassName(String className);

    List<HistoryContent> findByActor(String actor);

    List<HistoryContent> findByStatus(Status status);

    List<HistoryContent> findAll();

    boolean deleteById(String id);

    long count();

    @Override
    void close();
}
