package com.atm.server.gui;

import com.atm.common.logging.LoggingConfig;
import com.atm.server.ATMServer;
import com.atm.server.model.Account;
import com.atm.server.service.AccountService;
import com.atm.server.service.AccountServiceImpl;
import com.atm.server.util.ExcelUtil;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.util.*;
import java.util.List;
import java.util.logging.Logger;

/**
 * AccountManagementPanel 类用于创建一个账户管理面板，该面板允许用户进行账户的新增、删除、冻结/解冻、重置密码等操作，
 * 同时支持账户数据的导入和导出。
 */
public class AccountManagementPanel extends JPanel {
    private static final Logger LOGGER = LoggingConfig.getLogger(ATMServer.class);
    private JTable accountTable;
    private JButton addButton, deleteButton, freezeButton, resetPasswordButton;
    private AccountService accountService;
    private DefaultTableModel tableModel;
    private String[] columns = {"账号", "用户名", "余额", "状态"};
    private JButton exportBtn,importBtn;
    private boolean isLoading = false;// 防止重复加载

    /**
     * 构造函数，初始化账户管理面板。
     * @param accountService 账户服务对象，用于处理账户相关业务逻辑
     */
    public AccountManagementPanel(AccountService accountService) {
        this.accountService = accountService;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("账户管理"));

        // 初始化表格模型
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;// 表格单元格不可编辑
            }
        };
        accountTable = new JTable(tableModel);
        accountTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);// 单选模式
        // 创建表格并使用上述表格模型
        JScrollPane scrollPane = new JScrollPane(accountTable);
        add(scrollPane, BorderLayout.CENTER);

        // 初始化按钮
        initButtons();

        // 加载现有账户信息
        loadExistingAccounts();
    }

    /**
     * 初始化面板中的各个按钮，包括新增账户、删除账户、冻结/解冻、重置密码、导出 Excel、导入 Excel 和刷新数据按钮。
     */
    private void initButtons() {
        JPanel buttonPanel = new JPanel(new GridLayout(2, 3, 10, 10));
        buttonPanel.setBackground(new Color(248, 248, 248));

        addButton = new JButton("新增账户");
        deleteButton = new JButton("删除账户");
        freezeButton = new JButton("冻结/解冻");

        exportBtn = new JButton("导出Excel");
        importBtn = new JButton("导入Excel");
        resetPasswordButton = new JButton("重置密码");
        JButton refreshButton = new JButton("刷新数据");

        // 按钮样式
        styleButton(addButton, new Color(0, 120, 215));
        styleButton(deleteButton, new Color(215, 60, 0));
        styleButton(freezeButton, new Color(0, 120, 215));
        styleButton(resetPasswordButton, new Color(215, 60, 0));
        styleButton(exportBtn, new Color(0, 120, 215));
        styleButton(importBtn, new Color(215, 60, 0));
        styleButton(refreshButton, new Color(0, 120, 215));

        // 事件处理
        addButton.addActionListener(this::handleAddAccount);
        deleteButton.addActionListener(this::handleDeleteAccount);
        freezeButton.addActionListener(this::handleFreezeAccount);
        resetPasswordButton.addActionListener(this::handleResetPassword);
        exportBtn.addActionListener(this::handleExport);
        importBtn.addActionListener(this::handleImport);
        refreshButton.addActionListener(e -> loadExistingAccounts());

        buttonPanel.add(addButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(freezeButton);
        buttonPanel.add(resetPasswordButton);
        buttonPanel.add(exportBtn);
        buttonPanel.add(importBtn);
        buttonPanel.add(refreshButton);

        // 创建一个外层面板用于边距
        JPanel buttonContainer = new JPanel(new BorderLayout());
        buttonContainer.setBackground(new Color(248, 248, 248));
        buttonContainer.setBorder(BorderFactory.createEmptyBorder(10, 30, 10, 30));
        buttonContainer.add(buttonPanel, BorderLayout.CENTER);

        add(buttonContainer, BorderLayout.SOUTH);
    }

    /**
     * 设置按钮的样式，包括背景颜色、字体颜色、是否显示焦点框、字体和大小。
     * @param button 要设置样式的按钮
     * @param color 按钮的背景颜色
     */
    private void styleButton(JButton button, Color color) {
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setFont(new Font("微软雅黑", Font.BOLD, 14));
        button.setPreferredSize(new Dimension(90, 30));
    }

    /**
     * 加载现有账户信息到表格中，并在后台线程中执行刷新操作。
     */
    private void loadExistingAccounts() {
        LOGGER.info("开始刷新账户数据...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                // 强制刷新缓存
                ((AccountServiceImpl)accountService).refreshAccountData();
                return null;
            }

            @Override
            protected void done() {
                try {
                    tableModel.setRowCount(0); // Clear existing data
                    Map<String, Account> accounts = accountService.getAllAccounts();

                    if (accounts != null && !accounts.isEmpty()) {
                        List<Account> sortedAccounts = new ArrayList<>(accounts.values());
                        sortedAccounts.sort(Comparator.comparing(Account::getAccountNumber));

                        for (Account account : sortedAccounts) {
                            tableModel.addRow(new Object[]{
                                    account.getAccountNumber(),
                                    account.getUsername(),
                                    String.format("%.2f", account.getBalance()),
                                    account.getStatus()
                            });
                        }
                    }
                } finally {
                    LOGGER.info("账户数据刷新完成");
                    isLoading = false; // 释放锁，允许再次加载
                }
            }
        }.execute();
    }

    /**
     * 处理新增账户的操作，包括输入验证和创建新账户。
     * @param e 动作事件对象
     */
    private void handleAddAccount(ActionEvent e) {
        String newUsername = JOptionPane.showInputDialog(this, "请输入新用户名:");
        if (newUsername == null || newUsername.trim().isEmpty()) return;

        String newAccountNumber = JOptionPane.showInputDialog(this, "请输入新账户号:");
        if (newAccountNumber == null || newAccountNumber.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "账户号不能为空");
            return;
        }

        if (accountService.loadAccount(newAccountNumber) != null) {
            JOptionPane.showMessageDialog(this, "账户号已存在，请使用其他账号");
            return;
        }

        String newPassword = JOptionPane.showInputDialog(this, "请输入新密码:");
        if (newPassword == null || newPassword.length() < 6) {
            JOptionPane.showMessageDialog(this, "密码长度至少为6位");
            return;
        }

        Account newAccount = accountService.createAccount(
                newUsername,
                newAccountNumber,
                newPassword,
                0.0,
                "正常"
        );

        if (newAccount != null) {
            JOptionPane.showMessageDialog(this, "账户创建成功");
            tableModel.addRow(new Object[]{
                    newAccount.getAccountNumber(),
                    newAccount.getUsername(),
                    String.format("%.2f", newAccount.getBalance()),
                    newAccount.getStatus()
            });
        } else {
            JOptionPane.showMessageDialog(this, "账户创建失败");
        }
    }

    /**
     * 处理删除账户的操作，包括确认删除和更新表格显示。
     * @param e 动作事件对象
     */
    private void handleDeleteAccount(ActionEvent e) {
        int selectedRow = accountTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "请先选择要删除的账户");
            return;
        }

        String accountNumber = (String) tableModel.getValueAt(selectedRow, 0);
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "确定要删除账户 " + accountNumber + " 吗?",
                "确认删除",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            boolean isDeleted = accountService.deleteAccount(accountNumber);
            if (isDeleted) {
                tableModel.removeRow(selectedRow);
                JOptionPane.showMessageDialog(this, "账户删除成功");
            } else {
                JOptionPane.showMessageDialog(this, "账户删除失败");
            }
        }
    }

    /**
     * 处理冻结/解冻账户的操作，包括确认操作和更新表格显示。
     * @param e 动作事件对象
     */
    private void handleFreezeAccount(ActionEvent e) {
        int selectedRow = accountTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "请先选择要操作的账户");
            return;
        }

        String accountNumber = (String) tableModel.getValueAt(selectedRow, 0);
        Account account = accountService.loadAccount(accountNumber);
        if (account == null) {
            JOptionPane.showMessageDialog(this, "账户不存在");
            return;
        }

        String currentStatus = account.getStatus();
        String newStatus = "正常".equals(currentStatus) ? "冻结" : "正常";

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "确定要将账户 " + accountNumber + " 状态改为 " + newStatus + " 吗?",
                "确认操作",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            account.setStatus(newStatus);
            boolean isUpdated = accountService.save(account);
            if (isUpdated) {
                tableModel.setValueAt(newStatus, selectedRow, 3);
                JOptionPane.showMessageDialog(this, "账户状态已更新");
            } else {
                JOptionPane.showMessageDialog(this, "账户状态更新失败");
            }
        }
    }

    /**
     * 处理重置账户密码的操作，包括输入验证和确认操作。
     * @param e 动作事件对象
     */
    private void handleResetPassword(ActionEvent e) {
        int selectedRow = accountTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "请先选择要重置密码的账户");
            return;
        }

        String accountNumber = (String) tableModel.getValueAt(selectedRow, 0);
        String newPassword = JOptionPane.showInputDialog(this, "请输入新密码:");

        if (newPassword == null || newPassword.isEmpty()) {
            return;
        }

        if (newPassword.length() < 6) {
            JOptionPane.showMessageDialog(this, "密码长度不能少于6位");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "确定要重置账户 " + accountNumber + " 的密码吗?",
                "确认密码重置",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            boolean success = accountService.resetPassword(accountNumber, newPassword);
            if (success) {
                JOptionPane.showMessageDialog(this, "密码重置成功");
            } else {
                JOptionPane.showMessageDialog(this, "密码重置失败");
            }
        }
    }

    /**
     * 处理导出账户数据到 Excel 文件的操作。
     * @param e 动作事件对象
     */
    private void handleExport(ActionEvent e) {
        JFileChooser fileChooser = new JFileChooser();//文件选择器
        fileChooser.setDialogTitle("导出账户数据");
        fileChooser.setSelectedFile(new File("账户数据.xlsx"));

        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                Map<String, Account> accountMap = accountService.getAllAccounts();
                ExcelUtil.exportAccountsToExcel(new ArrayList<>(accountMap.values()),
                        fileChooser.getSelectedFile().getPath());
                JOptionPane.showMessageDialog(this, "导出成功！");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "导出失败: " + ex.getMessage(),
                        "错误", JOptionPane.ERROR_MESSAGE);
                ex.printStackTrace();
            }
        }
    }

    /**
     * 处理从 Excel 文件导入账户数据的操作，包括文件选择、数据验证和保存到数据库。
     * @param e 动作事件对象
     */
    private void handleImport(ActionEvent e) {
        JFileChooser fileChooser = new JFileChooser();//文件选择器
        fileChooser.setDialogTitle("选择Excel文件");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Excel文件", "xlsx"));

        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "导入将覆盖现有数据，确定继续吗？", "警告",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

            if (confirm == JOptionPane.YES_OPTION) {
                new SwingWorker<Boolean, Void>() {
                    private List<Account> accounts;
                    private String errorMessage;

                    @Override
                    protected Boolean doInBackground() throws Exception {
                        try {
                            // 1. 读取Excel文件
                            accounts = ExcelUtil.importAccountsFromExcel(
                                    fileChooser.getSelectedFile().getPath());

                            if (accounts == null || accounts.isEmpty()) {
                                errorMessage = "导入失败: 文件为空或格式不正确";
                                return false;
                            }

                            // 2. 准备数据
                            Map<String, Account> accountMap = new HashMap<>();
                            for (Account acc : accounts) {
                                // 数据验证
                                if (acc.getAccountNumber() == null || acc.getAccountNumber().isEmpty() ||
                                        acc.getPassword() == null || acc.getPassword().isEmpty()) {
                                    errorMessage = "导入失败: 账号或密码不能为空";
                                    return false;
                                }
                                accountMap.put(acc.getAccountNumber(), acc);
                            }

                            // 3. 保存到数据库
                            return accountService.saveAll(accountMap);
                        } catch (Exception ex) {
                            errorMessage = "导入失败: " + ex.getMessage();
                            return false;
                        }
                    }

                    @Override
                    protected void done() {
                        try {
                            if (get()) { // 导入成功
                                loadExistingAccounts(); // 刷新表格
                                JOptionPane.showMessageDialog(AccountManagementPanel.this,
                                        "导入成功，共导入 " + accounts.size() + " 条记录");
                            } else {
                                JOptionPane.showMessageDialog(AccountManagementPanel.this,
                                        errorMessage != null ? errorMessage : "导入失败",
                                        "错误", JOptionPane.ERROR_MESSAGE);
                            }
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(AccountManagementPanel.this,
                                    "导入过程中发生错误: " + ex.getMessage(),
                                    "错误", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                }.execute();
            }
        }
    }
}