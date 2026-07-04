package com.atm.server.handler;

import com.atm.client.model.Request;
import com.atm.client.model.Response;
import com.atm.server.model.Account;
import com.atm.client.model.ClientConnection;
import com.atm.server.model.Transaction;
import com.atm.server.service.AccountService;
import com.atm.common.constant.Constants;
import com.atm.server.gui.ConnectionMonitorPanel;
import com.atm.server.gui.ServerMainFrame;
import com.atm.common.logging.LoggingConfig;

import java.io.*;
import java.net.Socket;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * ClientHandler类在多线程ATM服务器环境中处理客户端请求。
 * 实现Runnable接口，在单独的线程中处理每个客户端连接。
 * 负责请求处理、响应生成和维护客户端会话状态。
 */
public class ClientHandler implements Runnable {
    private static final Logger LOGGER = LoggingConfig.getLogger(ClientHandler.class);
    protected Socket socket;
    protected AccountService accountService;
    protected ClientConnection clientConnection;
    private Socket clientSocket;

    /**
     * 为客户端连接构造一个新的ClientHandler。
     * @param clientSocket 表示客户端连接的Socket
     * @param accountService 账户操作的服务层
     */
    public ClientHandler(Socket clientSocket, AccountService accountService) {
        this.clientSocket = clientSocket;
        this.accountService = accountService;
    }


    /**
     * 处理器线程的主要执行方法。
     * 管理客户端连接生命周期，处理请求并发送响应。
     */
    @Override
    public void run() {
        try (ObjectInputStream ois = new ObjectInputStream(socket.getInputStream());
             ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream())) {

            LOGGER.log(Level.INFO, "开始处理客户端请求: {0}", clientConnection.getIpAddress());
            while (true) {
                // 读取客户端请求
                Request request = (Request) ois.readObject();
                clientConnection.updateActivityTime();  // 更新每次请求的活动时间
                LOGGER.log(Level.FINE, "收到请求 - 操作类型: {0}, 账户: {1}",
                        new Object[]{request.getAction(), request.getAccountNumber()});

                // 处理请求并生成响应
                Response response = handleRequest(request);

                // 发送响应回客户端
                oos.writeObject(response);
                oos.flush();
                LOGGER.log(Level.FINE, "发送响应 - 成功状态: {0}", response.isSuccess());
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "客户端连接断开: {0}", e.getMessage());
        } finally {
            // 清理资源
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "关闭socket时出错: {0}", e.getMessage());
            }
            // 断开连接时从监控面板移除
            ConnectionMonitorPanel monitorPanel = ServerMainFrame.getConnectionMonitorPanel();
            monitorPanel.removeConnection(clientConnection.getIpAddress());
            LOGGER.log(Level.INFO, "客户端连接关闭: {0}", clientConnection.getIpAddress());
        }
    }

    /**
     * 根据操作类型将请求分发到适当的处理方法。
     * @param request 要处理的客户端请求
     * @return 包含操作结果的响应
     */
    protected Response handleRequest(Request request) {
        if ("HEARTBEAT".equals(request.getAction())) {
            return new Response(true, "heartbeat_received");
        }
        Response response = new Response(true, "heartbeat_received");
        response.setAction(request.getAction());
        LOGGER.log(Level.FINE, "处理请求: {0}", request.getAction());

        try {
            switch (request.getAction()) {
                case Constants.ACTION_LOGIN:
                    handleLogin(request, response);
                    break;

                case Constants.ACTION_QUERY_BALANCE:
                    handleQueryBalance(request, response);
                    break;

                case Constants.ACTION_DEPOSIT:
                    handleDeposit(request, response);
                    break;

                case Constants.ACTION_WITHDRAW:
                    handleWithdraw(request, response);
                    break;

                case Constants.ACTION_TRANSFER:
                    handleTransfer(request, response);
                    break;

                case Constants.ACTION_CHANGE_PASSWORD:
                    handleChangePassword(request, response);
                    break;

                case Constants.ACTION_LOGOUT:
                    handleLogout(request, response);
                    break;

                case Constants.ACTION_RESET_PASSWORD:
                    return handleResetPassword(request, response);

                case Constants.ACTION_QUERY_TRANSACTIONS:
                    return handleQueryTransactions(request, response);

                case Constants.ACTION_SAVE_TRANSACTION:
                    return handleSaveTransaction(request, response);

                default:
                    response.setSuccess(false);
                    response.setError("未知操作");
                    LOGGER.log(Level.WARNING, "未知操作类型: {0}", request.getAction());
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "处理请求时出错: {0}", e.getMessage());
            response.setSuccess(false);
            response.setError("server_error");
        }
        return response;
    }

    /**
     * 处理用户登录认证。
     * @param request 包含凭证的登录请求
     * @param response 用于填充登录结果的响应
     * @return 指示登录成功/失败的响应
     */
    protected Response handleLogin(Request request, Response response) {
        String accountNumber = request.getAccountNumber();
        String password = request.getPassword();
        LOGGER.log(Level.INFO, "处理登录请求, 账户: {0}", accountNumber);

        // 从数据库加载账户
        Account account = accountService.loadAccount(accountNumber);
        if (account == null) {
            LOGGER.log(Level.WARNING, "登录失败 - 账户不存在: {0}", accountNumber);
            response.setSuccess(false);
            response.setError("account_not_exist");
            return response;
        }

        // 验证密码
        if (!account.getPassword().equals(password)) {
            LOGGER.log(Level.WARNING, "登录失败 - 密码错误, 账户: {0}", accountNumber);
            response.setSuccess(false);
            response.setError("password_mismatch");
            return response;
        }

        if ("冻结".equals(account.getStatus())) {
            LOGGER.log(Level.WARNING, "登录失败 - 账户已冻结: {0}", accountNumber);
            response.setSuccess(false);
            response.setError("account_frozen");
            return response;
        }

        clientConnection.setUsername(account.getUsername());
        clientConnection.setAccountNumber(accountNumber);
        LOGGER.log(Level.INFO, "登录成功 - 账户: {0}, 用户名: {1}",
                new Object[]{accountNumber, account.getUsername()});

        response.setSuccess(true);
        response.setMessage("登录成功");
        response.setUsername(account.getUsername());
        response.setAccountNumber(account.getAccountNumber());
        response.setData(account.getBalance());

        clientConnection.setUsername(account.getUsername());
        clientConnection.setAccountNumber(account.getAccountNumber());
        // 更新监控面板
        ConnectionMonitorPanel monitorPanel = ServerMainFrame.getConnectionMonitorPanel();
        monitorPanel.updateConnection(clientConnection);
        return response;
    }

    /**
     * 处理用户查询请求。
     * @param request 包含凭证的查询请求
     * @param response 用于填充查询结果的响应
     * @return 指示查询成功/失败的响应
     */
    protected Response handleQueryBalance(Request request, Response response) {
        String accountNumber = request.getAccountNumber();
        Account account = accountService.loadAccount(accountNumber);

        if (account == null) {
            response.setSuccess(false);
            response.setError("用户不存在");
            LOGGER.log(Level.WARNING, "用户登录失败，账号不存在，账号: {0}", accountNumber);
            return response;
        }

        response.setSuccess(true);
        // 添加日志
        LOGGER.log(Level.INFO, "响应设置完成 - 数据类型: " +
                (response.getData() != null ? response.getData().getClass().getName() : "null") +
                ", 值: " + response.getData());
        Object data = response.getData();
        System.out.println("查询到的余额数据类型：" + (data != null ? data.getClass() : "null"));
        System.out.println("余额数据值：" + data);

        // 修改数据返回方式
        Map<String, Object> resultData = new HashMap<>();
        resultData.put("balance", account.getBalance());
        response.setData(resultData); // 使用Map封装数据

        return response;
    }

    /**
     * 处理用户存款请求。
     * @param request 包含凭证的存款请求
     * @param response 用于填充存款结果的响应
     * @return 指示存款成功/失败的响应
     */
    protected Response handleDeposit(Request request, Response response) {
        String accountNumber = request.getAccountNumber();
        String amountStr = request.getAmount();

        Account account = accountService.loadAccount(accountNumber);
        if (account == null) {
            response.setSuccess(false);
            response.setError("用户不存在");
            LOGGER.log(Level.WARNING, "用户登录失败，账号不存在，账号: {0}", accountNumber);
            return response;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                response.setSuccess(false);
                response.setError("非法金额");
                LOGGER.log(Level.WARNING, "用户登录失败，金额错误，账号: {0}", accountNumber);
                return response;
            }

            // 更新余额
            double newBalance = account.getBalance() + amount;
            account.setBalance(newBalance);

            // 保存更新后的账户
            if (accountService.save(account)) {
                // 添加事务记录
                Transaction transaction = new Transaction(
                        accountNumber,
                        "存款",
                        amount,
                        null,
                        "现金存款"
                );
                accountService.saveTransaction(transaction);
                response.setSuccess(true);
                response.setMessage("存款成功");
                Map<String, Object> resultData = new HashMap<>();
                resultData.put("balance", account.getBalance());
                response.setData(resultData); // 使用Map封装数据
                LOGGER.log(Level.INFO, "存款成功 - 账号：{0}，新余额：{1}",
                        new Object[]{accountNumber, newBalance});
            } else {
                response.setSuccess(false);
                response.setError("存款失败");
            }
        } catch (NumberFormatException e) {
            response.setSuccess(false);
            response.setError("非法金额格式");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "处理存款请求时出错: {0}", e.getMessage());
            response.setSuccess(false);
            response.setError("server_error");
        }
        return response;
    }

    /**
     * 处理用户取款请求。
     * @param request 包含凭证的取款请求
     * @param response 用于填充取款结果的响应
     * @return 指示取款成功/失败的响应
     */
    protected Response handleWithdraw(Request request, Response response) {
        String accountNumber = request.getAccountNumber();
        String amountStr = request.getAmount();

        Account account = accountService.loadAccount(accountNumber);
        if (account == null) {
            response.setSuccess(false);
            response.setError("用户不存在");
            LOGGER.log(Level.WARNING, "用户登录失败，账号不存在，账号: {0}", accountNumber);
            return response;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                response.setSuccess(false);
                response.setError("非法金额");
                LOGGER.log(Level.WARNING, "金额错误，账号: {0}", accountNumber);
                return response;
            }

            if (account.getBalance() < amount) {
                response.setSuccess(false);
                response.setError("金额不足");
                LOGGER.log(Level.WARNING, "用户取款失败，余额不足，账号: {0}", accountNumber);
                return response;
            }

            // 更新余额
            double newBalance = account.getBalance() - amount;
            account.setBalance(newBalance);

            // 保存更新后的账户
            if (accountService.save(account)) {
                // 添加事务记录
                Transaction transaction = new Transaction(
                        accountNumber,
                        "取款",
                        amount,
                        null,
                        "ATM取现"
                );
                accountService.saveTransaction(transaction);
                response.setSuccess(true);
                response.setMessage("取款成功");
                Map<String, Object> resultData = new HashMap<>();
                resultData.put("balance", account.getBalance());
                response.setData(resultData); // 使用Map封装数据
                LOGGER.log(Level.INFO, "取款成功 - 账号：{0}，新余额：{1}",
                        new Object[]{accountNumber, newBalance});
            } else {
                response.setSuccess(false);
                response.setError("取款失败");
            }
        } catch (NumberFormatException e) {
            response.setSuccess(false);
            response.setError("非法金额格式");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "处理取款请求时出错: {0}", e.getMessage());
            response.setSuccess(false);
            response.setError("server_error");
        }
        return response;
    }

    /**
     * 处理用户转账请求。
     * @param request 包含凭证的转账请求
     * @param response 用于填充转账结果的响应
     * @return 指示转账成功/失败的响应
     */
    protected Response handleTransfer(Request request, Response response) {
        String fromAccountNumber = request.getAccountNumber();
        String toAccountNumber = request.getToAccount();
        String amountStr = request.getAmount();

        Account fromAccount = accountService.loadAccount(fromAccountNumber);
        Account toAccount = accountService.loadAccount(toAccountNumber);

        if (fromAccountNumber.equals(toAccountNumber)) {
            response.setSuccess(false);
            response.setError("无法转账给自己");
            return response;
        }

        if (fromAccount == null) {
            response.setSuccess(false);
            response.setError("转出账户不存在");
            return response;
        }

        if (toAccount == null) {
            response.setSuccess(false);
            response.setError("转入账户不存在");
            return response;
        }

        // 检查任一账户是否被冻结
        if ("冻结".equals(fromAccount.getStatus())) {
            response.setSuccess(false);
            response.setError("转出账户已冻结");
            return response;
        }

        if ("冻结".equals(toAccount.getStatus())) {
            response.setSuccess(false);
            response.setError("转入账户已冻结");
            return response;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                response.setSuccess(false);
                response.setError("非法金额");
                LOGGER.log(Level.WARNING, "转账失败，金额错误，转出账号: {0}", fromAccountNumber);
                return response;
            }

            if (fromAccount.getBalance() < amount) {
                response.setSuccess(false);
                response.setError("金额不足");
                return response;
            }

            // 扣除转出账户金额
            fromAccount.setBalance(fromAccount.getBalance() - amount);
            // 增加转入账户金额
            toAccount.setBalance(toAccount.getBalance() + amount);

            // 更新账户信息
            if (accountService.updateAccount(fromAccount) && accountService.updateAccount(toAccount)) {
                // 添加事务记录
                Transaction outTransaction = new Transaction(
                        fromAccountNumber,
                        "转账支出",
                        amount,
                        toAccountNumber,
                        "向" + toAccountNumber + "转账"
                );
                accountService.saveTransaction(outTransaction);

                Transaction inTransaction = new Transaction(
                        toAccountNumber,
                        "转账收入",
                        amount,
                        fromAccountNumber,
                        "来自" + fromAccountNumber + "的转账"
                );
                accountService.saveTransaction(inTransaction);
                response.setSuccess(true);
                response.setMessage("转账成功");
                Map<String, Object> resultData = new HashMap<>();
                resultData.put("balance", fromAccount.getBalance());
                response.setData(resultData); // 使用Map封装数据
            } else {
                response.setSuccess(false);
                response.setError("转账失败");
            }
        } catch (NumberFormatException e) {
            response.setSuccess(false);
            response.setError("金额格式错误");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "处理转账请求时出错: {0}", e.getMessage());
            response.setSuccess(false);
            response.setError("server_error");
        }
        return response;
    }

    /**
     * 处理用户修改密码请求。
     * @param request 包含凭证的修改请求
     * @param response 用于填充修改结果的响应
     * @return 指示修改成功/失败的响应
     */
    protected Response handleChangePassword(Request request, Response response) {
        String accountNumber = request.getAccountNumber();
        String oldPassword = request.getPassword();
        String newPassword = request.getNewPassword();

        Account account = accountService.loadAccount(accountNumber);
        if (account == null) {
            response.setSuccess(false);
            response.setError("用户不存在");
            LOGGER.log(Level.WARNING, "用户修改密码失败，账号: {0}", accountNumber);
            return response;
        }

        if (!account.getPassword().equals(oldPassword)) {
            response.setSuccess(false);
            response.setError("旧密码错误");
            LOGGER.log(Level.WARNING, "用户修改密码失败，旧密码错误，账号: {0}", accountNumber);
            return response;
        }

        if (newPassword == null || newPassword.length() < 6) {
            response.setSuccess(false);
            response.setError("非法密码");
            LOGGER.log(Level.WARNING, "用户修改密码失败，密码长度不足，账号: {0}", accountNumber);
            return response;
        }

        account.setPassword(newPassword);
        accountService.save(account);

        response.setSuccess(true);
        response.setMessage("密码修改成功");
        LOGGER.log(Level.INFO, "用户修改密码成功，账号: {0}", accountNumber);
        return response;
    }

    // 处理退出登录请求
    protected Response handleLogout(Request request, Response response) {
        response.setSuccess(true);
        response.setMessage("退出登录成功");
        LOGGER.log(Level.INFO, "用户退出登录，账号: {0}", clientConnection.getAccountNumber());
        return response;
    }

    // 处理重置密码请求
    protected Response handleResetPassword(Request request, Response response) {
        String accountNumber = request.getAccountNumber();
        String newPassword = request.getNewPassword();

        boolean success = accountService.resetPassword(accountNumber, newPassword);

        response.setSuccess(success);
        if (success) {
            response.setMessage("密码重置成功");
            LOGGER.log(Level.INFO, "用户密码重置成功，账号: {0}", accountNumber);
        } else {
            response.setError("密码重置失败");
            LOGGER.log(Level.WARNING, "用户密码重置失败，账号: {0}", accountNumber);
        }

        return response;
    }

    /**
     * 处理用户流水查询请求。
     * @param request 包含凭证的查询请求
     * @param response 用于填充查询结果的响应
     * @return 指示查询成功/失败的响应
     */
    protected Response handleQueryTransactions(Request request, Response response) {
        String accountNumber = request.getAccountNumber();
        try {
            // 获取分页参数并设置默认值
            int page = Integer.parseInt(request.getParam("page", "1"));
            int pageSize = Integer.parseInt(request.getParam("pageSize", "10"));

            // 查询交易记录
            List<Transaction> transactions = accountService.getAccountTransactions(
                    accountNumber,
                    page,
                    pageSize
            );

            if (transactions == null) {
                response.setSuccess(false);
                response.setError("查询交易记录失败");
                return response;
            }

            int totalRecords = accountService.getTransactionCount(accountNumber);
            int totalPages = (int) Math.ceil((double) totalRecords / pageSize);

            // 设置响应数据
            response.setSuccess(true);
            response.setTransactionData(transactions); // 使用专用字段

            // 添加分页信息
            Map<String, Object> params = new HashMap<>();
            params.put("currentPage", page);
            params.put("pageSize", pageSize);
            params.put("totalPages", totalPages);
            params.put("totalRecords", totalRecords);
            response.setParams(params);

            LOGGER.log(Level.INFO, "成功查询到 {0} 条交易记录，账号: {1}",
                    new Object[]{transactions.size(), accountNumber});

        } catch (NumberFormatException e) {
            response.setSuccess(false);
            response.setError("分页参数格式错误");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "处理查询请求失败，账号: " + accountNumber, e);
            response.setSuccess(false);
            response.setError("server_error");
        }
        return response;
    }


    // 添加处理保存交易记录的方法
    protected Response handleSaveTransaction(Request request, Response response) {
        Transaction transaction = (Transaction) request.getData();
        LOGGER.log(Level.INFO, "处理保存交易记录请求, 账户: {0}", transaction.getAccountNumber());

        boolean success = accountService.saveTransaction(transaction);
        if (success) {
            response.setSuccess(true);
            LOGGER.log(Level.INFO, "交易记录保存成功, 账户: {0}", transaction.getAccountNumber());
        } else {
            response.setSuccess(false);
            response.setError("保存交易记录失败");
            LOGGER.log(Level.WARNING, "交易记录保存失败, 账户: {0}", transaction.getAccountNumber());
        }
        return response;
    }
}