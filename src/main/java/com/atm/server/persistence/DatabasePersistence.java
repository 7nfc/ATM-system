package com.atm.server.persistence;

import com.atm.server.model.Account;
import com.atm.common.logging.LoggingConfig;
import com.atm.server.model.Transaction;

import javax.swing.*;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 实现账户和交易的数据库持久化操作。
 使用单例模式确保只有一个实例。
 实现 TransactionPersistence 接口以支持交易相关操作。
 */
public class DatabasePersistence implements TransactionPersistence {
    private static final Logger LOGGER = LoggingConfig.getLogger(DatabasePersistence.class);
    private static DatabasePersistence instance;

    public DatabasePersistence() {
    }

    /**
     获取单例实例，必要时进行初始化。
     @return DatabasePersistence 实例
     */
    public static synchronized DatabasePersistence getInstance() {
        if (instance == null) {
            instance = new DatabasePersistence();
            createTableIfNotExists();

            // 添加表创建验证
            if (!instance.createTransactionTable()) {
                LOGGER.severe("交易记录表创建失败，系统功能将受限");
                JOptionPane.showMessageDialog(null,
                        "交易记录表创建失败，交易功能将不可用\n请检查数据库连接和权限",
                        "严重错误",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
        return instance;
    }

    /**
     如果数据库表不存在则创建所需的表。
     */
    private static void createTableIfNotExists() {
        LOGGER.info("检查数据库表是否存在");
        String sql = "CREATE TABLE IF NOT EXISTS accounts (" +
                "id INT AUTO_INCREMENT PRIMARY KEY," +
                "username VARCHAR(50) NOT NULL," +
                "account_number VARCHAR(20) UNIQUE NOT NULL," +
                "password VARCHAR(100) NOT NULL," +
                "balance DOUBLE NOT NULL," +
                "status VARCHAR(10) NOT NULL" +
                ")";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
            LOGGER.info("数据库表检查/创建完成");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "创建表时出错: {0}", e.getMessage());
        }
    }

    /**
     将账户保存到数据库（插入或更新）。
     @param account 要保存的账户
     @return 成功返回 true
     */
    public boolean save(Account account) {
        LOGGER.log(Level.FINE, "保存账户: {0}", account.getAccountNumber());
        String sql = "INSERT INTO accounts (username, account_number, password, balance, status) " +
                "VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE " +
                "username = VALUES(username), password = VALUES(password), " +
                "balance = VALUES(balance), status = VALUES(status)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, account.getUsername());
            stmt.setString(2, account.getAccountNumber());
            stmt.setString(3, account.getPassword());
            stmt.setDouble(4, account.getBalance());
            stmt.setString(5, account.getStatus());

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                LOGGER.log(Level.INFO, "账户保存成功：{0}，余额：{1}",
                        new Object[]{account.getAccountNumber(), account.getBalance()});
                return true;
            }

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "保存账户时出错: {0}", e.getMessage());
        }
        return false;
    }


    /**
     从数据库加载指定账户。
     @param accountNumber 要加载的账户号
     @return 加载的账户，如果不存在则返回 null
     */
    public Account loadAccount(String accountNumber) {
        String sql = "SELECT * FROM accounts WHERE account_number = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, accountNumber);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {// 检查是否有结果
                return new Account(
                        rs.getString("username"),
                        rs.getString("account_number"),
                        rs.getString("password"),
                        rs.getDouble("balance"),
                        rs.getString("status")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     从数据库加载所有账户。
     @return 包含所有账户的映射
     */
    public Map<String, Account> getAccountMap() {
        System.out.println("正在从数据库加载所有账户...");
        Map<String, Account> accounts = new HashMap<>();
        String sql = "SELECT * FROM accounts";// 确保表名正确

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Account account = new Account(
                        rs.getString("username"),
                        rs.getString("account_number"),
                        rs.getString("password"),
                        rs.getDouble("balance"),
                        rs.getString("status")
                );
                accounts.put(account.getAccountNumber(), account);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        System.out.println("加载完成，共 " + accounts.size() + " 个账户");
        return accounts;
    }

    /**
     从数据库删除指定账户。
     @param accountNumber 要删除的账户号
     @return 成功返回 true
     */
    public boolean deleteAccount(String accountNumber) {
        String sql = "DELETE FROM accounts WHERE account_number = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, accountNumber);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     批量保存多个账户到数据库。
     @param accounts 要保存的账户映射
     @return 成功返回 true
     */
    public boolean saveAll(Map<String, Account> accounts) {
        Connection conn = null;
        boolean success = true;

        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); // 开始事务

            // 1. 清空表
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("DELETE FROM accounts"); // 使用DELETE而非TRUNCATE，更安全
            }

            // 2. 批量插入新数据
            String sql = "INSERT INTO accounts (username, account_number, password, balance, status) " +
                    "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                for (Account account : accounts.values()) {
                    // 数据验证
                    if (account.getAccountNumber() == null || account.getAccountNumber().isEmpty() ||
                            account.getPassword() == null || account.getPassword().isEmpty()) {
                        throw new SQLException("无效账户数据: 账号或密码为空");
                    }

                    stmt.setString(1, account.getUsername());
                    stmt.setString(2, account.getAccountNumber());
                    stmt.setString(3, account.getPassword());
                    stmt.setDouble(4, account.getBalance());
                    stmt.setString(5, account.getStatus());
                    stmt.addBatch();
                }
                stmt.executeBatch();
            }

            conn.commit(); // 提交事务
            LOGGER.info("成功批量保存 " + accounts.size() + " 个账户");
        } catch (SQLException e) {
            success = false;
            LOGGER.log(Level.SEVERE, "批量保存账户失败: " + e.getMessage(), e);
            if (conn != null) {
                try {
                    conn.rollback(); // 回滚事务
                } catch (SQLException ex) {
                    LOGGER.log(Level.SEVERE, "回滚事务失败: " + ex.getMessage(), ex);
                }
            }
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true); // 恢复自动提交模式
                    conn.close();
                } catch (SQLException e) {
                    LOGGER.log(Level.WARNING, "关闭连接失败: " + e.getMessage(), e);
                }
            }
        }
        return success;
    }

    /**
     刷新账户数据缓存。
     */
    public void refreshCache() {
        // 如果有缓存机制，这里实现缓存刷新逻辑
        LOGGER.info("刷新账户数据缓存");
    }

    /**
     测试数据库连接。
     */
    public void testConnection() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn != null) {
                System.out.println("数据库连接成功");
            } else {
                System.out.println("数据库连接失败");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     如果交易表不存在则创建它。
     @return 成功返回 true
     */
    public boolean createTransactionTable() {
        String sql = "CREATE TABLE IF NOT EXISTS transactions (" +
                "transaction_id VARCHAR(36) PRIMARY KEY," +
                "account_number VARCHAR(20) NOT NULL," +
                "transaction_type VARCHAR(20) NOT NULL," +
                "amount DOUBLE NOT NULL," +
                "transaction_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "related_account VARCHAR(20)," +
                "remark VARCHAR(100)," +
                "INDEX idx_account (account_number)," +
                "INDEX idx_time (transaction_time)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
            return true;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "创建交易记录表失败", e);
            return false;
        }
    }

    /**
     更新账户信息。
     @param account 要更新的账户
     @return 成功返回 true
     */
    public boolean updateAccount(Account account) {
        String sql = "UPDATE accounts SET balance = ?, password = ?, status = ? " +
                "WHERE account_number = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // 正确设置4个参数
            pstmt.setDouble(1, account.getBalance());
            pstmt.setString(2, account.getPassword());
            pstmt.setString(3, account.getStatus());
            pstmt.setString(4, account.getAccountNumber());  // WHERE条件

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "更新账户失败", e);
            return false;
        }
    }

    /**
     将交易记录保存到数据库。
     @param transaction 要保存的交易
     @return 成功返回 true
     */
    @Override
    public boolean saveTransaction(Transaction transaction) {
        String sql = "INSERT INTO transactions " +
                "(transaction_id, account_number, transaction_type, amount, " +
                "transaction_time, related_account, remark) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, transaction.getTransactionId());
            pstmt.setString(2, transaction.getAccountNumber());
            pstmt.setString(3, transaction.getTransactionType());
            pstmt.setDouble(4, transaction.getAmount());
            pstmt.setTimestamp(5, new Timestamp(transaction.getTransactionTime().getTime()));
            pstmt.setString(6, transaction.getRelatedAccount());
            pstmt.setString(7, transaction.getRemark());

            int rowsAffected = pstmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "保存交易记录失败: {0}", e.getMessage());
            return false;
        }
    }

}