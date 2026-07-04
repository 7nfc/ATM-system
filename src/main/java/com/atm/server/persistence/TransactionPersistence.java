package com.atm.server.persistence;

import com.atm.server.model.Transaction;


/**
 * 定义了交易数据持久化的接口。
 * 实现该接口的类应提供交易数据的保存功能。
 * 该接口的主要目的是为了解耦数据存储的具体实现，
 * 使得系统可以更灵活地切换不同的持久化策略。
 */
public interface TransactionPersistence {
    /**
     * 将交易记录持久化到数据存储中。
     *
     * @param transaction 要保存的交易
     * @return 操作成功返回 true，否则返回 false
     */
    boolean saveTransaction(Transaction transaction);
}