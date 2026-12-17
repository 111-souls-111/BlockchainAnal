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

public interface IBlockchainService extends AutoCloseable {

    OperationResult<IndexingResult> sync(BlockRange range);

    OperationResult<IndexingResult> syncFromLast();

    OperationResult<Boolean> startIndexing();

    OperationResult<Boolean> stopIndexing();

    OperationResult<IndexerStatus> getIndexerStatus();

    OperationResult<IndexerSpeed> getIndexerSpeed(TimeRange range);

    OperationResult<Block> getBlock(long blockNumber);

    OperationResult<Block> findBlockByHash(String blockHash);

    OperationResult<Transaction> getTransaction(String txHash);

    OperationResult<List<Transaction>> getTransactionsByAddress(String address);

    OperationResult<AddressSummary> getAddressSummary(String address);

    OperationResult<List<AddressSummary>> getTopAddresses(int limit);

    OperationResult<List<Token>> getTokens();

    OperationResult<List<TokenTransfer>> getTokenTransfers(String address);

    OperationResult<List<LogEvent>> getLogsByContract(String contractAddress);

    OperationResult<List<Anomaly>> getAnomalies();

    OperationResult<List<Reorganization>> getReorganizations();

    @Override
    void close();
}
