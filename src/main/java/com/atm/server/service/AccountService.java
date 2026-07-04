package com.atm.server.service;

import com.atm.server.model.Account;
import com.atm.server.model.Transaction;

import java.util.List;
import java.util.Map;

/**
 * 账户服务接口，定义了账户相关的业务操作。
 */
public interface AccountService {
    /**
     * 加载指定账户信息。
     *
     * @param accountNumber 账户号码
     * @return 账户对象，如果账户不存在则返回 null
     */
    Account loadAccount(String accountNumber);
    /**
     * 保存账户信息。
     *
     * @param account 要保存的账户对象
     * @return 操作成功返回 true，否则返回 false
     */
    boolean save(Account account);
    /**
     * 创建新账户。
     *
     * @param username      用户名
     * @param accountNumber 账户号码
     * @param password      密码
     * @param balance       初始余额
     * @param status        账户状态
     * @return 新创建的账户对象
     */
    Account createAccount(String username, String accountNumber, String password, double balance, String status);
    /**
     * 删除账户。
     *
     * @param accountNumber 账户号码
     * @return 操作成功返回 true，否则返回 false
     */
    boolean deleteAccount(String accountNumber);

    /**
     * 获取所有账户信息。
     *
     * @return 包含所有账户信息的映射
     */
    Map<String, Account> getAllAccounts();
    /**
     * 重置账户密码。
     *
     * @param accountNumber 账户号码
     * @param newPassword   新密码
     * @return 操作成功返回 true，否则返回 false
     */
    boolean resetPassword(String accountNumber, String newPassword);
    /**
     * 保存所有账户信息。
     *
     * @param accounts 要保存的账户信息映射
     * @return 操作成功返回 true，否则返回 false
     */
    boolean saveAll(Map<String, Account> accounts);
    /**
     * 获取指定账户的交易记录。
     *
     * @param accountNumber 账户号码
     * @param currentPage   当前页码
     * @param pageSize      每页记录数
     * @return 交易记录列表
     */
    List<Transaction> getAccountTransactions(String accountNumber, int currentPage, int pageSize);

    /**
     * 保存交易记录。
     *
     * @param transaction 要保存的交易记录
     * @return 操作成功返回 true，否则返回 false
     */
    boolean saveTransaction(Transaction transaction);
    /**
     * 更新账户信息。
     *
     * @param account 要更新的账户对象
     * @return 操作成功返回 true，否则返回 false
     */
    boolean updateAccount(Account account);
    /**
     * 获取指定账户的交易记录总数。
     *
     * @param accountNumber 账户号码
     * @return 交易记录总数
     */
    int getTransactionCount(String accountNumber);

}