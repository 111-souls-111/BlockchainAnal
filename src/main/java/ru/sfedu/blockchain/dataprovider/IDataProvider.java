package ru.sfedu.blockchain.dataprovider;

import ru.sfedu.blockchain.beans.BaseEntity;

import java.util.List;
import java.util.Optional;

public interface IDataProvider<T extends BaseEntity> extends AutoCloseable {

    void initDataSource();

    T saveRecord(T record);

    boolean deleteRecord(T record);

    Optional<T> getRecordById(long id);

    List<T> findAll();

    @Override
    void close();
}
