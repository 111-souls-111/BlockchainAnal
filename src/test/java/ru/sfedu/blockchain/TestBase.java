package ru.sfedu.blockchain;

import ru.sfedu.blockchain.beans.Block;
import ru.sfedu.blockchain.beans.Transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public abstract class TestBase {

    protected Block createBlock() {
        return new Block(1L, "0xhash1", "0xparent1", LocalDateTime.of(2026, 1, 1, 12, 0), 2);
    }

    protected Block createSecondBlock() {
        return new Block(2L, "0xhash2", "0xparent2", LocalDateTime.of(2026, 1, 2, 13, 30), 5);
    }

    protected Transaction createTransaction() {
        Transaction transaction = new Transaction("0xtx1", new BigDecimal("10.50"));
        transaction.setTimestamp(LocalDateTime.of(2026, 2, 3, 10, 15));
        transaction.setBlockNumber(1L);
        transaction.setFromAddress("0xfrom");
        transaction.setToAddress("0xto");
        transaction.setStatus(Boolean.TRUE);
        return transaction;
    }

    protected List<Block> createBlocks() {
        List<Block> blocks = new ArrayList<>();
        blocks.add(createBlock());
        blocks.add(createSecondBlock());
        return blocks;
    }
}
