package com.mwn.yhble.utils;

import java.util.Calendar;

public class MyUtils {
    // 将字节数组转换为十六进制字符串
    public static String bytesToHexString(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }

    // 将十六进制字符串转换为字节数组
    public static byte[] hexStringToBytes(String hexString) {
        if (hexString == null || hexString.isEmpty()) {
            return new byte[0];
        }

        // 移除所有空格
        hexString = hexString.replaceAll("\\s", "");

        // 检查字符串长度是否为偶数
        if (hexString.length() % 2 != 0) {
            throw new IllegalArgumentException("十六进制字符串长度必须为偶数");
        }

        byte[] bytes = new byte[hexString.length() / 2];
        for (int i = 0; i < hexString.length(); i += 2) {
            String hex = hexString.substring(i, i + 2);
            try {
                bytes[i / 2] = (byte) Integer.parseInt(hex, 16);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("无效的十六进制字符: " + hex);
            }
        }
        return bytes;
    }

    public static byte[] datetimeTimestampToBytes(int year, int month, int day, int hour, int minute, int second)
    {
        Calendar calendar = Calendar.getInstance();
        calendar.set(year, month - 1, day, hour, minute, second);
        calendar.set(Calendar.MILLISECOND, 0);
        long timestampSeconds = calendar.getTimeInMillis() / 1000; // 秒级时间戳

        byte[] bytes = new byte[4];
        // 高字节在前（大端序）
        bytes[0] = (byte) ((timestampSeconds >> 24) & 0xFF); // 最高位字节
        bytes[1] = (byte) ((timestampSeconds >> 16) & 0xFF);
        bytes[2] = (byte) ((timestampSeconds >> 8) & 0xFF);
        bytes[3] = (byte) (timestampSeconds & 0xFF);          // 最低位字节

        return bytes;
    }
}
