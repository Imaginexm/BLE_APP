package com.mwn.yhble.manager;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Log;

import com.mwn.yhble.service.BluetoothLeService;
import com.mwn.yhble.ui.base.BaseBleViewModel;

public class GlobalBleManager {
    private static final String TAG = "GlobalBleManager";
    private static GlobalBleManager instance;
    private HandlerThread bleThread;
    private Handler bleHandler;
    private BluetoothLeService bleService;
    private final Context context;
    private boolean isInitialized = false;

    private GlobalBleManager(Context context) {
        this.context = context.getApplicationContext();
        initBleThread();
    }

    public static synchronized GlobalBleManager getInstance(Context context) {
        if (instance == null) {
            instance = new GlobalBleManager(context);
        }
        return instance;
    }

    private void initBleThread() {
        if (bleThread == null) {
            bleThread = new HandlerThread("BleThread");
            bleThread.start();
            bleHandler = new Handler(bleThread.getLooper());
            initializeBleService();
        }
    }

    private void initializeBleService() {
        bleHandler.post(() -> {
            if (bleService == null) {
                bleService = new BluetoothLeService();
                bleService.onCreate();
                isInitialized = true;
                Log.d(TAG, "BLE服务初始化完成");
            }
        });
    }

    public void registerViewModel(BaseBleViewModel viewModel) {
        if (isInitialized) {
            bleHandler.post(() -> {
                if (bleService != null) {
                    bleService.registerViewModel(viewModel);
                }
            });
        }
    }

    public void unregisterViewModel(BaseBleViewModel viewModel) {
        if (isInitialized) {
            bleHandler.post(() -> {
                if (bleService != null) {
                    bleService.unregisterViewModel(viewModel);
                }
            });
        }
    }

    public void startScan() {
        if (isInitialized) {
            bleHandler.post(() -> {
                if (bleService != null) {
                    bleService.startScan();
                }
            });
        }
    }

    public void stopScan() {
        if (isInitialized) {
            bleHandler.post(() -> {
                if (bleService != null) {
                    bleService.stopScan();
                }
            });
        }
    }

    public void connectToDevice(String deviceAddress) {
        if (isInitialized) {
            bleHandler.post(() -> {
                if (bleService != null) {
                    bleService.connectToDevice(deviceAddress);
                }
            });
        }
    }

    public void disconnect() {
        if (isInitialized) {
            bleHandler.post(() -> {
                if (bleService != null) {
                    bleService.disconnect();
                }
            });
        }
    }

    public void writeData(byte[] data) {
        if (isInitialized) {
            bleHandler.post(() -> {
                if (bleService != null) {
                    bleService.writeData(data);
                }
            });
        }
    }

    public void release() {
        if (bleThread != null) {
            bleHandler.post(() -> {
                if (bleService != null) {
                    bleService.onDestroy();
                    bleService = null;
                }
            });
            bleThread.quit();
            bleThread = null;
            isInitialized = false;
            instance = null;
        }
    }

    public boolean isInitialized() {
        return isInitialized;
    }

    public String getConnectedDeviceAddress() {
        if (bleService != null) {
            return bleService.getConnectedDeviceAddress();
        }
        return null;
    }
} 