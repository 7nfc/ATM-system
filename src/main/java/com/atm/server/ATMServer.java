package com.atm.server;

import com.atm.server.gui.ServerMainFrame;
import com.atm.server.handler.SecureClientHandler;
import com.atm.server.service.AccountService;
import com.atm.server.service.AccountServiceImpl;
import com.atm.server.persistence.DatabasePersistence;
import com.atm.common.logging.LoggingConfig;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.atm.common.constant.Constants.SERVER_PORT;

/**
 * 提供 ATM 服务器的功能。
 * 该类负责初始化服务器、处理客户端连接、管理线程池等操作。
 */
public class ATMServer {
    private static final Logger LOGGER = LoggingConfig.getLogger(ATMServer.class);
    private static final int CORE_POOL_SIZE = 10;// 核心线程数
    private static final int MAX_POOL_SIZE = 100;// 最大线程数
    private static final int QUEUE_CAPACITY = 500;// 任务队列容量
    private static final long KEEP_ALIVE_TIME = 60L;// 线程空闲时间
    private static final int SHUTDOWN_TIMEOUT = 60;// 关闭服务器超时时间
    private static volatile boolean running = true;
    private static ServerSocket serverSocket;
    private static AccountService accountService;

    /**
     * 线程池，用于管理客户端连接的处理线程。
     */
    private static final ThreadPoolExecutor threadPool = new ThreadPoolExecutor(
            CORE_POOL_SIZE,// 核心线程数,始终活跃
            MAX_POOL_SIZE,// 最大线程数
            KEEP_ALIVE_TIME,// 线程空闲时间
            TimeUnit.SECONDS,// 时间单位
            new LinkedBlockingQueue<>(QUEUE_CAPACITY),// 任务队列
            new ThreadFactory() {
                private final AtomicInteger count = new AtomicInteger(1);// 线程计数器
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "ClientHandler-" + count.getAndIncrement());// 自定义线程名称
                    t.setDaemon(true); // 设置为守护线程,程序退出时自动关闭
                    return t;
                }
            },
            new ThreadPoolExecutor.CallerRunsPolicy()// 饱和时，拒绝策略,由调用线程执行任务
    );

    /**
     * 程序入口点，启动服务器并初始化相关组件。
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        Runtime.getRuntime().addShutdownHook(new Thread(ATMServer::shutdownServer));// 添加关闭钩子,在程序退出时关闭服务器

        // 启动 GUI 线程
        javax.swing.SwingUtilities.invokeLater(() -> ServerMainFrame.main(args));

        initializeServer();// 初始化服务器
    }
    /**
     * 初始化服务器，包括创建服务器套接字、启动线程池等操作。
     */
    private static void initializeServer() {
        try {
            serverSocket = new ServerSocket(SERVER_PORT);
            LOGGER.info("ATM Server started on port: " + SERVER_PORT);

            initializeDatabaseConnection();// 初始化数据库连接
            initializeAccountService();// 初始化账户服务

            startClientAcceptLoop();// 启动客户端连接接受循环
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Server initialization failed", e);
        } finally {
            shutdownServer();
        }
    }
    /**
     * 初始化数据库连接，确保数据库可用。
     */
    private static void initializeDatabaseConnection() {
        try {
            DatabasePersistence.getInstance().testConnection();
            LOGGER.info("数据库连接测试通过");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "数据库连接失败", e);
            System.exit(1); // 连接失败，退出程序
        }
    }
    /**
     * 初始化账户服务，确保服务可用。
     */
    private static void initializeAccountService() {
        accountService = new AccountServiceImpl(DatabasePersistence.getInstance());// 使用单例模式获取数据库连接
        LOGGER.info("初始化账户服务完成");
    }
    /**
     * 启动客户端连接接受循环，等待并处理新的客户端连接。
     */
    private static void startClientAcceptLoop() {
        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                LOGGER.info("新客户端连接 " + clientSocket.getInetAddress());

                handleNewClient(clientSocket);
            } catch (IOException e) {
                if (running) {
                    LOGGER.log(Level.SEVERE, "错误连接", e);
                }
            }
        }
    }
    /**
     * 处理新的客户端连接，创建并启动客户端处理线程。
     *
     * @param clientSocket 客户端套接字
     */
    private static void handleNewClient(Socket clientSocket) {
        try {
            SecureClientHandler clientHandler = new SecureClientHandler(clientSocket, accountService);
            threadPool.submit(clientHandler);// 提交任务到线程池
            logThreadPoolStats();// 记录线程池状态
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to create client handler", e);
            closeClientSocket(clientSocket);
        }
    }
    /**
     * 关闭客户端套接字，释放资源。
     *
     * @param clientSocket 客户端套接字
     */
    private static void closeClientSocket(Socket clientSocket) {
        try {
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to close client socket", e);
        }
    }
    /**
     * 安全地关闭服务器，释放资源。
     */
    private static void shutdownServer() {
        if (!running) return;
        running = false;

        LOGGER.info("Shutting down server...");

        shutdownThreadPool();
        closeServerSocket();

        LOGGER.info("Server shutdown complete");
    }
    /**
     * 安全地关闭线程池，等待所有任务完成。
     */
    private static void shutdownThreadPool() {
        threadPool.shutdown();
        try {
            // 等待所有任务完成或超时
            if (!threadPool.awaitTermination(SHUTDOWN_TIMEOUT, TimeUnit.SECONDS)) {
                threadPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            threadPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
    /**
     * 关闭服务器套接字，释放资源。
     */
    private static void closeServerSocket() {
        try {
            // 确保服务器套接字不为空且未关闭
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error closing server socket", e);
        }
    }
    /**
     * 记录线程池的统计信息，包括活动线程数、线程池大小、核心线程数、最大线程数和队列大小。
     */
    private static void logThreadPoolStats() {
        if (LOGGER.isLoggable(Level.FINE)) {
            LOGGER.fine(String.format(
                    "Thread Pool Stats: Active=%d, PoolSize=%d, Core=%d, Max=%d, Queue=%d/%d",
                    threadPool.getActiveCount(),
                    threadPool.getPoolSize(),
                    threadPool.getCorePoolSize(),
                    threadPool.getMaximumPoolSize(),
                    threadPool.getQueue().size(),
                    QUEUE_CAPACITY
            ));
        }
    }
}