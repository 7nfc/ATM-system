package com.atm.client;

import com.atm.client.audio.BackgroundMusicPlayer;
import com.atm.client.gui.LoginFrame;

import javax.swing.*;
import java.awt.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ATM客户端主类，负责启动应用程序。
 * 功能包括：
 * 1. 初始化用户界面
 * 2. 播放背景音乐
 * 3. 显示登录窗口
 */
public class ATMClient2 {
    //背景音乐播放器实例
    private static final BackgroundMusicPlayer musicPlayer = new BackgroundMusicPlayer();

    //静态代码块：在类加载时自动执行，且只执行一次
    static {
        // 配置日志记录，设置客户端和公共模块的日志级别
        Logger.getLogger("com.atm.client").setLevel(Level.ALL);
        Logger.getLogger("com.atm.common").setLevel(Level.ALL);
    }

    /**
     * 主方法，客户端程序入口
     */
    public static void main(String[] args) {
        // 确保在事件分发线程(EDT)中运行
        SwingUtilities.invokeLater(() -> {
            //invokeLater()：将任务提交到 EDT 队列，不阻塞当前线程
            //invokeAndWait()：将任务提交到 EDT 队列并阻塞当前线程，直到任务完成
            System.out.println("客户端启动中...");

            try {
                setupUI();// 设置UI外观
                playBackgroundMusic("/sounds/background4.wav");

                // 显式创建并显示登录窗口
                LoginFrame loginFrame = new LoginFrame();
                loginFrame.setVisible(true);

                System.out.println("登录窗口已显示"); // 调试输出
            } catch (Exception e) {
                System.err.println("客户端启动失败:");
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "客户端启动失败: " + e.getMessage(),
                        "错误",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /**
     * 设置UI外观和主题
     */
    private static void setupUI() {
        try {
            // 设置Nimbus主题的颜色
            UIManager.put("nimbusBase", new Color(186, 0, 0));//控制焦点和选中元素的颜色
            UIManager.put("nimbusBlueGrey", new Color(186, 0, 0));//控制背景和边框颜色
            UIManager.put("control", new Color(248, 248, 248));//控制普通控件的背景颜色

            // 查找并设置Nimbus外观
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 播放背景音乐
     * @param musicFile 音乐文件路径
     */
    private static void playBackgroundMusic(String musicFile) {
        try {
            musicPlayer.play(musicFile);
        } catch (Exception e) {
            System.err.println("无法播放背景音乐: " + e.getMessage());
        }
    }

    /**
     * 获取背景音乐播放器实例
     * @return BackgroundMusicPlayer实例
     */
    public static BackgroundMusicPlayer getMusicPlayer() {
        return musicPlayer;
    }

}