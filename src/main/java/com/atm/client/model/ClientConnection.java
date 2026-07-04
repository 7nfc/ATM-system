package com.atm.client.model;

import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Logger;

/**
 * 表示一个客户端连接，包含其属性和状态。
 * 它跟踪连接细节、用户信息和活动时间戳。
 */
public class ClientConnection {
    private static final Logger LOGGER=Logger.getLogger(ClientConnection.class.getName());
    // 连接属性
    private String username; // 已登录的用户名
    private String accountNumber;// 关联的账号
    private String ipAddress; // 客户端IP地址
    private LocalDateTime connectTime;// 连接建立时间
    private Socket socket;// 网络套接字
    private boolean isLoggedIn; // 登录状态标志
    private LocalDateTime lastActivityTime;// 最后活动时间戳

    /**
     * 使用给定的套接字构造一个新的 ClientConnection
     *
     * @param socket 客户端的网络套接字（不能为null）
     * @throws IllegalArgumentException 如果套接字为null
     */
    public ClientConnection(Socket socket) {
        if (socket == null) {
            throw new IllegalArgumentException("Socket cannot be null");
        }
        this.socket = socket;
        this.ipAddress = socket.getInetAddress().getHostAddress();
        this.connectTime = LocalDateTime.now();
        this.lastActivityTime = LocalDateTime.now();
        this.isLoggedIn = false;
    }

    /**
     * @return 与此连接关联的用户名
     */
    public String getUsername() {
        return username;
    }

    /**
     * 设置用户名并更新登录状态。
     *
     * @param username 要设置的用户名
     */
    public void setUsername(String username) {
        this.username = username;
        this.isLoggedIn = (username != null);
    }

    /**
     * @return 与此连接关联的账号
     */
    public String getAccountNumber() {
        return accountNumber;
    }

    /**
     * 设置此连接的账号。
     *
     * @param accountNumber 要设置的账号
     */
    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    /**
     * @return 此连接的IP地址
     */
    public String getIpAddress() {
        return ipAddress;
    }

    /**
     * @return 格式化的连接时间字符串（yyyy-MM-dd HH:mm:ss）
     */
    public String getConnectTime() {
        return connectTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * @return 格式化的最后活动时间字符串（yyyy-MM-dd HH:mm:ss）
     */
    public String getLastActivityTime() {
        return lastActivityTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 将最后活动时间更新为当前时间。
     */
    public void updateActivityTime() {
        this.lastActivityTime = LocalDateTime.now();
    }

    /**
     * @return 如果客户端已登录则返回true，否则返回false
     */
    public boolean isLoggedIn() {
        return isLoggedIn;
    }

    /**
     * @return 此连接的网络套接字
     */
    public Socket getSocket() {
        return socket;
    }

    /**
     * 设置此连接的IP地址。
     *
     * @param hostAddress 要设置的IP地址
     */
    public void setIpAddress(String hostAddress) {
        this.ipAddress = hostAddress;
    }
}