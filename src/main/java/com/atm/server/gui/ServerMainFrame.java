package com.atm.server.gui;

import com.atm.server.persistence.DatabasePersistence;
import com.atm.server.service.AccountService;
import com.atm.server.service.AccountServiceImpl;
import com.atm.common.logging.LoggingConfig;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ServerMainFrame 类用于创建 ATM 服务端管理系统的主界面，包含账户管理、交易记录查询和连接监控等功能面板。
 */
public class ServerMainFrame extends JFrame {
    private static final Logger LOGGER = LoggingConfig.getLogger(ServerMainFrame.class);
    private JLabel statusLabel; // 用于显示服务器状态信息的标签
    private AccountManagementPanel accountPanel;// 账户管理面板对象
    private static ConnectionMonitorPanel connectionMonitorPanel;  // 连接监控面板对象，使用静态变量确保全局唯一
    private AccountService accountService;
    private static ServerMainFrame instance;

    /**
     * 构造函数，初始化服务器主界面。
     */
    public ServerMainFrame() {
        setTitle("ATM服务端管理系统");
        setSize(1000, 650);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // 初始化账户服务
        DatabasePersistence persistence = DatabasePersistence.getInstance();
        this.accountService = new AccountServiceImpl(persistence);
        DatabasePersistence.getInstance().testConnection();

        // 设置窗口图标
        try {
            setIconImage(new ImageIcon("bank_logo.png").getImage());
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "无法加载图标: {0}", e.getMessage());
        }

        initComponents();
        setVisible(true);
        LOGGER.info("服务器主界面初始化完成");
    }

    /**
     * 初始化窗口的各个组件，包括顶部状态栏、中部选项卡面板和底部版权信息面板。
     */
    private void initComponents() {
        // 主面板
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 顶部状态栏
        statusLabel = new JLabel("ATM服务器已启动，监听端口: 8888", JLabel.CENTER);
        statusLabel.setFont(new Font("微软雅黑", Font.BOLD, 16));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        statusLabel.setForeground(new Color(186, 0, 0));

        // 中部内容面板 - 改为使用选项卡
        JTabbedPane tabbedPane = new JTabbedPane();

        // 账户管理面板
        accountPanel = new AccountManagementPanel(accountService);
        accountPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                "账户管理",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("微软雅黑", Font.BOLD, 14),
                new Color(186, 0, 0)
        ));
        tabbedPane.addTab("账户管理", accountPanel);

        // 交易记录查询面板
        TransactionQueryPanel transactionPanel = new TransactionQueryPanel(accountService);
        transactionPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                "交易记录查询",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("微软雅黑", Font.BOLD, 14),
                new Color(186, 0, 0)
        ));
        tabbedPane.addTab("交易记录", transactionPanel);

        // 连接监控面板
        if (connectionMonitorPanel == null){
            connectionMonitorPanel = new ConnectionMonitorPanel();
            connectionMonitorPanel.setBorder(BorderFactory.createTitledBorder(
                    BorderFactory.createLineBorder(new Color(200, 200, 200)),
                    "连接监控",
                    TitledBorder.LEFT,
                    TitledBorder.TOP,
                    new Font("微软雅黑", Font.BOLD, 14),
                    new Color(186, 0, 0)
            ));
        }
        tabbedPane.addTab("连接监控", connectionMonitorPanel);

        // 底部版权信息
        JPanel footerPanel = new JPanel();
        JLabel copyrightLabel = new JLabel("© cy银行 版权所有 - 内部管理系统");
        copyrightLabel.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        copyrightLabel.setForeground(new Color(150, 150, 150));
        footerPanel.add(copyrightLabel);

        // 组合所有面板
        mainPanel.add(statusLabel, BorderLayout.NORTH);
        mainPanel.add(tabbedPane, BorderLayout.CENTER);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    /**
     * 静态方法，用于获取连接监控面板对象。
     * @return 连接监控面板对象
     */
    public static synchronized ConnectionMonitorPanel getConnectionMonitorPanel() {
        return connectionMonitorPanel;
    }


    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new ServerMainFrame();
        });
    }

    /**
     * 重写 setVisible 方法，在窗口显示时记录单例对象。
     * @param b 是否显示窗口
     */
    @Override
    public void setVisible(boolean b) {
        super.setVisible(b);
        if (b && instance == null) {
            instance = this;
        }
    }
}
