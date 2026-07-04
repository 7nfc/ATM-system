package com.atm.client.net;

import com.atm.client.model.Request;

import java.io.*;
import java.net.Socket;

/**
 * NetworkHandler 管理与服务器的网络连接。
 * 它处理请求发送和响应接收，并提供基本的连接管理功能。
 */
public class NetworkHandler {
    // 网络资源
    protected Socket socket; // 连接套接字
    protected ObjectOutputStream out;// 到服务器的输出流
    protected ObjectInputStream in; // 来自服务器的输入流
    protected volatile boolean connected = false; // 连接状态（使用volatile保证线程安全）

    /**
     * 默认构造函数。
     */
    public NetworkHandler() {
    }

    /**
     * 使用服务器连接参数构造 NetworkHandler。
     *
     * @param serverIp   服务器IP地址
     * @param serverPort 服务器端口号
     * @throws IOException 如果连接失败
     */
    public NetworkHandler(String serverIp, int serverPort) throws IOException {
        try {
            // 建立连接
            socket = new Socket(serverIp, serverPort);
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());
            connected = true;
        } catch(IOException e) {
            connected = false;
            System.out.println("网络连接失败："+e.getMessage());
            throw e;
        }
    }

    /**
     * 向服务器发送请求并返回响应。
     *
     * @param request 要发送的请求
     * @return 服务器的响应
     * @throws IOException            如果发生网络错误
     * @throws ClassNotFoundException 如果响应反序列化失败
     */
    public Object sendRequest(Request request) throws IOException, ClassNotFoundException {
        checkConnection(); // 验证连接处于活动状态
        synchronized (this) { // 线程安全的请求处理
            out.writeObject(request);
            out.flush();
            return in.readObject();
        }
    }

    /**
     * 验证连接是否处于活动状态并准备就绪。
     *
     * @throws IOException 如果连接未建立或已关闭
     */
    protected void checkConnection() throws IOException {
        if (!connected || out == null || in == null) {
            throw new IOException("连接未建立或已关闭");
        }
    }

    /**
     * 检查连接当前是否处于活动状态。
     *
     * @return 如果已连接则返回true，否则返回false
     */
    public void closeConnection() throws IOException {
        connected = false;
        if (out != null) out.close();
        if (in != null) in.close();
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }

    public boolean isConnected() {
        return connected &&
                socket != null &&
                !socket.isClosed() &&
                socket.isConnected() &&
                !socket.isInputShutdown() &&
                !socket.isOutputShutdown() &&
                isActuallyConnected(); // 添加真实连接检查
    }
    /**
     * 通过发送测试字节执行底层连接检查。
     *
     * @return 如果测试成功则返回true，否则返回false
     */
    private boolean isActuallyConnected() {
        try {
            // 发送 1 字节的心跳包
            socket.getOutputStream().write(0);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
