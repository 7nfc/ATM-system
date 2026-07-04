package com.atm.server.handler;

import com.atm.client.model.ClientConnection;
import com.atm.client.model.Request;
import com.atm.client.model.Response;
import com.atm.common.constant.Constants;
import com.atm.common.security.CryptoUtil;
import com.atm.server.gui.ServerMainFrame;
import com.atm.server.service.AccountService;
import com.atm.common.JsonUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Security;
import java.util.logging.Level;
import java.util.logging.Logger;


/**
 * SecureClientHandler扩展ClientHandler以提供加密通信。
 * 实现安全的密钥交换和AES加密消息传输。
 * 使用BouncyCastle进行加密操作。
 */
public class SecureClientHandler extends ClientHandler implements Runnable, AutoCloseable {
    // 用于线程安全的流访问的同步锁
    private final Object outputLock = new Object();
    private final Object inputLock = new Object();

    // 在类的静态初始化块中添加
    static {
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private static final Logger LOGGER = Logger.getLogger(SecureClientHandler.class.getName());
    public static ObjectMapper objectMapper = JsonUtil.objectMapper;
    private String aesKey; // 用于会话加密的AES对称密钥
    private PrivateKey serverPrivateKey; // 服务器的RSA私钥
    private ObjectInputStream inputStream;
    private ObjectOutputStream outputStream;
    private final Socket socket;
    private boolean running = true;// 主循环的控制标志

    /**
     * 构造具有加密通信的安全客户端处理器。
     * @param clientSocket 客户端连接套接字
     * @param accountService 账户服务实例
     * @throws IOException 如果初始化失败
     */
    public SecureClientHandler(Socket clientSocket, AccountService accountService) throws IOException {
        super(clientSocket, accountService);
        try {
            this.socket = clientSocket;  // 确保socket被正确赋值
            this.accountService = accountService;
            this.clientConnection = new ClientConnection(clientSocket);  // 正确初始化clientConnection
            ServerMainFrame.getConnectionMonitorPanel().addConnection(this.clientConnection);

            // 初始化输入流和输出流
            this.outputStream = new ObjectOutputStream(socket.getOutputStream());
            this.outputStream.flush(); // 关键：立即刷新头部
            this.inputStream = new ObjectInputStream(socket.getInputStream());

            // 执行密钥交换
            performKeyExchange();
            LOGGER.info("安全客户端处理器初始化成功: " + socket.getInetAddress());
        } catch (Exception e) {
            LOGGER.severe("初始化失败: " + e.getMessage());
            close();
            throw new IOException("初始化安全客户端处理器失败", e);
        }
    }

    /**
     * 安全客户端连接的主处理循环。
     * 处理加密的请求/响应周期。
     */
    @Override
    public void run() {
        try {
            while (running) {
                // 更新连接活动时间
                clientConnection.updateActivityTime();
                ServerMainFrame.getConnectionMonitorPanel().updateConnection(clientConnection);

                try {
                    // 1. 读取加密请求
                    String encryptedRequest;
                    synchronized (inputLock) {
                        encryptedRequest = (String) inputStream.readObject();
                        LOGGER.fine("收到加密请求，长度: " + encryptedRequest.length());
                    }

                    // 2. 解密请求
                    String requestJson = CryptoUtil.aesDecrypt(encryptedRequest, aesKey);
                    Request request = objectMapper.readValue(requestJson, Request.class);

                    // 3. 处理请求
                    Response response = handleRequest(request);

                    // 4. 序列化并加密响应
                    String responseJson = objectMapper.writeValueAsString(response);
                    String encryptedResponse = CryptoUtil.aesEncrypt(responseJson, aesKey);

                    // 5. 发送响应
                    synchronized (outputLock) {
                        outputStream.writeObject(encryptedResponse);
                        outputStream.flush();
                        //Thread.sleep(50);
                        outputStream.reset(); // 关键：每次发送后重置
                        LOGGER.fine("已发送加密响应，长度: " + encryptedResponse.length());
                    }
                } catch (EOFException e) {
                    LOGGER.info("客户端正常断开连接2");
                    break;
                } catch (SocketTimeoutException e) {
                    // 正常超时处理
                    LOGGER.fine("连接超时，等待下一次请求");
                } catch (ClassNotFoundException e) {
                    LOGGER.warning("无效的请求对象类型");
                } catch (IOException e) {
                    LOGGER.log(Level.WARNING, "处理请求时发生错误", e);
                    break; // 客户端断开
                } catch (Exception e) {
                    LOGGER.log(Level.SEVERE, "处理请求时发生未知错误", e);
                    throw new RuntimeException(e);
                }
            }
        } finally {
            close();
        }
    }

    /**
     * 安全地关闭客户端连接。
     * 关闭流和socket，清理敏感数据。
     */
    @Override
    public void close() {
        running = false;
        // 关闭流
        try {
            if (outputStream != null) {
                outputStream.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "关闭输出流时出错", e);
        }

        try {
            if (inputStream != null) {
                inputStream.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "关闭输入流时出错", e);
        }

        // 关闭socket
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "关闭资源时出错", e);
        }
        // 清除敏感数据
        this.aesKey = null;
        this.serverPrivateKey = null;

        // 从连接监控中移除
        ServerMainFrame.getConnectionMonitorPanel().removeConnection(clientConnection.getIpAddress());
        LOGGER.info("客户端连接已关闭: " + clientConnection.getIpAddress());
    }

    /**
     * 执行RSA密钥交换并建立AES会话密钥。
     * @throws Exception 如果密钥交换失败
     */
    private void performKeyExchange() throws Exception {
        try {
            LOGGER.info("开始密钥交换...");
            socket.setSoTimeout(120000);

            // 1. 生成并发送服务器公钥
            KeyPair serverKeyPair = CryptoUtil.generateRSAKeyPair();
            this.serverPrivateKey = serverKeyPair.getPrivate();

            synchronized (outputLock) {
                outputStream.writeObject(serverKeyPair.getPublic());
                outputStream.flush();
            }
            LOGGER.info("已发送服务器公钥");

            // 2. 接收客户端公钥
            synchronized (inputLock) {
                Object clientKeyObj = inputStream.readObject();
                if (!(clientKeyObj instanceof PublicKey)) {
                    throw new IOException("无效的公钥类型");
                }
            }
            LOGGER.info("接收到客户端公钥");

            // 3. 接收并解密AES密钥
            String encryptedAesKey;
            synchronized (inputLock) {
                Object aesKeyObj = inputStream.readObject();
                if (!(aesKeyObj instanceof String)) {
                    throw new IOException("无效的AES密钥格式");
                }
                encryptedAesKey = (String) aesKeyObj;
            }
            this.aesKey = CryptoUtil.rsaDecrypt(encryptedAesKey, serverPrivateKey);
            LOGGER.info("解密AES密钥成功");
            LOGGER.info("AES Key Hash: " + aesKey.hashCode());

            // 4. 验证AES密钥
            String test = "AES_KEY_TEST";
            String encrypted = CryptoUtil.aesEncrypt(test, aesKey);

            synchronized (outputLock) {
                outputStream.writeObject(encrypted);
                outputStream.flush();
            }

            String response;
            synchronized (inputLock) {
                response = (String) inputStream.readObject();
            }

            if (!test.equals(response)) {
                throw new Exception("AES密钥验证失败");
            }
            LOGGER.info("AES密钥验证通过");

            // 密钥交换完成后重置流
            this.outputStream.reset();
            LOGGER.info("对象流状态已重置");

            socket.setSoTimeout(120000);

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "密钥交换过程中出现异常", e);
            throw new IOException("密钥交换失败: " + e.getMessage(), e);
        }
    }

    /**
     * 处理客户端请求并返回响应。
     * Request → JSON序列化 → AES加密 → 网络发送
     *
     * @param request 客户端请求
     * @return 服务器响应
     */
    @Override
    protected Response handleRequest(Request request) {
        if (request == null) {
            return new Response(false, "无效请求");
        }

        // 首先处理心跳
        if ("HEARTBEAT".equals(request.getAction())) {
            return new Response(true, "heartbeat_received");
        }

        LOGGER.info("处理请求: " + request.getAction() +
                " 针对账户: " + request.getAccountNumber());

        Response response = new Response(false, "正在处理请求");
        response.setAction(request.getAction());

        try {
            switch (request.getAction()) {
                case Constants.ACTION_LOGIN:
                    return handleLogin(request, response);

                case Constants.ACTION_QUERY_BALANCE:
                    return handleQueryBalance(request, response);

                case Constants.ACTION_DEPOSIT:
                    return handleDeposit(request, response);

                case Constants.ACTION_WITHDRAW:
                    return handleWithdraw(request, response);

                case Constants.ACTION_TRANSFER:
                    return handleTransfer(request, response);

                case Constants.ACTION_CHANGE_PASSWORD:
                    return handleChangePassword(request, response);

                case Constants.ACTION_LOGOUT:
                    return handleLogout(request, response);

                case Constants.ACTION_RESET_PASSWORD:
                    return handleResetPassword(request, response);

                case Constants.ACTION_QUERY_TRANSACTIONS:
                    return handleQueryTransactions(request, response);

                case Constants.ACTION_SAVE_TRANSACTION:
                    return handleSaveTransaction(request, response);

                default:
                    response.setSuccess(false);
                    response.setError("未知操作");
                    LOGGER.warning("未知操作: " + request.getAction());
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "处理请求时出错", e);
            response.setSuccess(false);
            response.setError("server_error");
        }

        return response;
    }
}


