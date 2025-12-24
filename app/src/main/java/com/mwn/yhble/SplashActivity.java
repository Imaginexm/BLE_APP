package com.mwn.yhble;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;

import androidx.appcompat.app.AppCompatActivity;

import com.mwn.yhble.manager.GlobalBleManager;

public class SplashActivity extends AppCompatActivity {
    private static final int SPLASH_DURATION = 1500; // 1.5秒

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 不需要布局文件，使用主题背景

        // 初始化全局BLE管理器（如果需要）
        GlobalBleManager.getInstance(this);
        setContentView(R.layout.activity_splash);
        
        new Handler().postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, MainActivity.class);
            // 让MainActivity决定显示登录页面还是主页
            startActivity(intent);
            finish();
        }, SPLASH_DURATION);
    }
}
