package com.atm.client.gui;

import com.atm.server.model.Transaction;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.List;

/**
 * 交易记录查询界面，显示用户的交易历史
 */
public class TransactionHistoryFrame extends JFrame {
    /**
     * 构造函数
     * @param transactions 交易记录列表
     */
    public TransactionHistoryFrame(List<Transaction> transactions) {
        setTitle("交易记录查询");
        setSize(800, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);// 关闭窗口时释放资源,但是不退出应用程序

        initComponents(transactions);
        setVisible(true);
    }

    /**
     * 初始化界面组件
     * @param transactions 交易记录列表
     */
    private void initComponents(List<Transaction> transactions) {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 表头
        String[] columns = {"交易时间", "交易类型", "金额", "相关账户", "备注"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        // 填充数据
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        for (Transaction t : transactions) {
            model.addRow(new Object[]{
                    dateFormat.format(t.getTransactionTime()),
                    getTransactionTypeName(t.getTransactionType()),
                    String.format("%.2f", t.getAmount()),
                    t.getRelatedAccount() != null ? t.getRelatedAccount() : "N/A",
                    t.getRemark() != null ? t.getRemark() : ""
            });
        }

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        JScrollPane scrollPane = new JScrollPane(table);

        mainPanel.add(scrollPane, BorderLayout.CENTER);
        add(mainPanel);
    }

    /**
     * 获取交易类型的中文名称
     * @param type 交易类型
     * @return 交易类型的中文名称
     */
    private String getTransactionTypeName(String type) {
        switch (type) {
            case "TRANSFER_IN": return "转入";
            case "TRANSFER_OUT": return "转出";
            case "DEPOSIT": return "存款";
            case "WITHDRAW": return "取款";
            case "TRANSFER": return "转账";
            default: return type;
        }
    }
}