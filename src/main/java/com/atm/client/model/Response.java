package com.atm.client.model;

import com.atm.server.model.Transaction;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Response 表示服务器对客户端请求的响应。
 * 它包含成功状态、消息和返回的任何数据。
 */
public class Response implements Serializable {
    private static final long serialVersionUID = 1L;
    // 响应字段
    private boolean success;//操作是否成功
    private String message;//响应消息
    private Object data;//业务数据（如账户余额,交易流水）
    private String action;//请求的操作类型
    private String error;// 操作失败时的错误代码/消息
    private String username; // 关联的用户名
    private String accountNumber;// 关联的账号
    private Map<String, Object> params; // 附加参数
    private List<Transaction> transactionData;// 交易历史数据


    /**
     * 用于序列化的默认构造函数。
     */
    public Response(){
    }


    /**
     * 简单响应构造函数。
     *
     * @param b      成功状态
     * @param message 响应消息
     */
    public Response(boolean b, String message) {
        message = "";
        data = null;
    }

    /**
     * 完整响应构造函数。
     *
     * @param success       操作成功状态
     * @param message       响应消息
     * @param data          响应数据载荷
     * @param action        原始请求动作
     * @param error         错误信息
     * @param username      关联的用户名
     * @param accountNumber 关联的账号
     * @param params        附加参数
     */
    public Response(boolean success,
                    String message,
                    Object data,
                    String action,
                    String error,
                    String username,
                    String accountNumber,
                    Map<String, Object> params) {
        this.success = success;
        this.message = message;
        this.data = data;
        this.action = action;
        this.error = error;
        this.username = username;
        this.accountNumber = accountNumber;
        this.params = params;
    }

    /**
     * 返回用于调试的字符串表示形式。
     *
     * @return 包含响应详细信息的格式化字符串
     */
    @Override
    public String toString() {
        return "Response{" +
                "success=" + success +
                ", message='" + message + '\'' +
                ", data=" + data +
                ", action='" + action + '\'' +
                ", error='" + error + '\'' +
                ", username='" + username + '\'' +
                ", accountNumber='" + accountNumber + '\'' +
                ", params=" + params +
                '}';
    }
    //Getter方法
    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Object getData() {
        return data;
    }

    public String getAction() {
        return action;
    }

    public String getError() {
        return error;
    }
    public String getUsername() {
        return username;
    }
    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public void setError(String errorMsg) {
        this.error = errorMsg;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public void setParams(Map<String, Object> params) {
        this.params = params;
    }

    public Map<String, Object> getParams() {
        return params;
    }


    public List<Transaction> getTransactionData() {
        return transactionData;
    }

    public void setTransactionData(List<Transaction> transactionData) {
        this.transactionData = transactionData;
    }
}
