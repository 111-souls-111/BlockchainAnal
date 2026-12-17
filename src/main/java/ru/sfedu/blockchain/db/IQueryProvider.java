package ru.sfedu.blockchain.db;

import ru.sfedu.blockchain.beans.BaseEntity;
import ru.sfedu.blockchain.dataprovider.IDataProvider;

import java.util.List;
import java.util.Optional;

public interface IQueryProvider<T extends BaseEntity> extends IDataProvider<T> {

    List<T> findBy(String column, Object value);

    Optional<T> findOneBy(String column, Object value);

    List<T> findBetween(String column, Object fromInclusive, Object toInclusive);

    boolean existsBy(String column, Object value);

    long count();

    long count(String column, Object value);

    Optional<Object> max(String column);
}
