package com.atm.server.model;

import java.io.Serializable;

/**
 * Account类表示银行账户，包含账户的基本信息，如用户名、账号、密码、余额和账户状态。
 * 该类实现了Serializable接口，允许对象在网络传输或文件存储时进行序列化和反序列化。
 */
    public class Account implements Serializable {
    private static final long serialVersionUID = 1L;
    private String username;//用户名
    private String accountNumber;//账号
    private String password;//密码
    private double balance = 0.0;//余额
    private String status;//账户状态(正常/冻结)

    //构造方法
    public Account(String username, String accountNumber, String password, double balance, String status) {
        if (accountNumber == null || accountNumber.length() < 6) {
            //假设账号长度至少为6位
            throw new IllegalArgumentException("账号长度至少为6位");
        }
        if (password == null || password.length() < 6) {
            //假设密码长度至少为6位
            throw new IllegalArgumentException("密码长度至少为6位");
        }
        if (balance < 0) {
            throw new IllegalArgumentException("余额不能为负数");
        }
        this.username = username;
        this.accountNumber = accountNumber;
        this.password = password;
        this.balance = balance;
        this.status = status;
    }

    public String getUsername() {
        return username;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getPassword() {
        return password;
    }

    public double getBalance() {
        return balance;
    }

    public String getStatus() {
        return status;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.length() < 6) {
            throw new IllegalArgumentException("账号长度至少为6位");
        }
        this.accountNumber = accountNumber;
    }

    public void setPassword(String password) {
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("密码长度至少为6位");
        }
        this.password = password;
    }

    public void setBalance(double balance) {
        if (balance < 0) {
            throw new IllegalArgumentException("余额不能为负数");
        }
        this.balance = balance;
    }


    public void setStatus(String status) {
        this.status = status;
    }
}
