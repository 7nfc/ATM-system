package com.atm.client.gui;

import com.atm.client.net.NetworkHandler;
import com.atm.client.net.SecureNetworkHandler;
import com.atm.common.constant.Constants;
import com.atm.client.model.Request;
import com.atm.client.model.Response;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.concurrent.ExecutionException;
import java.util.logging.Logger;

/**
 * ATM系统登录界面，提供用户登录功能
 */
public class LoginFrame extends JFrame {
    private static final Logger LOGGER = Logger.getLogger(LoginFrame.class.getName());
    private JTextField accountField;// 账号输入框
    private JPasswordField passwordField;// 密码输入框
    private NetworkHandler networkHandler;//网络处理器

    /**
     * 构造函数，初始化登录界面
     */
    public LoginFrame() {
        System.out.println("正在初始化登录界面...");

        try {
            // 基本窗口设置
            setTitle("ATM登录");
            setSize(400, 500);
            setDefaultCloseOperation(EXIT_ON_CLOSE);//当用户关闭窗口时终止整个应用程序
            setLocationRelativeTo(null); // 居中显示
            setResizable(false);//禁止用户调整窗口大小

            // 将指定的图片文件设置为应用程序窗口的图标
            try {
                setIconImage(new ImageIcon("bank_logo.png").getImage());
            } catch (Exception e) {
                System.out.println("图标加载警告: " + e.getMessage());
            }

            System.out.println("正在初始化网络连接...");
            this.networkHandler = null; // 先不初始化，等登录时再连接


            initComponents();
            setVisible(true);

            System.out.println("登录界面初始化完成");
        } catch (Exception e) {
            System.err.println("登录界面初始化失败:");
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "界面初始化失败: " + e.getMessage(),
                    "错误",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * 初始化界面组件
     */
    private void initComponents() {
        // 主面板 - 使用GridBagLayout以获得更精确的布局控制
        JPanel mainPanel = new JPanel(new GridBagLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 40, 20, 40));//设置边框
        mainPanel.setBackground(new Color(248, 248, 248));

        GridBagConstraints gbc = new GridBagConstraints();//允许精确控制组件在网格中的位置、大小和行为
        gbc.insets = new Insets(10, 10, 10, 10);// 组件周围的空白区域
        gbc.fill = GridBagConstraints.HORIZONTAL;// 组件在水平方向填充可用空间,确保账号和密码输入框宽度相同

        // 1. 银行Logo
        gbc.gridx = 0;//将 Logo 放置在网格的左上角 (0, 0)
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;

        JLabel logoLabel;
        try {
            ImageIcon originalIcon = new ImageIcon("bank_logo.png");
            if (originalIcon.getImageLoadStatus() == MediaTracker.COMPLETE) {// MediaTracker.COMPLETE 表示图像已完全加载
                Image scaledImage = originalIcon.getImage().getScaledInstance(200, 200, Image.SCALE_SMOOTH);
                logoLabel = new JLabel(new ImageIcon(scaledImage));
            } else {
                // 如果加载失败，显示默认文本
                logoLabel = new JLabel("cy银行", JLabel.CENTER);
                logoLabel.setFont(new Font("微软雅黑", Font.BOLD, 24));
                logoLabel.setForeground(new Color(186, 0, 0));
            }
        } catch (Exception e) {
            logoLabel = new JLabel("cy银行", JLabel.CENTER);
            logoLabel.setFont(new Font("微软雅黑", Font.BOLD, 24));
            logoLabel.setForeground(new Color(186, 0, 0));
        }
        mainPanel.add(logoLabel, gbc);

        // 2. 账号输入
        gbc.gridy++;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.LINE_END;// 标签右对齐

        JLabel accountLabel = new JLabel("账号:");
        accountLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        mainPanel.add(accountLabel, gbc);

        gbc.gridx++;
        gbc.anchor = GridBagConstraints.LINE_START;//输入框左对齐
        accountField = new JTextField(15);
        accountField.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        accountField.setPreferredSize(new Dimension(200, 35));
        mainPanel.add(accountField, gbc);

        // 3. 密码输入
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.anchor = GridBagConstraints.LINE_END;

        JLabel passwordLabel = new JLabel("密码:");
        passwordLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        mainPanel.add(passwordLabel, gbc);

        gbc.gridx++;
        gbc.anchor = GridBagConstraints.LINE_START;
        passwordField = new JPasswordField(15);
        passwordField.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        passwordField.setPreferredSize(new Dimension(200, 35));
        mainPanel.add(passwordField, gbc);

        // 4. 登录按钮
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;

        JButton loginBtn = new JButton("登 录");
        loginBtn.setBackground(new Color(186, 0, 0));
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setFont(new Font("微软雅黑", Font.BOLD, 16));
        loginBtn.setPreferredSize(new Dimension(120, 40));
        loginBtn.addActionListener(e -> handleLogin());
        mainPanel.add(loginBtn, gbc);

        // 将主面板添加到JFrame
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(mainPanel, BorderLayout.CENTER);
    }

    /**
     * 处理登录操作
     */
    private void handleLogin() {
        String account = accountField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        if (account.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "账号和密码不能为空",
                    "输入错误", JOptionPane.WARNING_MESSAGE);
            return;
        }


        // 使用 SwingWorker 实现异步网络操作，确保 UI 响应性的同时处理复杂的登录逻辑
        new SwingWorker<Response, Void>() {
            // 在后台线程中执行登录操作
            @Override
            protected Response doInBackground() throws Exception {
                try {
                    // 确保每次登录都创建新的连接
                    resetNetworkConnection();
                    networkHandler = new SecureNetworkHandler(Constants.SERVER_IP, Constants.SERVER_PORT);

                    // 测试连接是否有效
                    if (!networkHandler.isConnected()) {
                        throw new Exception("连接建立失败");
                    }

                    Request request = new Request(Constants.ACTION_LOGIN, account, password);
                    return (Response) networkHandler.sendRequest(request);
                } catch (Exception e) {
                    // 添加特定错误处理
                    if (e instanceof SocketException) {
                        throw new Exception("网络连接已断开");
                    } else if (e instanceof SocketTimeoutException) {
                        throw new Exception("服务器响应超时");
                    } else {
                        throw e;
                    }
                }
            }

            //在UI线程中处理登录结果
            @Override
            protected void done() {
                try {
                    Response response = get();
                    if (response.isSuccess()) {
                        // 登录成功
                        SwingUtilities.invokeLater(() -> {
                            new MainMenuFrame(networkHandler, response.getUsername(), response.getAccountNumber());
                            dispose();
                        });
                    } else {
                        handleLoginError(response);
                    }
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof SocketException ||
                            cause instanceof SocketTimeoutException) {
                        // 显示友好的网络错误提示
                        JOptionPane.showMessageDialog(LoginFrame.this,
                                "网络连接异常，请检查网络后重试",
                                "连接错误",
                                JOptionPane.ERROR_MESSAGE);
                    } else {
                        e.printStackTrace();
                    }
                }catch (Exception e) {
                    handleConnectionError(e);
                }finally {
                    setLoginButtonEnabled(true);
                }
            }
        }.execute();
        setLoginButtonEnabled(false);//禁用登录按钮，防止重复点击
    }

    /**
     * 处理连接错误
     * @param e 异常对象
     */
    private void handleConnectionError(Exception e) {
        String errorMsg;
        if (e.getCause() instanceof java.net.ConnectException) {
            errorMsg = "无法连接到服务器\n请检查:\n1. 服务器是否运行\n2. 网络连接是否正常";
        } else if (e.getCause() instanceof java.net.SocketTimeoutException) {
            errorMsg = "连接超时\n请稍后重试";
        } else {
            errorMsg = "发生错误: " + e.getMessage();
        }
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(
                    LoginFrame.this,
                    errorMsg,
                    "连接错误",
                    JOptionPane.ERROR_MESSAGE
            );
            // 重置网络连接
            resetNetworkConnection();
        });
    }


    /**
     * 处理登录错误响应
     * @param response 服务器响应对象
     */
    private void handleLoginError(Response response) {
        String errorTitle = "登录失败";
        String errorMsg;

        switch (response.getError()) {
            case "account_not_exist":
                errorMsg = "账号不存在";
                break;
            case "password_mismatch":
                errorMsg = "密码错误";
                passwordField.setText("");
                break;
            case "account_frozen":
                errorMsg = "账号已被冻结";
                break;
            default:
                errorMsg = response.getError() != null ?
                        response.getError() : "未知错误";
        }

        JOptionPane.showMessageDialog(
                this,
                errorMsg,
                errorTitle,
                JOptionPane.ERROR_MESSAGE
        );
    }

    /**
     * 重置网络连接
     */
    private void resetNetworkConnection() {
        try {
            if (networkHandler != null) {
                networkHandler.closeConnection();
            }
        } catch (IOException e) {
            System.err.println("关闭连接时出错: " + e.getMessage());
        } finally {
            networkHandler = null;
        }
    }

    /**
     * 设置登录按钮的启用状态
     * @param enabled true表示启用，false表示禁用
     */
    private void setLoginButtonEnabled(boolean enabled) {
        Component[] components = getContentPane().getComponents();
        for (Component comp : components) {
            //遍历所有组件，筛选出文本为 "登 录" 的 JButton
            if (comp instanceof JButton && "登 录".equals(((JButton) comp).getText())) {
                comp.setEnabled(enabled);
                break;
            }
        }
    }
}