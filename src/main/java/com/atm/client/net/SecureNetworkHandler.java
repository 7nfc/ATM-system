package com.atm.client.net;

import com.atm.client.model.Response;
import com.atm.common.security.CryptoUtil;
import com.atm.client.model.Request;
import com.atm.common.JsonUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.io.*;
import java.net.*;
import java.security.*;
import java.util.Base64;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;


/**
 * SecureNetworkHandler 继承自 NetworkHandler，提供加密通信功能。
 * 实现密钥交换和 AES 加密，确保数据传输安全。
 * RSA 用于密钥交换（保护 AES 密钥）。
 * AES 用于实际数据加密（高效且安全）
 */
public class SecureNetworkHandler extends NetworkHandler {
    // 线程安全操作的同步锁
    private final Object outputLock = new Object();
    private final Object inputLock = new Object();

    // 静态初始化器：注册安全提供程序
    static {
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    // 加密属性
    private String aesKey;// AES 加密密钥
    private PublicKey serverPublicKey;// 服务器公钥

    // 日志和工具类
    private static final Logger LOGGER = Logger.getLogger(SecureNetworkHandler.class.getName());
    private static final ObjectMapper objectMapper = JsonUtil.objectMapper;
    // 连接状态
    private final AtomicBoolean isConnected = new AtomicBoolean(false);
    private ObjectOutputStream outputStream;
    private ObjectInputStream inputStream;
    private final String serverIp;
    private final int serverPort;
    private ScheduledExecutorService heartbeatExecutor;

    // JSON 映射器配置
    static {
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /**
     * 使用服务器连接参数构造 SecureNetworkHandler。
     *
     * @param serverIp   服务器 IP 地址
     * @param serverPort 服务器端口号
     * @throws IOException 连接失败时抛出
     */
    public SecureNetworkHandler(String serverIp, int serverPort) throws IOException {
        super(serverIp, serverPort); // 调用父类构造函数
        this.serverIp = serverIp;
        this.serverPort = serverPort;
        // 确保使用父类的流对象
        this.out = super.out;
        this.in = super.in;
        connectToServer();
    }

    /**
     * 建立与服务器的安全连接（含重试逻辑）。
     *
     * @throws IOException 重试失败后抛出
     */
    private synchronized void connectToServer() throws IOException {
        LOGGER.info("开始尝试连接服务器...");
        int maxRetries = 3;
        int retryCount = 0;
        long retryInterval = 1000;

        while (retryCount < maxRetries) {
            try {
                LOGGER.info("尝试次数 " + (retryCount + 1) + "/" + maxRetries);
                closeResources(); // 确保先清理旧连接

                LOGGER.info("正在创建新的套接字连接...");
                this.socket = new Socket();
                this.socket.connect(new InetSocketAddress(serverIp, serverPort), 5000);
                LOGGER.info("套接字连接成功");

                // 配置套接字
                this.socket.setSoTimeout(120000);
                this.socket.setKeepAlive(true);

                LOGGER.info("正在创建输出流...");
                super.out = this.outputStream = new ObjectOutputStream(socket.getOutputStream());
                this.outputStream.flush(); // 关键：立即刷新头部
                super.in = this.inputStream = new ObjectInputStream(socket.getInputStream());


                super.connected = true;

                LOGGER.info("开始加密初始化...");
                initializeEncryption();
                isConnected.set(true);
                LOGGER.info("安全连接已成功建立");
                return;

            } catch (SocketTimeoutException ste) {
                LOGGER.log(Level.WARNING, "连接超时: " + ste.getMessage());
                retryCount++;
            } catch (ConnectException ce) {
                LOGGER.log(Level.WARNING, "连接被拒绝: " + ce.getMessage());
                retryCount++;
            } catch (IOException ioe) {
                LOGGER.log(Level.WARNING, "连接期间发生I/O错误: " + ioe.getMessage(), ioe);
                retryCount++;
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "连接期间发生意外错误: " + e.getMessage(), e);
                retryCount++;
            }

            // 重试间隔指数退避
            if (retryCount < maxRetries) {
                try {
                    LOGGER.info("等待 " + retryInterval + "毫秒后重试...");
                    Thread.sleep(retryInterval);
                    retryInterval *= 2;
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("连接被中断", ie);
                }
            }
        }
        throw new IOException("尝试 " + maxRetries + " 次后仍无法连接到服务器");
    }

    /**
     * 清理网络资源和敏感数据。
     */
    private void closeResources() {

        try {
            if (outputStream != null) {
                outputStream.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "关闭输出流失败", e);
        }
        try {
            if (inputStream != null) {
                inputStream.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "关闭输入流失败", e);
        }

        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "关闭套接字失败", e);
        }
        // 清除敏感数据
        this.aesKey = null;
        this.serverPublicKey = null;
    }


    /**
     * 执行与服务器的加密密钥交换协议。
     *
     * @throws IOException 密钥交换失败时抛出
     */
    private void initializeEncryption() throws IOException {
        try {
            LOGGER.info("开始密钥交换协议...");

            // 1. 接收服务器公钥
            LOGGER.info("正在等待服务器公钥...");
            this.serverPublicKey = (PublicKey) inputStream.readObject();
            LOGGER.info("已接收服务器公钥: " + serverPublicKey.getAlgorithm());

            // 2. 生成并发送客户端密钥对
            LOGGER.info("正在生成客户端RSA密钥对...");
            KeyPair clientKeyPair = CryptoUtil.generateRSAKeyPair();
            synchronized (outputStream) {
                outputStream.writeObject(clientKeyPair.getPublic());
                outputStream.flush();
            }
            LOGGER.info("已将客户端公钥发送到服务器");

            // 3. 生成、加密并发送AES密钥
            LOGGER.info("正在生成AES密钥...");
            this.aesKey = generateAESKey();
            String encryptedAESKey = CryptoUtil.rsaEncrypt(aesKey, serverPublicKey);
            synchronized (outputStream) {
                outputStream.writeObject(encryptedAESKey);
                outputStream.flush();
            }
            LOGGER.info("已将加密的AES密钥发送到服务器");

            // 4. 验证AES密钥
            LOGGER.info("正在等待AES密钥验证...");
            String encryptedTest = (String) inputStream.readObject();
            LOGGER.info("已接收加密的测试消息");
            String decryptedTest = CryptoUtil.aesDecrypt(encryptedTest, aesKey);
            LOGGER.info("解密后的测试消息: " + decryptedTest);

            synchronized (outputStream) {
                outputStream.writeObject(decryptedTest);
                outputStream.flush();
            }
            LOGGER.info("已将解密后的测试消息发送回服务器");

            socket.setSoTimeout(120000);
            LOGGER.info("密钥交换已成功完成");

            // 密钥交换完成后重置流状态
            this.outputStream.reset();
            LOGGER.info("对象流状态已重置");

        } catch (ClassCastException cce) {
            LOGGER.severe("协议违规 - 接收到类型错误的对象");
            throw new IOException("协议违规", cce);
        } catch (ClassNotFoundException cnfe) {
            LOGGER.severe("反序列化期间未找到类");
            throw new IOException("序列化错误", cnfe);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "密钥交换失败: " + e.getMessage(), e);
            throw new IOException("密钥交换失败", e);
        }
    }

    /**
     * 生成随机 AES 密钥。
     *
     * @return Base64 编码的 AES 密钥
     */
    private String generateAESKey() {
        SecureRandom random = new SecureRandom();
        byte[] key = new byte[16];// 128位密钥
        random.nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    /**
     * 发送加密请求并接收加密响应。
     * 网络接收 → AES解密 → JSON反序列化 → Response
     *
     * @param request 待发送的请求
     * @return 服务器响应
     * @throws IOException            网络错误时抛出
     * @throws ClassNotFoundException 响应反序列化失败时抛出
     */
    @Override
    public  Object sendRequest(Request request) throws IOException, ClassNotFoundException {
        checkConnection();
        try {
            // 1. 序列化请求为JSON
            String requestJson = objectMapper.writeValueAsString(request);
            LOGGER.fine("请求JSON: " + requestJson);

            // 2. AES加密
            String encryptedRequest = CryptoUtil.aesEncrypt(requestJson, aesKey);

            // 3. 发送加密数据（同步块保护）
            synchronized (outputLock) {
                outputStream.writeObject(encryptedRequest);
                outputStream.flush();
                outputStream.reset(); // 关键：每次发送后重置
                LOGGER.fine("已发送加密请求，长度: " + encryptedRequest.length());
            }

            // 4. 接收响应（同步块保护）
            String encryptedResponse;
            synchronized (inputLock) {
                Object responseObj = inputStream.readObject();
                if (responseObj instanceof String) {
                    encryptedResponse = (String) responseObj;
                } else {
                    throw new IOException("收到无效响应类型: " + responseObj.getClass());
                }
            }
            // 解密响应
            String responseJson = CryptoUtil.aesDecrypt(encryptedResponse, aesKey);
            LOGGER.fine("收到响应JSON: " + responseJson);

            // 配置ObjectMapper处理未知属性
            objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            // 注册JavaTimeModule处理日期
            objectMapper.registerModule(new JavaTimeModule());
            objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

            LOGGER.info("解密后的原始JSON: " + responseJson);
            // 反序列化
            Response resp = objectMapper.readValue(responseJson, Response.class);
            LOGGER.info("反序列化后的Response data: " + resp.getData());
            return resp;

        } catch (JsonProcessingException e) {
            LOGGER.severe("JSON处理错误: " + e.getMessage());
            throw new IOException("响应解析失败", e);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "安全通信失败", ex);
            closeConnection();
            throw new IOException("安全通信异常", ex);
        }
    }

    /**
     * 检查连接当前是否处于活动状态。
     *
     * @return 如果已连接则返回true，否则返回false
     */
    @Override
    public synchronized void closeConnection() throws IOException {

        if (heartbeatExecutor != null) {
            heartbeatExecutor.shutdownNow();
        }

        if(outputStream != null) outputStream.close();
        if(inputStream != null) inputStream.close();

        isConnected.set(false);
        closeResources();
        LOGGER.info("网络连接已关闭");
    }


    @Override
    public boolean isConnected() {
        return isConnected.get() &&
                socket != null &&
                !socket.isClosed() &&
                socket.isConnected() &&
                !socket.isInputShutdown() &&
                !socket.isOutputShutdown();
    }

}