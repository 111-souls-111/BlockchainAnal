package ru.sfedu.blockchain.eth;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Optional;

public interface IEthereumRpcClient {

    long getChainId();

    long getBlockNumber();

    Optional<JsonNode> getBlockByNumber(long blockNumber, boolean fullTransactions);

    Optional<JsonNode> getBlockByHash(String blockHash, boolean fullTransactions);

    Optional<JsonNode> getTransactionReceipt(String transactionHash);

    List<JsonNode> getLogs(long fromBlock, long toBlock, String address);
}
