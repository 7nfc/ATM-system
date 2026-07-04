package com.atm.common.logging;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;

/**
 * 自定义日志格式化器，用于格式化日志记录的输出
 * 格式：时间 [级别] 类名.方法名 - 消息
 * 如果存在异常，会追加异常信息
 */
public class CustomLogFormatter extends Formatter {
    // 日期格式化器
    private static final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");

    /**
     * 格式化日志记录
     * @param record 日志记录对象
     * @return 格式化后的日志字符串
     */
    @Override
    public String format(LogRecord record) {
        StringBuilder builder = new StringBuilder();
        // 添加时间戳
        builder.append(dateFormat.format(new Date(record.getMillis())))
                .append(" [")
                .append(record.getLevel())
                .append("] ")
                .append(record.getSourceClassName())
                .append(".")
                .append(record.getSourceMethodName())
                .append(" - ")
                .append(formatMessage(record))
                .append("\n");

        // 如果有异常，添加异常信息
        if (record.getThrown() != null) {
            builder.append("Exception: ")
                    .append(record.getThrown().toString())
                    .append("\n");
        }

        return builder.toString();
    }
}