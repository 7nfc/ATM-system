package com.atm.client.gui;

import com.atm.client.ATMClient;
import com.atm.client.model.Response;
import com.atm.client.net.NetworkHandler;
import com.atm.client.model.Request;
import com.atm.common.constant.Constants;
import com.atm.server.model.Transaction;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ATM系统主菜单界面，提供各种银行操作功能
 */
public class MainMenuFrame extends JFrame {
    private static final Logger LOGGER = Logger.getLogger(MainMenuFrame.class.getName());
    private final NetworkHandler networkHandler;// 网络处理器
    private final String accountNumber;//当前账号
    private Timer timeoutTimer;// 超时定时器

    /**
     * 构造函数
     * @param networkHandler 网络处理器
     * @param username 用户名
     * @param accountNumber 账号
     */
    public MainMenuFrame(NetworkHandler networkHandler, String username, String accountNumber) {
        this.networkHandler = networkHandler;
        this.accountNumber = accountNumber;

        setTitle("cy银行ATM系统");
        setSize(600, 450);
        setLocationRelativeTo(null);
        setResizable(false);

        initComponents(username, accountNumber);

        startTimeoutTimer();
        setVisible(true);
    }

    /**
     * 初始化界面组件
     * @param username 用户名
     * @param accountNumber 账号
     */
    private void initComponents(String username, String accountNumber) {
        // 主面板
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        mainPanel.setBackground(new Color(248, 248, 248));

        // 顶部用户信息面板
        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 10));
        userPanel.setBackground(new Color(248, 248, 248));

        JLabel welcomeLabel = new JLabel("欢迎您，" + username);
        welcomeLabel.setFont(new Font("微软雅黑", Font.BOLD, 18));

        JLabel accountLabel = new JLabel("账号: " + accountNumber);
        accountLabel.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        accountLabel.setForeground(new Color(100, 100, 100));

        userPanel.add(welcomeLabel);
        userPanel.add(accountLabel);

        // 功能按钮面板
        JPanel buttonPanel = new JPanel(new GridLayout(2, 3, 15, 15));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        buttonPanel.setBackground(new Color(248, 248, 248));

        // 创建统一风格的按钮
        JButton queryBtn = createMenuButton("查询余额", "balance_icon.png");
        JButton depositBtn = createMenuButton("存款", "deposit_icon.png");
        JButton withdrawBtn = createMenuButton("取款", "withdraw_icon.png");
        JButton transferBtn = createMenuButton("转账", "transfer_icon.png");
        JButton changePwdBtn = createMenuButton("修改密码", "password_icon.png");
        JButton logoutBtn = createMenuButton("退出登录", "logout_icon.png");
        JButton transactionBtn = createMenuButton("交易记录", "transaction_icon.png");

        // 添加音乐控制按钮到用户面板
        JButton musicToggleBtn = new JButton("音乐: 开");
        musicToggleBtn.setBackground(new Color(240, 240, 240));
        musicToggleBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)// 内边距
        ));
        musicToggleBtn.addActionListener(e -> {
            ATMClient.getMusicPlayer().toggleMute();
            updateMusicButtonText(musicToggleBtn); // 更新按钮文本
        });
        musicToggleBtn.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        musicToggleBtn.setFocusPainted(false);

        userPanel.add(musicToggleBtn);

        // 添加事件监听器
        queryBtn.addActionListener(e -> handleQueryBalance());
        depositBtn.addActionListener(e -> handleDeposit());
        withdrawBtn.addActionListener(e -> handleWithdraw());
        transferBtn.addActionListener(e -> new TransferFrame(networkHandler, accountNumber));
        changePwdBtn.addActionListener(e -> handleChangePassword());
        logoutBtn.addActionListener(e -> handleLogout());
        transactionBtn.addActionListener(e -> handleTransactionQuery());

        // 添加按钮到面板
        buttonPanel.add(queryBtn);
        buttonPanel.add(depositBtn);
        buttonPanel.add(withdrawBtn);
        buttonPanel.add(transferBtn);
        buttonPanel.add(changePwdBtn);
        buttonPanel.add(logoutBtn);
        buttonPanel.add(transactionBtn);

        // 底部版权信息
        JPanel footerPanel = new JPanel();
        footerPanel.setBackground(new Color(248, 248, 248));
        JLabel copyrightLabel = new JLabel("© cy银行 版权所有");
        copyrightLabel.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        copyrightLabel.setForeground(new Color(150, 150, 150));
        footerPanel.add(copyrightLabel);

        // 组合所有面板
        mainPanel.add(userPanel, BorderLayout.NORTH);
        mainPanel.add(buttonPanel, BorderLayout.CENTER);
        mainPanel.add(footerPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    /**
     * 创建统一风格的菜单按钮
     * @param text 按钮文本
     * @param iconPath 图标路径
     * @return 创建好的按钮
     */
    private JButton createMenuButton(String text, String iconPath) {
        JButton button = new JButton(text, new ImageIcon(iconPath));
        button.setBackground(Color.WHITE);
        button.setForeground(new Color(60, 60, 60));
        button.setFont(new Font("微软雅黑", Font.BOLD, 14));
        button.setFocusPainted(false);//移除按钮获得焦点时的虚线框，保持界面整洁
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 220, 220), 1),
                BorderFactory.createEmptyBorder(15, 5, 15, 5)// 内边距
        ));
        button.setVerticalTextPosition(SwingConstants.BOTTOM);
        button.setHorizontalTextPosition(SwingConstants.CENTER);
        return button;
    }

    /**
     * 更新音乐按钮文本
     * @param button 音乐按钮
     */
    private void updateMusicButtonText(JButton button) {
        if (ATMClient.getMusicPlayer().isPlaying()) {
            button.setText("音乐: 开");
        } else {
            button.setText("音乐: 关");
        }
    }

    /**
     * 处理查询余额操作
     */
    private void handleQueryBalance() {
        resetTimeoutTimer();
        try {
            Request request = new Request(Constants.ACTION_QUERY_BALANCE, accountNumber, null);
            Response response = (Response) networkHandler.sendRequest(request);

            if (response.isSuccess()) {
                // 从Map中获取余额数据
                Map<String, Object> data = (Map<String, Object>) response.getData();
                Double balanceValue = (Double) data.get("balance");
                String balance = String.format("%.2f", balanceValue);
                JOptionPane.showMessageDialog(this, "余额: " + balance);
            }
            else {
                handleErrorResponse(response, "查询");
            }
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "查询失败：网络连接异常", ex);
            JOptionPane.showMessageDialog(this, "查询失败：网络连接异常");
            ex.printStackTrace();
        }
    }

    /**
     * 处理存款操作
     */
    private void handleDeposit() {
        resetTimeoutTimer();
        try {
            String amountStr = JOptionPane.showInputDialog(this, "请输入存款金额:");
            if (amountStr == null || amountStr.trim().isEmpty()) return;

            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                JOptionPane.showMessageDialog(this, "存款金额必须大于0");
                return;
            }

            Request request = new Request(Constants.ACTION_DEPOSIT, accountNumber, null);
            request.setAmount(String.valueOf(amount));

            Response response = (Response) networkHandler.sendRequest(request);
            if (response.isSuccess()) {
                // 从Map中获取余额数据
                Map<String, Object> data = (Map<String, Object>) response.getData();
                Double balanceValue = (Double) data.get("balance");
                String balance = String.format("%.2f", balanceValue);
                JOptionPane.showMessageDialog(this,
                        "存款成功，存入金额: " + amount + "\n当前余额: " + balance);
            } else {
                handleErrorResponse(response, "存款");
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "请输入有效的金额数字");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "存款操作失败，请重试");
            ex.printStackTrace();
        }
    }

    /**
     * 处理取款操作
     */
    private void handleWithdraw() {
        resetTimeoutTimer();
        try {
            String amountStr = JOptionPane.showInputDialog(this, "请输入取款金额:");
            if (amountStr == null || amountStr.trim().isEmpty()) return;

            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                JOptionPane.showMessageDialog(this, "取款金额必须大于0");
                return;
            }

            Request request = new Request(Constants.ACTION_WITHDRAW, accountNumber, null);
            request.setAmount(String.valueOf(amount));

            Response response = (Response) networkHandler.sendRequest(request);
            if (response.isSuccess()) {
                // 从Map中获取余额数据
                Map<String, Object> data = (Map<String, Object>) response.getData();
                Double balanceValue = (Double) data.get("balance");
                String balance = String.format("%.2f", balanceValue);
                //String balance = response.getData() != null ? response.getData().toString() : "0.00";
                JOptionPane.showMessageDialog(this,
                        "取款成功，取出金额: " + amount + "\n当前余额: " + balance);
            } else {
                handleErrorResponse(response, "取款");
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "请输入有效的金额数字");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "取款操作失败，请重试");
            ex.printStackTrace();
        }
    }

    /**
     * 处理修改密码操作
     */
    private void handleChangePassword() {
        resetTimeoutTimer();
        try {
            String oldPassword = new String(JOptionPane.showInputDialog(this, "请输入旧密码:"));
            if (oldPassword == null || oldPassword.isEmpty()) return;

            String newPassword = new String(JOptionPane.showInputDialog(this, "请输入新密码:"));
            if (newPassword == null || newPassword.isEmpty()) return;

            if (newPassword.length() < 6) {
                JOptionPane.showMessageDialog(this, "新密码长度不能少于6位");
                return;
            }

            Request request = new Request(Constants.ACTION_CHANGE_PASSWORD, accountNumber, oldPassword);
            request.setNewPassword(newPassword);

            Response response = (Response) networkHandler.sendRequest(request);
            if (response.isSuccess()) {
                JOptionPane.showMessageDialog(this, "密码修改成功");
            } else {
                handleErrorResponse(response, "密码修改");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "密码修改失败，请重试");
            ex.printStackTrace();
        }
    }

    /**
     * 处理退出登录操作
     */
    private void handleLogout() {
        try {
            Request request = new Request(Constants.ACTION_LOGOUT, accountNumber, null);
            Response response = (Response) networkHandler.sendRequest(request);

            if (response.isSuccess()) {
                networkHandler.closeConnection();
                new LoginFrame();
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "退出登录失败: " + response.getError());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "退出登录时发生错误");
            ex.printStackTrace();
        }
    }

    /**
     * 处理查询流水操作
     */
    private void handleTransactionQuery() {
        resetTimeoutTimer();
        Request request = new Request(Constants.ACTION_QUERY_TRANSACTIONS, accountNumber, null);
        try {
            Response response = (Response) networkHandler.sendRequest(request);

            if (response.isSuccess()) {
                List<Transaction> transactions = response.getTransactionData();
                showTransactionRecords(transactions);
            } else {
                JOptionPane.showMessageDialog(this, "查询失败: " + response.getError());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "查询错误: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    /**
     * 显示交易记录
     * @param transactions 交易记录列表
     */
    private void showTransactionRecords(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            JOptionPane.showMessageDialog(this, "没有找到交易记录", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // 创建表格模型
        DefaultTableModel model = new DefaultTableModel();
        model.setColumnIdentifiers(new String[]{"交易时间", "交易类型", "金额", "关联账户", "备注"});

        // 格式化日期
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        // 添加数据到表格
        for (Transaction t : transactions) {
            model.addRow(new Object[]{
                    sdf.format(t.getTransactionTime()),
                    t.getTransactionType(),
                    String.format("%.2f", t.getAmount()),
                    t.getRelatedAccount() == null ? "N/A" : t.getRelatedAccount(),
                    t.getRemark() == null ? "" : t.getRemark()
            });
        }

        // 创建表格并显示
        new TransactionHistoryFrame(transactions).setVisible(true);
    }

    /**
     * 处理错误响应
     * @param response 服务器响应
     * @param operation 操作名称
     */
    private void handleErrorResponse(Response response, String operation) {
        if (response.getError() != null) {
            switch (response.getError()) {
                case "account_not_exist":
                    JOptionPane.showMessageDialog(this, operation + "失败：账户不存在");
                    break;
                case "insufficient_funds":
                    JOptionPane.showMessageDialog(this, operation + "失败：余额不足");
                    break;
                case "invalid_amount":
                    JOptionPane.showMessageDialog(this, operation + "失败：金额无效");
                    break;
                case "password_mismatch":
                    JOptionPane.showMessageDialog(this, operation + "失败：密码错误");
                    break;
                case "same_account":
                    JOptionPane.showMessageDialog(this, operation + "失败：不能操作同一账户");
                    break;
                default:
                    JOptionPane.showMessageDialog(this, operation + "失败：" + response.getError());
            }
        } else {
            JOptionPane.showMessageDialog(this, operation + "失败：未知错误");
        }
    }


    /**
     * 启动超时定时器
     */
    private void startTimeoutTimer() {
        timeoutTimer = new Timer();
        timeoutTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(() -> {
                    try {
                        handleLogout();
                        JOptionPane.showMessageDialog(MainMenuFrame.this, "超时未操作,已自动退出");
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(MainMenuFrame.this, "超时未操作,已自动退出");
                    }
                });
            }
        }, Constants.TIMEOUT);//公共常量定义超时时间（30000ms）
    }

    /**
     * 重置超时定时器
     */
    private void resetTimeoutTimer() {
        if (timeoutTimer != null) {
            timeoutTimer.cancel();//取消原有定时器
        }
        timeoutTimer = new Timer();
        startTimeoutTimer();//重新启动定时器
    }

    @Override
    public void dispose() {
        if (timeoutTimer != null) {
            timeoutTimer.cancel();//取消定时器
            timeoutTimer = null;
        }
        super.dispose();
    }
}
