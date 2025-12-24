package com.mwn.yhble.utils;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.util.Log;
import androidx.core.content.ContextCompat;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class FileUtils {
    private static final String TAG = "FileUtils";

    // 获取公共存储目录下的应用专用目录
    public static File getAppPublicDir(Context context) {
        File dir;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOCUMENTS), "SmartMedicineBox");
        } else {
            dir = new File(Environment.getExternalStorageDirectory(), "Documents/SmartMedicineBox");
        }

        if (!dir.exists() && !dir.mkdirs()) {
            Log.e(TAG, "无法创建目录: " + dir.getAbsolutePath());
        }
        return dir;
    }

    // 写入文件
    public static boolean writeToFile(Context context, String fileName, String content) {
        File file = new File(getAppPublicDir(context), fileName);
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(content);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "写入文件失败: " + e.getMessage());
            return false;
        }
    }

    // 读取文件
    public static String readFromFile(Context context, String fileName) {
        File file = new File(getAppPublicDir(context), fileName);
        if (!file.exists()) return null;

        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
            return content.toString();
        } catch (IOException e) {
            Log.e(TAG, "读取文件失败: " + e.getMessage());
            return null;
        }
    }

    // 获取外部存储根目录
    public static File getRootDir() {
        return Environment.getExternalStorageDirectory();
    }

    // 写入根目录文件
    public static boolean writeToRootFile(Context context, String fileName, String content) {
        File file = new File(getRootDir(), fileName);
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(content);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "写入文件失败: " + e.getMessage());
            return false;
        } catch (SecurityException e) {
            Log.e(TAG, "无写入权限: " + e.getMessage());
            return false;
        }
    }

    // 读取根目录文件
    public static String readFromRootFile(Context context, String fileName) {
        File file = new File(getRootDir(), fileName);
        if (!file.exists()) {
            Log.d(TAG, "文件不存在: " + file.getAbsolutePath());
            return null;
        }

        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
            return content.toString();
        } catch (IOException e) {
            Log.e(TAG, "读取文件失败: " + e.getMessage());
            return null;
        } catch (SecurityException e) {
            Log.e(TAG, "无读取权限: " + e.getMessage());
            return null;
        }
    }
}