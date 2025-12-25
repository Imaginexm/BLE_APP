package com.mwn.yhble.config;

/**
 * 调试模式配置
 * 控制是否在 Home 页面显示蓝牙收发数据的调试窗口
 */
public class DebugConfig {
    /**
     * 调试模式标志
     * 设置为 true：在 HomeFragment 中显示可滑动的调试窗口，实时显示蓝牙收发数据
     * 设置为 false：隐藏调试窗口，APK 维持原有布局和功能不变
     */
    public static final boolean DEBUG_MODE = true;
}
