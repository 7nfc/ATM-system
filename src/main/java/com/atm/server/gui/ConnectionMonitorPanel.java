package com.atm.server.gui;

import com.atm.client.model.ClientConnection;
import com.atm.common.logging.LoggingConfig;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ConnectionMonitorPanel 类用于创建一个连接监控面板，该面板可以实时显示客户端的连接状态，并记录连接相关的日志信息。
 */
public class ConnectionMonitorPanel extends JPanel {
    private static final Logger LOGGER = LoggingConfig.getLogger(ConnectionMonitorPanel.class);
    private JTable connectionTable; // 用于显示客户端连接信息的表格
    private DefaultTableModel tableModel; // 表格的数据模型
    private Map<String, ClientConnection> activeConnections = new HashMap<>(); // 存储当前活跃的客户端连接信息，键为客户端 IP 地址，值为 ClientConnection 对象
    private JTextArea logTextArea;

    /**
     * 构造函数，初始化连接监控面板。
     */
    public ConnectionMonitorPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("连接监控"));

        String[] columns = {"状态", "用户名", "账号", "IP地址", "连接时间", "最后活动时间"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return columnIndex == 0 ? Boolean.class : String.class;
            }
        };

        connectionTable = new JTable(tableModel);
        connectionTable.setRowHeight(25);
        // 设置列宽
        connectionTable.getColumnModel().getColumn(0).setPreferredWidth(60);  // 状态列
        connectionTable.getColumnModel().getColumn(1).setPreferredWidth(80); // 用户名
        connectionTable.getColumnModel().getColumn(2).setPreferredWidth(110); // 账号
        connectionTable.getColumnModel().getColumn(3).setPreferredWidth(120); // IP地址
        connectionTable.getColumnModel().getColumn(4).setPreferredWidth(200); // 连接时间
        connectionTable.getColumnModel().getColumn(5).setPreferredWidth(200); // 最后活动时间

        JScrollPane tableScrollPane = new JScrollPane(connectionTable);
        add(tableScrollPane, BorderLayout.CENTER);

        // Log
        logTextArea = new JTextArea(5, 20);
        logTextArea.setEditable(false);
        add(new JScrollPane(logTextArea), BorderLayout.SOUTH);

        LOGGER.info("连接监控面板初始化完成");

    }

    /**
     * 添加一个新的客户端连接信息到面板中，并更新表格和日志信息。
     * @param conn 新的客户端连接对象
     */
    public void addConnection(ClientConnection conn) {
        // 在事件调度线程中执行更新操作，确保线程安全
        SwingUtilities.invokeLater(() -> {
            LOGGER.log(Level.INFO, "添加新连接: {0}", conn.getIpAddress());
            activeConnections.put(conn.getIpAddress(), conn);
            updateTable();
            appendLog("新连接: " + conn.getIpAddress() + " 于 " + conn.getConnectTime());
        });
    }

    /**
     * 根据客户端 IP 地址移除对应的客户端连接信息，并更新表格和日志信息。
     * @param ipAddress 要移除的客户端 IP 地址
     */
    public void removeConnection(String ipAddress) {
        ClientConnection conn = activeConnections.remove(ipAddress);
        if (conn != null) {
            updateTable();
            appendLog("连接关闭: " + ipAddress);
            LOGGER.info("移除客户端连接，IP地址: " + conn.getIpAddress());
        }
    }

    /**
     * 更新指定客户端连接的信息，并更新表格显示。
     * @param conn 要更新的客户端连接对象
     */
    public void updateConnection(ClientConnection conn) {
        if (activeConnections.containsKey(conn.getIpAddress())) {
            conn.updateActivityTime();
            activeConnections.put(conn.getIpAddress(), conn);
            updateTable();
            LOGGER.info("更新客户端连接，IP地址: " + conn.getIpAddress());
        }
    }

    /**
     * 根据活跃连接集合中的信息更新表格显示。
     */
    private void updateTable() {
        SwingUtilities.invokeLater(() -> {
            tableModel.setRowCount(0);// 清空表格
            for (ClientConnection conn : activeConnections.values()) {
                tableModel.addRow(new Object[]{
                        conn.isLoggedIn(),
                        conn.getUsername() != null ? conn.getUsername() : "未登录",
                        conn.getAccountNumber() != null ? conn.getAccountNumber() : "N/A",
                        conn.getIpAddress(),
                        conn.getConnectTime(),
                        conn.getLastActivityTime()
                });
            }
        });
    }

    /**
     * 在日志文本区域追加一条日志信息。
     * @param logMessage 要追加的日志信息
     */
    public void appendLog(String logMessage) {
        SwingUtilities.invokeLater(() -> {
            logTextArea.append(logMessage + "\n");
            logTextArea.setCaretPosition(logTextArea.getDocument().getLength());
            LOGGER.fine("在日志区域追加日志信息: " + logMessage);
        });
    }
}