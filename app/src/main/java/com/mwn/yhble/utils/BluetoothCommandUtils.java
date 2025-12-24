package com.mwn.yhble.utils;

import android.util.Log;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class BluetoothCommandUtils {
    private static final String TAG = "BluetoothCommandUtils";
    private static final int MAX_PACKET_SIZE = 20; // 最大数据包大小

    // 指令头
    private static final byte HEADER = (byte) 0x5A;

    // 读写类型
    public static final byte TYPE_READ = 0x00;
    public static final byte TYPE_READ_RESPONSE = 0x01;
    public static final byte TYPE_WRITE = 0x02;
    public static final byte TYPE_WRITE_RESPONSE = 0x03;

    // 指令类型
    public static final byte CMD_SSID = 0x72;
    public static final byte CMD_PWD = 0x73;
    public static final byte CMD_NETWORK_CONFIG = 0x74;
    public static final byte CMD_DEVICE_ID = 0x75;
    public static final byte CMD_RTC_SET = 0x20;
    public static final byte CMD_ALARM_CLOCK = 0x30;
    public static final byte CMD_NOTIFY_UPLOAD_EVENT = 0x40;

    /**
    * 生成读取SSID的指令（固定4字节格式）
    */
    public static byte[] generateReadSsidCommand() {
        return buildReadCommandPacket(CMD_SSID);
    }

    /**
    * 生成读取密码的指令（固定4字节格式）
    */
    public static byte[] generateReadPwdCommand() {
        return buildReadCommandPacket(CMD_PWD);
    }

    /**
    * 生成读取设备编号的指令（固定4字节格式）
    */
    public static byte[] generateReadDeviceIdCommand() {
        return buildReadCommandPacket(CMD_DEVICE_ID);
    }

    /**
    * 生成写入SSID的指令（支持多包）
    */
    public static byte[][] generateWriteSsidCommand(String ssid) {
        byte[] ssidBytes = ssid.getBytes(StandardCharsets.UTF_8);
        return buildMultiPacketWriteCommand(CMD_SSID, ssidBytes);
    }

    /**
    * 生成写入密码的指令（单包）
    */
    public static byte[] generateWritePwdCommand(String pwd) {
        byte[] pwdBytes = pwd.getBytes(StandardCharsets.UTF_8);
        if (pwdBytes.length > 16) {
            Log.e(TAG, "Password too long, max 16 bytes");
            return null;
        }
        return buildSinglePacketWriteCommand(CMD_PWD, pwdBytes);
    }

    /**
    * 生成配网生效指令（单包）
    */
    public static byte[] generateNetworkConfigCommand() {
        return new byte[]{HEADER, TYPE_WRITE, CMD_NETWORK_CONFIG, 0x00};
    }

    public static byte[] generateWriteRTCCommand() {
        long timestampSeconds = System.currentTimeMillis() / 1000; // 秒级时间戳
        byte[] bytes = new byte[4];
        // 高字节在前（大端序）
        bytes[0] = (byte) ((timestampSeconds >> 24) & 0xFF); // 最高位字节
        bytes[1] = (byte) ((timestampSeconds >> 16) & 0xFF);
        bytes[2] = (byte) ((timestampSeconds >> 8) & 0xFF);
        bytes[3] = (byte) (timestampSeconds & 0xFF);          // 最低位字节

        return new byte[]{HEADER, TYPE_WRITE,CMD_RTC_SET,bytes[0], bytes[1], bytes[2], bytes[3]};
    }

    public static byte[] generateWriteAlarmClockCommand(int enable, int year, int month, int day, int hour, int minute, int second)
    {
        byte[] a = MyUtils.datetimeTimestampToBytes(year,month,day,hour,minute,second);
        byte[] bytes = new byte[5];
        bytes[0] = (byte)enable;
        System.arraycopy(a, 0, bytes, 1, 4);

        return new byte[]{HEADER, TYPE_WRITE,CMD_ALARM_CLOCK,bytes[0],bytes[1],bytes[2],bytes[3],bytes[4]};
    }

    /**
    * 构建读指令数据包（固定4字节格式）
    */
    private static byte[] buildReadCommandPacket(byte cmdType) {
        return new byte[]{HEADER, TYPE_READ, cmdType, 0x00};
    }

    /**
    * 构建单包写入指令（不包含flag）
    */
    private static byte[] buildSinglePacketWriteCommand(byte cmdType, byte[] data) {
        byte[] command = new byte[3 + (data != null ? data.length : 0)];
        command[0] = HEADER;
        command[1] = TYPE_WRITE;
        command[2] = cmdType;

        if (data != null && data.length > 0) {
            System.arraycopy(data, 0, command, 3, data.length);
        }

        return command;
    }

    /**
    * 构建多包写入指令（包含flag）
    */
    private static byte[][] buildMultiPacketWriteCommand(byte cmdType, byte[] data) {
        if (data == null || data.length == 0) {
            return null;
        }

        // 计算每包最大数据长度（减去指令头3字节和flag1字节）
        int maxDataPerPacket = MAX_PACKET_SIZE - 4;
        int packetCount = (int) Math.ceil((double) data.length / maxDataPerPacket);

        byte[][] packets = new byte[packetCount][];
        int dataOffset = 0;

        for (int i = 0; i < packetCount; i++) {
            int remaining = data.length - dataOffset;
            int packetDataLength = Math.min(remaining, maxDataPerPacket);
            boolean isLastPacket = (i == packetCount - 1);

            byte flag = (byte) (isLastPacket ? 0x00 : 0x01);
            byte[] packetData = Arrays.copyOfRange(data, dataOffset, dataOffset + packetDataLength);

            // 构建包含flag的多包指令
            byte[] packet = new byte[4 + packetDataLength];
            packet[0] = HEADER;
            packet[1] = TYPE_WRITE;
            packet[2] = cmdType;
            packet[3] = flag;
            System.arraycopy(packetData, 0, packet, 4, packetDataLength);

            packets[i] = packet;
            dataOffset += packetDataLength;
        }

        return packets;
    }

    /**
     * 解析接收到的数据
     */
    public static CommandResult parseResponse(byte[] data) {
        if (data == null || data.length < 3) {
            Log.e(TAG, "Invalid response data");
            return null;
        }

        if (data[0] != HEADER) {
            Log.e(TAG, "Invalid command header");
            return null;
        }

        CommandResult result = new CommandResult();
        result.responseType = data[1];
        result.commandType = data[2];

        // 处理读取响应
        if (result.responseType == TYPE_READ_RESPONSE) {
            if (data.length >= 4 && result.commandType == CMD_SSID) {
                result.flag = data[3]; // 多包标志
                if (data.length > 4) {
                    result.data = Arrays.copyOfRange(data, 4, data.length);
                }
            } else if (data.length > 3) {
                result.data = Arrays.copyOfRange(data, 3, data.length);
            }
        }
        // 处理写入响应
        else if (result.responseType == TYPE_WRITE_RESPONSE) {
            result.success = data.length >= 4 && data[3] == 0x01;
        }

        return result;
    }

    public static class CommandResult {
        public byte responseType; // 响应类型
        public byte commandType;  // 指令类型
        public byte flag;         // 多包标志（仅多包数据有效）
        public byte[] data;       // 数据内容
        public boolean success;   // 操作是否成功

        public String getDataAsString() {
            return data != null ? new String(data, StandardCharsets.UTF_8) : null;
        }
    }
}