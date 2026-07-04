package com.atm.common.logging;

import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 日志配置类，用于全局日志系统的配置
 * 功能：
 * 1. 设置全局日志级别
 * 2. 配置控制台处理器
 * 3. 使用自定义日志格式化器
 */
public class LoggingConfig {
    // 全局日志级别
    private static final Level GLOBAL_LOG_LEVEL = Level.INFO;
    // 静态初始化块，自动配置日志
    static {
        configureLogging();
    }

    /**
     * 配置日志系统
     */
    public static void configureLogging() {
        // 获取根日志记录器
        Logger rootLogger = Logger.getLogger("");

        // 移除默认处理器
        for (java.util.logging.Handler handler : rootLogger.getHandlers()) {
            rootLogger.removeHandler(handler);
        }

        // 创建并配置控制台处理器
        ConsoleHandler consoleHandler = new ConsoleHandler();
        consoleHandler.setLevel(GLOBAL_LOG_LEVEL);

        // 创建自定义格式化器
        consoleHandler.setFormatter(new CustomLogFormatter());

        // 将处理器添加到根日志记录器
        rootLogger.addHandler(consoleHandler);
        rootLogger.setLevel(GLOBAL_LOG_LEVEL);
    }

    /**
     * 获取指定类的日志记录器
     * @param clazz 要获取日志记录器的类
     * @return 配置好的Logger实例
     */
    public static Logger getLogger(Class<?> clazz) {
        Logger logger = Logger.getLogger(clazz.getName());
        logger.setUseParentHandlers(true);// 使用父处理器
        return logger;
    }
}