package com.atm.server.gui;

import com.atm.server.persistence.DatabaseConnection;
import com.atm.server.persistence.DatabasePersistence;
import com.atm.server.service.AccountService;
import com.atm.server.model.Transaction;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 交易记录查询面板，用于显示和查询交易记录。
 * 支持分页和导出功能。
 */
public class TransactionQueryPanel extends JPanel {
    private static final Logger LOGGER = Logger.getLogger(TransactionQueryPanel.class.getName());
    private JTable transactionTable;// 交易记录表格
    private DefaultTableModel tableModel;// 表格模型
    private AccountService accountService;// 账户服务
    private JTextField accountField;// 账号输入框
    private JButton queryButton;// 查询按钮
    private int currentPage = 1;// 当前页码
    private int pageSize = 20;// 每页显示记录数
    private JLabel pageInfoLabel;// 页码信息标签
    private JButton prevButton, nextButton;// 上一页、下一页按钮
    private int totalPages = 0;// 总页数
    private DatabasePersistence dbPersistence;// 数据库持久化对象

    /**
     * 构造函数，初始化交易记录查询面板。
     * @param accountService 账户服务对象，用于处理账户相关业务逻辑
     */
    public TransactionQueryPanel(AccountService accountService) {
        this.accountService = accountService;// 初始化账户服务
        this.dbPersistence = DatabasePersistence.getInstance();  // 初始化持久化对象
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createTitledBorder("交易记录查询"));

        initComponents();
    }

    /**
     * 初始化面板的各个组件，包括表格、查询面板、分页控件等。
     */
    private void initComponents() {
        // 初始化表格模型
        String[] columns = {"交易时间", "交易类型", "金额", "关联账户", "备注"};
        // 初始化表格模型，设置表格不可编辑
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        transactionTable = new JTable(tableModel);
        //自动排序
        transactionTable.setAutoCreateRowSorter(true);

        // 添加滚动面板
        JScrollPane scrollPane = new JScrollPane(transactionTable);
        add(scrollPane, BorderLayout.CENTER);

        // 查询面板
        JPanel topPanel = new JPanel(new BorderLayout());
        JPanel queryPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        queryPanel.add(new JLabel("账号:"));
        accountField = new JTextField(20);
        queryPanel.add(accountField);

        queryButton = new JButton("查询");
        queryButton.addActionListener(e -> queryTransactions());
        queryPanel.add(queryButton);

        JButton exportButton = new JButton("导出Excel");
        exportButton.addActionListener(e -> exportToExcel());

        topPanel.add(queryPanel, BorderLayout.WEST);
        topPanel.add(exportButton, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        // 分页控件
        initPaginationControls();
    }

    /**
     * 初始化分页控件，包括上一页、下一页按钮和页码信息标签。
     */
    private void initPaginationControls() {
        //创建分页控件面板
        JPanel paginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));

        prevButton = new JButton("上一页");
        nextButton = new JButton("下一页");
        pageInfoLabel = new JLabel("第 1 页");

        // 为上一页按钮添加点击事件监听器
        prevButton.addActionListener(e -> {
            if (currentPage > 1) {
                // 如果当前页大于 1，则将当前页减 1，并重新查询交易记录
                currentPage--;
                queryTransactions();
            }
        });

        // 为下一页按钮添加点击事件监听器
        nextButton.addActionListener(e -> {
            if (currentPage < totalPages) {
                // 如果当前页小于总页数，则将当前页加 1，并重新查询交易记录
                currentPage++;
                queryTransactions();
            }
        });

        paginationPanel.add(prevButton);
        paginationPanel.add(pageInfoLabel);
        paginationPanel.add(nextButton);

        add(paginationPanel, BorderLayout.SOUTH);
    }

    /**
     * 根据用户输入的账号查询交易记录，并更新表格显示。
     */
    private void queryTransactions() {
        String accountNumber = accountField.getText().trim();
        if (accountNumber.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入账号");
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            // 获取用于分页的总记录数
            int totalRecords = getTotalRecords(accountNumber);
            this.totalPages = (int) Math.ceil((double) totalRecords / pageSize);

            // 定义查询交易记录的 SQL 语句，按交易时间降序排列，并进行分页
            String sql = "SELECT * FROM transactions WHERE account_number = ? " +
                    "ORDER BY transaction_time DESC LIMIT ? OFFSET ?";//固定排序，确保分页后的数据顺序不变

            // 用于存储查询到的交易记录
            List<Transaction> transactions = new ArrayList<>();
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                // 设置 SQL 语句中的参数
                stmt.setString(1, accountNumber);
                stmt.setInt(2, pageSize);
                stmt.setInt(3, (currentPage - 1) * pageSize);

                // 执行查询操作
                ResultSet rs = stmt.executeQuery();
                while (rs.next()) {
                    Transaction t = new Transaction(
                            rs.getString("transaction_id"),
                            rs.getString("account_number"),
                            rs.getString("transaction_type"),
                            rs.getDouble("amount"),
                            rs.getTimestamp("transaction_time"),
                            rs.getString("related_account"),
                            rs.getString("remark")
                    );
                    transactions.add(t);
                }
            }

            // 更新表格显示
            updateTable(transactions);
            pageInfoLabel.setText(String.format("第 %d 页/共 %d 页",
                    currentPage, totalPages));
            prevButton.setEnabled(currentPage > 1);
            nextButton.setEnabled(currentPage < totalPages);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "查询失败: " + e.getMessage(),
                    "错误",
                    JOptionPane.ERROR_MESSAGE);
            LOGGER.log(Level.SEVERE, e.getMessage(), e);
        }
    }

    /**
     * 根据账号查询该账号的交易记录总数量。
     * @param accountNumber 要查询的账号
     * @return 该账号的交易记录总数量
     */
    private int getTotalRecords(String accountNumber) {
        try (java.sql.Connection conn = com.atm.server.persistence.DatabaseConnection.getConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(
                     "SELECT COUNT(*) FROM transactions WHERE account_number = ?")) {

            // 设置 SQL 语句中的参数
            stmt.setString(1, accountNumber);
            java.sql.ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                // 返回查询结果中的记录数量
                return rs.getInt(1);
            }
        } catch (java.sql.SQLException e) {
            LOGGER.log(Level.SEVERE, "查询总记录数失败 (账号: " + accountNumber + ")", e);
        }
        return 0;
    }

    /**
     * 根据交易类型代码返回对应的交易类型名称。
     * @param type 交易类型代码
     * @return 交易类型名称
     */
    private String getTransactionTypeName(String type) {
        switch (type) {
            case "TRANSFER_IN":
                return "转入";
            case "TRANSFER_OUT":
                return "转出";
            case "DEPOSIT":
                return "存款";
            case "WITHDRAW":
                return "取款";
            case "TRANSFER":
                return "转账";
            default:
                return type;
        }
    }

    /**
     * 根据查询到的交易记录更新表格显示。
     * @param transactions 查询到的交易记录列表
     */
    private void updateTable(List<Transaction> transactions) {
        // 清空表格中的现有数据
        tableModel.setRowCount(0);

        if (transactions == null || transactions.isEmpty()) {
            JOptionPane.showMessageDialog(this, "没有找到交易记录", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // 定义日期格式化对象
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        for (Transaction t : transactions) {
            // 将交易记录添加到表格中
            tableModel.addRow(new Object[]{
                    dateFormat.format(t.getTransactionTime()),
                    getTransactionTypeName(t.getTransactionType()),
                    String.format("%.2f", t.getAmount()),
                    t.getRelatedAccount() != null ? t.getRelatedAccount() : "N/A",
                    t.getRemark() != null ? t.getRemark() : ""
            });
        }
    }

    /**
     * 将表格中的交易记录导出到 Excel 文件。
     */
    private void exportToExcel() {
        if (tableModel.getRowCount() == 0) {
            // 如果表格中没有数据，弹出提示框
            JOptionPane.showMessageDialog(this, "没有数据可导出", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 创建文件选择器
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("保存交易记录");
        // 设置默认保存的文件名
        fileChooser.setSelectedFile(new File("交易记录_" + System.currentTimeMillis() + ".xlsx"));

        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            // 获取用户选择的文件
            File file = fileChooser.getSelectedFile();
            try (Workbook workbook = new XSSFWorkbook();
                 FileOutputStream fos = new FileOutputStream(file)) {

                Sheet sheet = workbook.createSheet("交易记录");
                // 写入表头
                Row headerRow = sheet.createRow(0);
                for (int i = 0; i < tableModel.getColumnCount(); i++) {
                    headerRow.createCell(i).setCellValue(tableModel.getColumnName(i));
                }
                // 写入数据
                for (int i = 0; i < tableModel.getRowCount(); i++) {
                    Row dataRow = sheet.createRow(i + 1);
                    for (int j = 0; j < tableModel.getColumnCount(); j++) {
                        dataRow.createCell(j).setCellValue(tableModel.getValueAt(i, j).toString());
                    }
                }
                //将表格内容写入文件
                workbook.write(fos);
                JOptionPane.showMessageDialog(this, "导出成功", "提示", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "导出失败: 文件写入错误", "错误", JOptionPane.ERROR_MESSAGE);
                LOGGER.log(Level.SEVERE, "导出Excel失败: 文件写入错误", e);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "导出失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                LOGGER.log(Level.SEVERE, "导出Excel失败", e);
            }
        }
    }
}