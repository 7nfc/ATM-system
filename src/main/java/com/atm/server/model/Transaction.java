package com.atm.server.model;


import java.io.Serializable;
import java.sql.Timestamp;
import java.util.Date;
import java.util.UUID;

/**
 表示 ATM 系统中的一笔金融交易。
 实现 Serializable 接口以支持网络传输和持久化存储。
 */
public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;
    private String transactionId;
    private String accountNumber;
    private String transactionType; // 如：存款、取款、转账
    private double amount;
    private Date transactionTime;
    private String relatedAccount; // 关联账户（如转账时）
    private String remark;// 备注信息


    public Transaction() {

    }
    // 新增的七参数构造函数
    public Transaction(String transactionId, String accountNumber, String transactionType,
                       double amount, Timestamp transactionTime,
                       String relatedAccount, String remark) {
        this.transactionId = transactionId;
        this.accountNumber = accountNumber;
        this.transactionType = transactionType;
        this.amount = amount;
        this.transactionTime = transactionTime;
        this.relatedAccount = relatedAccount;
        this.remark = remark;
    }

    /**
     自动生成 ID 和时间戳的便捷构造函数。
     */
    public Transaction(String accountNumber, String transactionType,
                       double amount, String relatedAccount, String remark) {
        this.accountNumber = accountNumber;
        this.transactionType = transactionType;
        this.amount = amount;
        this.relatedAccount = relatedAccount;
        this.remark = remark;
        this.transactionTime = new Date();
        this.transactionId = generateTransactionId(); // 使用新方法
    }

    /**
     使用 UUID 生成唯一的交易 ID。
     @return 不含连字符的格式化 UUID 字符串
     */
    public static String generateTransactionId() {
        return UUID.randomUUID().toString().replace("-", "");// 生成 UUID 并移除连字符
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public Date getTransactionTime() {
        return transactionTime;
    }

    public void setTransactionTime(Date transactionTime) {
        this.transactionTime = transactionTime;
    }

    public String getRelatedAccount() {
        return relatedAccount;
    }

    public void setRelatedAccount(String relatedAccount) {
        this.relatedAccount = relatedAccount;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}