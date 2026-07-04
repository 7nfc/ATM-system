package com.atm.client.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Request 表示客户端向服务器发送的请求，包含所有必要参数。
 * 支持序列化以便网络传输和 JSON 处理。
 */
public class Request implements Serializable {
    private static final long serialVersionUID = 1L;

    // 带 JSON 注解的请求属性
    private String command;// 通用命令字段

    // 用于灵活请求参数的映射表
    private final Map<String, String> params = new HashMap<>();

    @JsonProperty("action") private String action;// 操作类型（登录、转账等
    @JsonProperty("accountNumber") private String accountNumber; // 账户标识
    @JsonProperty("password") private String password;// 账户密码
    @JsonProperty("fromAccount") private String fromAccount;// 转账源账户
    @JsonProperty("toAccount") private String toAccount; // 转账目标账户
    @JsonProperty("amount") private String amount;// 交易金额
    @JsonProperty("newPassword") private String newPassword; // 用于修改密码
    @JsonProperty("startDate") private String startDate; // 查询开始日期
    @JsonProperty("endDate") private String endDate; // 查询结束日期
    @JsonProperty("data") private Map<String, Object> data;// 附加数据载荷

    /**
     * 用于序列化的默认构造函数。
     */
    public Request() {
    }

    /**
     * JSON 反序列化构造函数。
     *
     * @param action        操作类型
     * @param accountNumber 账号
     * @param password      账户密码
     */
    @JsonCreator
    public Request(
            @JsonProperty("action") String action,
            @JsonProperty("accountNumber") String accountNumber,
            @JsonProperty("password") String password) {
        this.action = action;
        this.accountNumber = accountNumber;
        this.password = password;
    }

    /**
     * 获取参数值（若未找到则返回默认值）。
     *
     * @param key          参数键
     * @param defaultValue 未找到时的默认值
     * @return 参数值或默认值
     */
    public String getParam(String key, String defaultValue) {
        return params.getOrDefault(key, defaultValue);
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public Map<String, String> getParams() {
        return params;
    }

    public String getAction() {
        return action;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getPassword() {
        return password;
    }

    public String getFromAccount() {
        return fromAccount;
    }

    public String getToAccount() {
        return toAccount;
    }

    public String getAmount() {
        return amount;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public Object getData() {
        return data;
    }

    public void setData(Map<String, Object> data) {
        this.data = data;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setFromAccount(String fromAccount) {
        this.fromAccount = fromAccount;
    }

    public void setToAccount(String toAccount) {
        this.toAccount = toAccount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }
}
