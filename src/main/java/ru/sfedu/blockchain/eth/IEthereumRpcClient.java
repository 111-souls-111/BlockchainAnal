package ru.sfedu.blockchain.eth;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Optional;

/**
 * Интерфейс клиента Ethereum JSON-RPC.
 */
public interface IEthereumRpcClient {

    /**
     * Запрашивает идентификатор сети Ethereum методом eth_chainId.
     *
     * @return идентификатор сети.
     */
    long getChainId();

    /**
     * Запрашивает номер последнего блока сети методом eth_blockNumber.
     *
     * @return номер последнего блока.
     */
    long getBlockNumber();

    /**
     * Загружает блок по номеру методом eth_getBlockByNumber.
     *
     * @param blockNumber номер запрашиваемого блока
     * @param fullTransactions true — загружать полные транзакции, false — только хэши
     * @return Optional с JSON-узлом блока или пустой Optional, если блок не найден.
     */
    Optional<JsonNode> getBlockByNumber(long blockNumber, boolean fullTransactions);

    /**
     * Загружает блок по хэшу методом eth_getBlockByHash.
     *
     * @param blockHash хэш блока
     * @param fullTransactions true — загружать полные транзакции, false — только хэши
     * @return Optional с JSON-узлом блока или пустой Optional, если блок не найден.
     */
    Optional<JsonNode> getBlockByHash(String blockHash, boolean fullTransactions);

    /**
     * Загружает квитанцию транзакции методом eth_getTransactionReceipt.
     *
     * @param transactionHash хэш транзакции
     * @return Optional с JSON-узлом квитанции или пустой Optional.
     */
    Optional<JsonNode> getTransactionReceipt(String transactionHash);

    /**
     * Загружает логи событий в диапазоне блоков методом eth_getLogs.
     *
     * @param fromBlock начальный номер блока включительно
     * @param toBlock конечный номер блока включительно
     * @param address адрес контракта для фильтрации или null
     * @return список JSON-узлов логов.
     */
    List<JsonNode> getLogs(long fromBlock, long toBlock, String address);
}
