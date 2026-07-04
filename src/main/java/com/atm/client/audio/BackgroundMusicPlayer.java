package com.atm.client.audio;

import javax.sound.sampled.*;
import java.net.URL;

/**
 * 背景音乐播放器类，用于播放、停止和控制背景音乐
 */
public class BackgroundMusicPlayer {
    private Clip clip;// 音频剪辑对象，用于播放音乐
    private boolean isPlaying = false; // 标识音乐是否正在播放

    /**
     * 播放指定的音乐文件
     * @param musicFile 音乐文件路径（相对于classpath）
     */
    public void play(String musicFile) {
        try {
            // 1. 停止当前播放
            stop();

            // 2. 获取资源URL
            URL url = getClass().getResource(musicFile);
            if (url == null) {
                System.err.println("[音乐播放] 资源未找到: " + musicFile);
                return;
            }

            // 3. 获取音频流并检查格式
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(url);
            //AudioSystem - 提供对音频系统资源的访问，是处理音频的主要入口点
            AudioFormat format = audioIn.getFormat();

            // 4.  添加格式转换器（如MP3需要转换）
            if (!isFormatSupported(format)) {
                AudioFormat targetFormat = new AudioFormat(
                        AudioFormat.Encoding.PCM_SIGNED,// 编码方式：有符号PCM
                        format.getSampleRate(), // 采样率：保持原始采样率
                        16,// 采样大小：16位
                        format.getChannels(), // 声道数：保持原始声道数
                        format.getChannels() * 2, // 帧大小：声道数 * 2字节/样本
                        format.getSampleRate(),  // 帧速率：与采样率相同
                        false); // 字节顺序：小端

                audioIn = AudioSystem.getAudioInputStream(targetFormat, audioIn);
            }

            // 5. 创建Clip并打开流
            // 创建 DataLine.Info 对象，指定所需的行类型和格式
            DataLine.Info info = new DataLine.Info(Clip.class, audioIn.getFormat());
            // 从音频系统获取符合要求的 Clip
            clip = (Clip) AudioSystem.getLine(info);
            clip.open(audioIn);// 打开音频流，将音频数据加载到 Clip 中
            clip.loop(Clip.LOOP_CONTINUOUSLY);// 设置 Clip 持续循环播放
            isPlaying = true;

        } catch (UnsupportedAudioFileException e) {
            System.err.println("[音乐播放] 不支持的音频格式，请使用WAV格式: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("[音乐播放] 播放错误: " + e.getMessage());
        }
    }

    /**
     * 停止当前播放的音乐
     */
    public void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();
            isPlaying = false;
            System.out.println("[音乐播放] 已停止");
        }
    }

    /**
     * 切换静音状态
     */
    public void toggleMute() {
        if (clip != null) {
            if (isPlaying) {
                clip.stop();
                isPlaying = false;
            } else {
                clip.start();
                isPlaying = true;
            }
            System.out.println("[音乐播放] 状态: " + (isPlaying ? "播放" : "静音"));
        }
    }


    /**
     * 检查音乐是否正在播放
     * @return true表示正在播放，false表示停止
     */
    public boolean isPlaying() {
        return isPlaying;
    }

    /**
     * 检查音频格式是否支持
     * @param format 音频格式对象
     * @return true表示支持，false表示不支持
     */
    private boolean isFormatSupported(AudioFormat format) {
        // 检查是否支持PCM格式
        //在实际应用中，许多复杂格式（如 MP3、WAV、AIFF 等）在播放前通常会被解码为 PCM 格式。
        // 因此，检查系统是否支持 PCM 格式是判断音频能否播放的关键。
        // PCM_SIGNED：有符号脉冲编码调制，是最常见的无损音频编码格式
        //PCM_UNSIGNED：无符号脉冲编码调制，较少使用但同样是基本的音频编码格式
        return format.getEncoding() == AudioFormat.Encoding.PCM_SIGNED ||
                format.getEncoding() == AudioFormat.Encoding.PCM_UNSIGNED;
    }
}