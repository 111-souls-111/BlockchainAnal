package ru.sfedu.blockchain.service;

import ru.sfedu.blockchain.OperationResult;
import ru.sfedu.blockchain.beans.Anomaly;
import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.IndexerStatus;
import ru.sfedu.blockchain.beans.LogEvent;
import ru.sfedu.blockchain.beans.Reorganization;
import ru.sfedu.blockchain.beans.Token;
import ru.sfedu.blockchain.beans.TokenTransfer;
import ru.sfedu.blockchain.beans.Transaction;
import ru.sfedu.blockchain.indexer.IndexingResult;

import java.util.List;

/**
 * Интерфейс сервисного слоя BlockchainAnal.
 */
public interface IBlockchainService extends AutoCloseable {

    /**
     * Запускает синхронизацию блоков в заданном диапазоне через сервисный слой.
     *
     * @param range диапазон номеров блоков
     * @return результат операции с результатом синхронизации.
     */
    OperationResult<IndexingResult> sync(BlockRange range);

    /**
     * Синхронизирует блоки начиная с последнего обработанного до текущей вершины цепи.
     *
     * @return результат синхронизации.
     */
    OperationResult<IndexingResult> syncFromLast();

    /**
     * Запускает фоновую индексацию через сервисный слой.
     *
     * @return результат операции с признаком успешного запуска.
     */
    OperationResult<Boolean> startIndexing();

    /**
     * Останавливает фоновую индексацию через сервисный слой.
     *
     * @return результат операции с признаком успешной остановки.
     */
    OperationResult<Boolean> stopIndexing();

    /**
     * Возвращает текущее состояние индексатора из базы данных.
     *
     * @return результат операции с состоянием индексатора.
     */
    OperationResult<IndexerStatus> getIndexerStatus();

    /**
     * Рассчитывает скорость индексации и оценку оставшегося времени за период.
     *
     * @param range временной диапазон анализа
     * @return результат операции с метриками скорости.
     */
    OperationResult<IndexerSpeed> getIndexerSpeed(TimeRange range);

    /**
     * Находит блок по номеру в базе данных.
     *
     * @param blockNumber номер блока
     * @return результат операции с найденным блоком.
     */
    OperationResult<Block> getBlock(long blockNumber);

    /**
     * Находит блок Ethereum по его хэшу через Ethereum JSON-RPC.
     *
     * @param blockHash хэш блока
     * @return результат операции с найденным блоком или сообщением об ошибке.
     */
    OperationResult<Block> findBlockByHash(String blockHash);

    /**
     * Находит транзакцию по хэшу в базе данных.
     *
     * @param txHash хэш транзакции
     * @return результат операции с найденной транзакцией.
     */
    OperationResult<Transaction> getTransaction(String txHash);

    /**
     * Находит все транзакции, в которых участвует адрес как отправитель или получатель.
     *
     * @param address адрес Ethereum
     * @return результат операции со списком транзакций.
     */
    OperationResult<List<Transaction>> getTransactionsByAddress(String address);

    /**
     * Формирует сводную аналитику по адресу: баланс, число транзакций и переводов токенов.
     *
     * @param address адрес Ethereum
     * @return результат операции со сводкой адреса.
     */
    OperationResult<AddressSummary> getAddressSummary(String address);

    /**
     * Возвращает наиболее активные адреса, упорядоченные по числу транзакций.
     *
     * @param limit максимальное количество адресов
     * @return результат операции со списком сводок адресов.
     */
    OperationResult<List<AddressSummary>> getTopAddresses(int limit);

    /**
     * Возвращает все сохранённые токены.
     *
     * @return результат операции со списком токенов.
     */
    OperationResult<List<Token>> getTokens();

    /**
     * Возвращает переводы токенов, связанные с адресом.
     *
     * @param address адрес Ethereum
     * @return результат операции со списком переводов токенов.
     */
    OperationResult<List<TokenTransfer>> getTokenTransfers(String address);

    /**
     * Возвращает события журнала, эмитированные указанным контрактом.
     *
     * @param contractAddress адрес контракта
     * @return результат операции со списком событий журнала.
     */
    OperationResult<List<LogEvent>> getLogsByContract(String contractAddress);

    /**
     * Возвращает все обнаруженные аномалии.
     *
     * @return результат операции со списком аномалий.
     */
    OperationResult<List<Anomaly>> getAnomalies();

    /**
     * Запускает анализ аномалий по сохранённым транзакциям и сохраняет новые или изменённые аномалии.
     *
     * @return результат операции со списком сохранённых и обновлённых аномалий.
     */
    OperationResult<List<Anomaly>> detectAnomalies();

    /**
     * Возвращает все зафиксированные реорганизации цепи.
     *
     * @return результат операции со списком реорганизаций.
     */
    OperationResult<List<Reorganization>> getReorganizations();

    /**
     * Освобождает выделенные ресурсы компонента (потоки, подключения, провайдеры).
     */
    @Override
    void close();
}
