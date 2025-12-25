package com.mwn.yhble.debug;

import android.util.Log;
import com.mwn.yhble.utils.MyUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 蓝牙调试日志管理器
 * 用于记录蓝牙设备的发送和接收数据（16进制格式）
 * 支持线程安全的日志采集和格式化输出
 */
public class BleDebugLogger {
    private static final String TAG = "BleDebugLogger";
    private static final int MAX_LOGS = 100; // 最多保留 100 条日志，防止内存溢出
    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault());

    private final List<DebugLog> logs;

    /**
     * 内部日志条目类
     */
    private static class DebugLog {
        String timestamp;  // 时间戳
        String type;       // "SEND" 或 "RECV"
        String hexData;    // 16进制数据字符串
        
        DebugLog(String timestamp, String type, String hexData) {
            this.timestamp = timestamp;
            this.type = type;
            this.hexData = hexData;
        }

        @Override
        public String toString() {
            return String.format("[%s] %s: %s", timestamp, type, hexData);
        }
    }

    public BleDebugLogger() {
        this.logs = new ArrayList<>();
    }

    /**
     * 添加日志条目
     * @param type "SEND" 或 "RECV"
     * @param data 蓝牙数据（字节数组）
     */
    public synchronized void addLog(String type, byte[] data) {
        if (data == null || data.length == 0) {
            return;
        }

        String timestamp = TIME_FORMAT.format(new Date());
        String hexData = MyUtils.bytesToHexString(data);
        DebugLog log = new DebugLog(timestamp, type, hexData);

        logs.add(log);
        Log.d(TAG, log.toString());

        // 如果日志条数超过上限，删除最早的条目
        if (logs.size() > MAX_LOGS) {
            logs.remove(0);
        }
    }

    /**
     * 添加文本形式的日志条目（用于显示可读信息）
     * @param type 类型标识，例如 "INFO" 或 "SEND-TIME"
     * @param text 可读文本内容
     */
    public synchronized void addLog(String type, String text) {
        if (text == null || text.isEmpty()) return;

        String timestamp = TIME_FORMAT.format(new Date());
        DebugLog log = new DebugLog(timestamp, type, text);

        logs.add(log);
        Log.d(TAG, log.toString());

        if (logs.size() > MAX_LOGS) {
            logs.remove(0);
        }
    }

    /**
     * 获取格式化后的日志字符串（用于 UI 展示）
     * 每条日志占一行，最新的日志在最后
     */
    public synchronized String getFormattedLog() {
        if (logs.isEmpty()) {
            return "等待数据...";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < logs.size(); i++) {
            sb.append(logs.get(i).toString());
            if (i < logs.size() - 1) {
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * 清空所有日志
     */
    public synchronized void clear() {
        logs.clear();
    }

    /**
     * 获取日志条数
     */
    public synchronized int getLogCount() {
        return logs.size();
    }
}
