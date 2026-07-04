package com.atm.server.service;

import com.atm.server.model.Account;
import com.atm.server.model.Transaction;
import com.atm.server.persistence.DatabaseConnection;
import com.atm.server.persistence.DatabasePersistence;

import java.sql.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.atm.common.logging.LoggingConfig;

/**
 * 提供账户和交易数据的服务。
 * 实现该接口的类应提供账户和交易数据的管理功能，
 * 包括账户的创建、查询、更新、删除等操作。
 */
public class AccountServiceImpl implements AccountService {
    private static final Logger LOGGER = LoggingConfig.getLogger(AccountServiceImpl.class);
    private final DatabasePersistence persistence;
    private Map<String, Account> accountCache;

    public AccountServiceImpl() {
        this.persistence = DatabasePersistence.getInstance();
    }

    /**
     * 构造函数，接受一个 DatabasePersistence 实例。
     *
     * @param persistence 用于数据持久化的实例
     */
    public AccountServiceImpl(DatabasePersistence persistence) {
        this.persistence = persistence;
    }


    /**
     * 更新账户信息。
     *
     * @param account 要更新的账户对象
     * @return 操作成功返回 true，否则返回 false
     */
    @Override
    public boolean updateAccount(Account account) {
        return persistence.updateAccount(account);
    }

    /**
     * 加载指定账户信息。
     *
     * @param accountNumber 账户号码
     * @return 账户对象，如果账户不存在则返回 null
     */
    @Override
    public Account loadAccount(String accountNumber) {
        Account account = persistence.loadAccount(accountNumber);
        if (account != null) {
            System.out.println("加载账户：" + account.getAccountNumber() +
                    "，余额：" + account.getBalance());
        }
        return account;
    }

    /**
     * 保存账户信息。
     *
     * @param account 要保存的账户对象
     * @return 操作成功返回 true，否则返回 false
     */
    @Override
    public boolean save(Account account) {
        // 确保账户被正确保存到数据库
        boolean saved = persistence.save(account);
        if (saved) {
            System.out.println("账户保存成功：" + account.getAccountNumber() +
                    "，余额：" + account.getBalance());
        } else {
            System.out.println("账户保存失败：" + account.getAccountNumber());
        }
        return saved;
    }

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
    @Override
    public Account createAccount(String username, String accountNumber, String password,
                                 double balance, String status) {
        Account account = new Account(username, accountNumber, password, balance, status);
        if (save(account)) {
            return account;
        }
        return null;
    }

    /**
     * 删除账户。
     *
     * @param accountNumber 账户号码
     * @return 操作成功返回 true，否则返回 false
     */
    @Override
    public boolean deleteAccount(String accountNumber) {
        return persistence.deleteAccount(accountNumber);
    }

    /**
     * 获取所有账户信息。
     *
     * @return 包含所有账户信息的映射
     */
    @Override
    public Map<String, Account> getAllAccounts() {
        if (accountCache == null) {
            refreshAccountData();
        }
        return accountCache;
    }

    /**
     * 重置账户密码。
     *
     * @param accountNumber 账户号码
     * @param newPassword   新密码
     * @return 操作成功返回 true，否则返回 false
     */
    @Override
    public boolean resetPassword(String accountNumber, String newPassword) {
        LOGGER.log(Level.INFO, "尝试重置密码，账户: {0}", accountNumber);

        if (newPassword == null || newPassword.length() < 6) {
            LOGGER.log(Level.WARNING, "密码重置失败: 密码长度不足6位");
            return false;
        }

        Account account = persistence.loadAccount(accountNumber);
        if (account == null) {
            LOGGER.log(Level.WARNING, "密码重置失败: 账户不存在");
            return false;
        }

        account.setPassword(newPassword);
        boolean result = persistence.save(account);

        if (result) {
            LOGGER.log(Level.INFO, "密码重置成功，账户: {0}", accountNumber);
        } else {
            LOGGER.log(Level.WARNING, "密码重置失败: 数据库保存失败");
        }

        return result;
    }

    /**
     * 批量保存所有账户信息。
     *
     * @param accounts 要保存的账户映射
     * @return 操作成功返回 true，否则返回 false
     */
    @Override
    public boolean saveAll(Map<String, Account> accounts) {
        try {
            // 先清空现有账户
            persistence.saveAll(accounts);

            // 保存新账户
            boolean success = true;
            for (Account account : accounts.values()) {
                if (!persistence.save(account)) {
                    success = false;
                    LOGGER.log(Level.WARNING, "保存账户失败: " + account.getAccountNumber());
                }
            }

            // 强制刷新缓存
            persistence.refreshCache();
            return success;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "批量保存账户时发生异常", e);
            return false;
        }
    }

    /**
     * 获取指定账户的交易记录。
     *
     * @param accountNumber 账户号码
     * @param page          页码
     * @param pageSize      每页记录数
     * @return 交易记录列表
     */
    @Override
    public List<Transaction> getAccountTransactions(String accountNumber, int page, int pageSize) {
        if (accountNumber == null || accountNumber.isEmpty()) {
            LOGGER.warning("账号为空，无法查询交易记录");
            return Collections.emptyList();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT * FROM transactions WHERE account_number = ? " +
                             "ORDER BY transaction_time DESC LIMIT ? OFFSET ?")) {

            stmt.setString(1, accountNumber);
            stmt.setInt(2, pageSize); // 每页数量
            stmt.setInt(3, (page - 1) * pageSize);// 偏移量
            ResultSet rs = stmt.executeQuery();
            List<Transaction> transactions = new ArrayList<>();
            while (rs.next()) {// 遍历结果集
                Transaction transaction = new Transaction(
                        rs.getString("transaction_id"),
                        rs.getString("account_number"),
                        rs.getString("transaction_type"),
                        rs.getDouble("amount"),
                        rs.getTimestamp("transaction_time"),
                        rs.getString("related_account"),
                        rs.getString("remark")
                );
                transactions.add(transaction);
            }
            return transactions;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "查询交易记录失败 (账号: " + accountNumber + ")", e);
            return null;
        }
    }

    /**
     * 刷新账户数据缓存。
     */
    public void refreshAccountData() {
        accountCache = persistence.getAccountMap(); // 强制从数据库重新加载
    }

    /**
     * 保存交易记录。
     *
     * @param transaction 要保存的交易对象
     * @return 操作成功返回 true，否则返回 false
     */
    @Override
    public boolean saveTransaction(Transaction transaction) {
        return persistence.saveTransaction(transaction);
    }
    /**
     * 获取指定账户的交易记录总数。
     *
     * @param accountNumber 账户号码
     * @return 交易记录总数
     */
    @Override
    public int getTransactionCount(String accountNumber) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT COUNT(*) FROM transactions WHERE account_number = ?")) {

            stmt.setString(1, accountNumber);
            ResultSet rs = stmt.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "查询交易记录总数失败 (账号: " + accountNumber + ")", e);
            return 0;
        }

    }
}