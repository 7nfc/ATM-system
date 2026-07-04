package com.atm.client.gui;

import com.atm.client.net.NetworkHandler;
import com.atm.client.model.Request;
import com.atm.client.model.Response;
import com.atm.common.constant.Constants;

import javax.swing.*;
import java.awt.*;
import java.util.Map;

/**
 * 转账界面，处理用户转账操作
 */
public class TransferFrame extends JFrame {
    private JTextField targetAccountField;// 目标账号输入框
    private JTextField amountField;// 转账金额输入框
    private NetworkHandler networkHandler;// 网络处理器
    private String accountNumber;// 当前账号

    /**
     * 构造函数
     * @param networkHandler 网络处理器
     * @param accountNumber 当前账号
     */
    public TransferFrame(NetworkHandler networkHandler, String accountNumber) {
        this.networkHandler = networkHandler;
        this.accountNumber = accountNumber;

        setTitle("转账");
        setSize(400, 250);
        setLocationRelativeTo(null);
        setResizable(false);

        initComponents();
        setVisible(true);
    }

    /**
     * 初始化界面组件
     */
    private void initComponents() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        mainPanel.setBackground(new Color(248, 248, 248));

        // 表单面板
        JPanel formPanel = new JPanel(new GridLayout(3, 1, 10, 15));
        formPanel.setBackground(new Color(248, 248, 248));

        // 目标账号输入
        JPanel targetPanel = new JPanel(new BorderLayout(10, 0));
        targetPanel.setBackground(new Color(248, 248, 248));
        JLabel targetLabel = new JLabel("目标账号:");
        targetLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        targetAccountField = new JTextField();
        targetAccountField.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        targetPanel.add(targetLabel, BorderLayout.WEST);
        targetPanel.add(targetAccountField, BorderLayout.CENTER);

        // 金额输入
        JPanel amountPanel = new JPanel(new BorderLayout(10, 0));
        amountPanel.setBackground(new Color(248, 248, 248));
        JLabel amountLabel = new JLabel("转账金额:");
        amountLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        amountField = new JTextField();
        amountField.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        amountPanel.add(amountLabel, BorderLayout.WEST);
        amountPanel.add(amountField, BorderLayout.CENTER);

        // 按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        buttonPanel.setBackground(new Color(248, 248, 248));

        // 确认转账按钮
        JButton confirmBtn = new JButton("确认转账");
        confirmBtn.setBackground(new Color(186, 0, 0));
        confirmBtn.setForeground(Color.WHITE);
        confirmBtn.setFont(new Font("微软雅黑", Font.BOLD, 14));
        confirmBtn.setPreferredSize(new Dimension(120, 35));
        confirmBtn.addActionListener(e -> handleTransfer());

        // 取消按钮
        JButton cancelBtn = new JButton("取消");
        cancelBtn.setBackground(Color.WHITE);
        cancelBtn.setForeground(new Color(100, 100, 100));
        cancelBtn.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        cancelBtn.setPreferredSize(new Dimension(120, 35));
        cancelBtn.addActionListener(e -> dispose());

        // 向面板添加组件
        buttonPanel.add(confirmBtn);
        buttonPanel.add(cancelBtn);

        formPanel.add(targetPanel);
        formPanel.add(amountPanel);
        formPanel.add(buttonPanel);

        mainPanel.add(formPanel, BorderLayout.CENTER);
        add(mainPanel);
    }

    /**
     * 处理确认按钮点击时的转账操作。
     * 验证输入并向服务器发送转账请求。
     */
    private void handleTransfer() {
        String targetAccount = targetAccountField.getText().trim();
        // 验证目标账号
        if (targetAccount.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请输入目标账号");
            return;
        }

        // 防止自转账
        if (targetAccount.equals(accountNumber)) {
            JOptionPane.showMessageDialog(this, "不能转账给自己");
            return;
        }

        try {
            double amount = Double.parseDouble(amountField.getText().trim());
            if (amount <= 0) {
                JOptionPane.showMessageDialog(this, "转账金额必须大于0");
                return;
            }

            // 创建并配置转账请求
            Request request = new Request(Constants.ACTION_TRANSFER, accountNumber, null);
            request.setToAccount(targetAccount);
            request.setAmount(String.valueOf(amount));

            // 发送请求并处理响应
            Response response = (Response) networkHandler.sendRequest(request);
            if (response.isSuccess()) {
                // 显示成功消息及新余额
                Map<String, Object> data = (Map<String, Object>) response.getData();
                Double balanceValue = (Double) data.get("balance");
                String balance = String.format("%.2f", balanceValue);

                JOptionPane.showMessageDialog(this,
                        "转账成功，转出金额: " + amount + "\n当前余额: " + balance);
                dispose();// 转账成功后关闭窗口
            } else {
                handleErrorResponse(response, "转账");
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "请输入有效的金额数字");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "转账操作失败，请重试");
            ex.printStackTrace();
        }
    }

    /**
     * 通过显示相应的错误消息处理来自服务器的错误响应。
     *
     * @param response  来自服务器的错误响应
     * @param operation 失败的操作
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
                case "转出账户已冻结":
                    JOptionPane.showMessageDialog(this, operation + "失败：您的账户已被冻结");
                    break;
                case "转入账户已冻结":
                    JOptionPane.showMessageDialog(this, operation + "失败：目标账户已被冻结");
                    break;
                default:
                    JOptionPane.showMessageDialog(this, operation + "失败：" + response.getError());
            }
        } else {
            JOptionPane.showMessageDialog(this, operation + "失败：未知错误");
        }
    }
}