package com.atm.common.constant;

/**
 * 系统常量接口，定义全局使用的常量
 * 包括服务器配置、操作类型等
 */
public interface Constants {
    String SERVER_IP = "127.0.0.1"; // 服务器IP地址
    int SERVER_PORT = 8888;// 服务器端口号
    int TIMEOUT = 30000; // 超时时间(毫秒)

    //定义操作类型
    String ACTION_LOGIN = "login";
    String ACTION_LOGOUT = "logout";
    String ACTION_QUERY_BALANCE = "queryBalance";
    String ACTION_DEPOSIT = "deposit";
    String ACTION_WITHDRAW = "withdraw";
    String ACTION_TRANSFER = "transfer";
    String ACTION_CHANGE_PASSWORD = "changePassword";
    String ACTION_RESET_PASSWORD = "resetPassword";
    String ACTION_QUERY_TRANSACTIONS = "query_transactions";
    String ACTION_SAVE_TRANSACTION = "save_transactions";

}
