package com.mwn.yhble.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SharedPreferencesUtil {
    private static final String DEFAULT_PREF_NAME = "app_preferences";
    private static SharedPreferences sharedPreferences;

    /**
     * 初始化SharedPreferences
     * @param context 上下文
     */
    public static void init(Context context) {
        init(context, DEFAULT_PREF_NAME);
    }

    /**
     * 初始化SharedPreferences
     * @param context 上下文
     * @param prefName 偏好设置名称
     */
    public static void init(Context context, String prefName) {
        if (sharedPreferences == null) {
            sharedPreferences = context.getSharedPreferences(prefName, Context.MODE_PRIVATE);
        }
    }

    /**
     * 保存字符串（静态方法）
     * @param key 键
     * @param value 值
     */
    public static void saveString(String key, String value) {
        if (sharedPreferences != null) {
            sharedPreferences.edit().putString(key, value).apply();
        }
    }

    /**
     * 获取字符串（静态方法）
     * @param key 键
     * @param defaultValue 默认值
     * @return 保存的值
     */
    public static String loadString(String key, String defaultValue) {
        return sharedPreferences != null ? sharedPreferences.getString(key, defaultValue) : defaultValue;
    }

    /**
     * 保存整数
     * @param key 键
     * @param value 值
     */
    public static void putInt(String key, int value) {
        if (sharedPreferences != null) {
            sharedPreferences.edit().putInt(key, value).apply();
        }
    }

    /**
     * 获取整数
     * @param key 键
     * @param defaultValue 默认值
     * @return 保存的值
     */
    public static int getInt(String key, int defaultValue) {
        return sharedPreferences != null ? sharedPreferences.getInt(key, defaultValue) : defaultValue;
    }

    /**
     * 保存布尔值（静态方法）
     * @param key 键
     * @param value 值
     */
    public static void saveBoolean(String key, boolean value) {
        if (sharedPreferences != null) {
            sharedPreferences.edit().putBoolean(key, value).apply();
        }
    }

    /**
     * 获取布尔值（静态方法）
     * @param key 键
     * @param defaultValue 默认值
     * @return 保存的值
     */
    public static boolean loadBoolean(String key, boolean defaultValue) {
        return sharedPreferences != null ? sharedPreferences.getBoolean(key, defaultValue) : defaultValue;
    }

    /**
     * 保存长整型（静态方法）
     * @param key 键
     * @param value 值
     */
    public static void saveLong(String key, long value) {
        if (sharedPreferences != null) {
            sharedPreferences.edit().putLong(key, value).apply();
        }
    }

    /**
     * 获取长整型（静态方法）
     * @param key 键
     * @param defaultValue 默认值
     * @return 保存的值
     */
    public static long loadLong(String key, long defaultValue) {
        return sharedPreferences != null ? sharedPreferences.getLong(key, defaultValue) : defaultValue;
    }

    /**
     * 删除指定键的值（静态方法）
     * @param key 键
     */
    public static void removeKey(String key) {
        if (sharedPreferences != null) {
            sharedPreferences.edit().remove(key).apply();
        }
    }

    /**
     * 清除所有数据
     */
    public static void clear() {
        if (sharedPreferences != null) {
            sharedPreferences.edit().clear().apply();
        }
    }
    
    // ==================== 新增：实例方法支持 ====================
    
    private static SharedPreferencesUtil instance;
    private SharedPreferences instancePrefs;
    
    private SharedPreferencesUtil(Context context) {
        this.instancePrefs = context.getSharedPreferences("user_custom_data", Context.MODE_PRIVATE);
    }
    
    /**
     * 获取实例
     */
    public static synchronized SharedPreferencesUtil getInstance(Context context) {
        if (instance == null) {
            instance = new SharedPreferencesUtil(context);
        }
        return instance;
    }
    
    /**
     * 实例方法：保存字符串
     */
    public void putString(String key, String value) {
        instancePrefs.edit().putString(key, value).apply();
    }
    
    /**
     * 实例方法：获取字符串
     */
    public String getString(String key, String defaultValue) {
        return instancePrefs.getString(key, defaultValue);
    }
    
    /**
     * 实例方法：保存长整型
     */
    public void putLong(String key, long value) {
        instancePrefs.edit().putLong(key, value).apply();
    }
    
    /**
     * 实例方法：获取长整型
     */
    public long getLong(String key, long defaultValue) {
        return instancePrefs.getLong(key, defaultValue);
    }
    
    /**
     * 实例方法：保存布尔值
     */
    public void putBoolean(String key, boolean value) {
        instancePrefs.edit().putBoolean(key, value).apply();
    }
    
    /**
     * 实例方法：获取布尔值
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        return instancePrefs.getBoolean(key, defaultValue);
    }
    
    /**
     * 实例方法：删除键值
     */
    public void remove(String key) {
        instancePrefs.edit().remove(key).apply();
    }
    
    /**
     * 实例方法：获取所有键值对
     */
    public java.util.Map<String, ?> getAll() {
        return instancePrefs.getAll();
    }

    /**
     * 保存服药记录
     * @param context 上下文
     * @param pillBoxId 药盒ID
     * @param cellIndex 药格索引
     * @param takenTime 服药时间戳
     */
    public static void saveTakenRecord(Context context, String pillBoxId, int cellIndex, long takenTime) {
        String key = "taken_" + pillBoxId + "_" + cellIndex;
        getInstance(context).putLong(key, takenTime);
    }

    /**
     * 获取服药记录
     * @param context 上下文
     * @param pillBoxId 药盒ID
     * @param cellIndex 药格索引
     * @return 服药时间戳，0表示未服药
     */
    public static long getTakenRecord(Context context, String pillBoxId, int cellIndex) {
        String key = "taken_" + pillBoxId + "_" + cellIndex;
        return getInstance(context).getLong(key, 0);
    }
} 