package com.atm.server.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 管理 ATM 系统的数据库连接。
 使用 MySQL JDBC 驱动程序和连接池技术。
 */
public class DatabaseConnection {
    // 数据库连接参数
    private static final String URL = getConfig(
            "ATM_DB_URL",
            "jdbc:mysql://localhost:3306/atm_system?useSSL=false&serverTimezone=UTC"
    );
    private static final String USER = getConfig("ATM_DB_USER", "root");
    private static final String PASSWORD = getConfig("ATM_DB_PASSWORD", "123456");

    // JDBC 驱动的静态初始化器
    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("加载MySQL驱动失败", e);
        }
    }

    /**
     获取新的数据库连接。
     @return 数据库连接对象
     @throws SQLException 如果连接失败
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static String getConfig(String key, String defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value;
    }
}
