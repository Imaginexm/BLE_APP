package com.mwn.yhble;

import android.app.Application;
import android.util.Log;

import com.mwn.yhble.manager.GlobalBleManager;
import com.mwn.yhble.manager.MedicinePackageManager;
import com.mwn.yhble.data.datasource.LocalAssetDataSource;
import com.mwn.yhble.data.repository.LocalDataRepository;
import com.mwn.yhble.utils.SharedPreferencesUtil;

public class YHBleApplication extends Application {
    private static final String TAG = "YHBleApplication";
    private static YHBleApplication instance;

    private MedicinePackageManager medicinePackageManager;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        
        // 初始化SharedPreferences工具类
        SharedPreferencesUtil.init(this);
        
        // 初始化全局BLE管理器
//        GlobalBleManager.getInstance(this);

        // 初始化药包管理器
        medicinePackageManager = MedicinePackageManager.getInstance(this);

        // 测试数据层 (临时) - 暂时注释掉避免崩溃
        // testDataLayer();

        Log.d(TAG, "Application onCreate: 全局BLE管理器初始化完成");
    }

    public MedicinePackageManager getMedicinePackageManager() {
        return medicinePackageManager;
    }

    public static YHBleApplication getInstance() {
        return instance;
    }
    
    /**
     * 测试数据层功能 (临时方法)
     */
    private void testDataLayer() {
        try {
            Log.d(TAG, "=== 开始测试数据层 ===");
            
            // 测试数据源
            LocalAssetDataSource dataSource = LocalAssetDataSource.getInstance(this);
            Log.d(TAG, "数据源初始化成功");
            
            // 快速测试用户数据
            int userCount = dataSource.getUsers().size();
            Log.d(TAG, "✅ 用户数据加载: " + userCount + " 个用户");
            
            // 快速测试药盒数据  
            int pillBoxCount = dataSource.getPillBoxes().size();
            Log.d(TAG, "✅ 药盒数据加载: " + pillBoxCount + " 个药盒");
            
            // 测试登录
            boolean loginTest = dataSource.validateLogin("18800001234", "123457") != null;
            Log.d(TAG, "✅ 登录测试: " + (loginTest ? "通过" : "失败"));
            
            // 测试Repository
            LocalDataRepository repository = LocalDataRepository.getInstance(this);
            Log.d(TAG, "✅ Repository初始化成功");
            
            Log.d(TAG, "=== 数据层测试完成 ===");
            
        } catch (Exception e) {
            Log.e(TAG, "❌ 数据层测试失败", e);
        }
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        // 释放全局BLE管理器
        GlobalBleManager.getInstance(this).release();
        Log.d(TAG, "Application onTerminate: 全局BLE管理器已释放");
    }
} 