package com.agent.voice;

import com.agent.agent.Agent;

import javax.sound.sampled.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Java 语音交互模块
 * <p>
 * 支持：
 * - 录音（javax.sound 系统麦克风）
 * - 语音合成（调用 edge-tts 或系统 TTS）
 * - REST 端点接收音频文件返回文本
 * <p>
 * 对比 Python 版：Java 的语音库生态不如 Python 丰富，
 * 生产环境推荐"前端录音 + 后端处理"架构。
 */
public class VoiceIO {

    private static final AudioFormat FORMAT = new AudioFormat(
            16000, 16, 1, true, false  // 16kHz, 16bit, mono
    );

    /**
     * 从麦克风录音（WAV 格式字节数组）
     */
    public static byte[] record(int seconds) throws Exception {
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
        if (!AudioSystem.isLineSupported(info)) {
            throw new IOException("麦克风不可用");
        }

        try (TargetDataLine line = (TargetDataLine) AudioSystem.getLine(info)) {
            line.open(FORMAT);
            line.start();

            System.out.println("🎤 录音中... " + seconds + " 秒");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            long end = System.currentTimeMillis() + seconds * 1000L;

            while (System.currentTimeMillis() < end) {
                int count = line.read(buffer, 0, buffer.length);
                if (count > 0) out.write(buffer, 0, count);
            }

            line.stop();
            return out.toByteArray();
        }
    }

    /**
     * 用系统 TTS 朗读文本（Windows 用 PowerShell，macOS 用 say）
     */
    public static void speak(String text) throws Exception {
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) {
            // Windows: PowerShell 调用 SAPI
            ProcessBuilder pb = new ProcessBuilder(
                    "powershell", "-Command",
                    "Add-Type -AssemblyName System.Speech; " +
                    "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                    "$s.Rate = 1; " +
                    "$s.Speak('" + text.replace("'", "''") + "')"
            );
            pb.start();
        } else if (os.contains("mac")) {
            new ProcessBuilder("say", text).start();
        } else {
            // Linux: espeak
            new ProcessBuilder("espeak", text).start();
        }
    }

    /**
     * 调用云端 STT 识别语音（需要 API Key）
     * 这里用 mock 示例，实际可接阿里云/腾讯云/百度 ASR
     */
    public static String recognize(byte[] audioBytes) throws Exception {
        // 简化：保存为文件，提示用户用云端 API
        Path tmpFile = Files.createTempFile("voice_", ".wav");
        Files.write(tmpFile, audioBytes);
        System.out.println("📁 音频已保存: " + tmpFile);

        // TODO: 接入百度/阿里/腾讯 ASR API
        // 示例：百度短语音识别
        // String result = BaiduAsrClient.recognize(audioBytes, "wav", 16000);

        return "[需要配置 ASR 服务] 音频已保存到: " + tmpFile;
    }
}
