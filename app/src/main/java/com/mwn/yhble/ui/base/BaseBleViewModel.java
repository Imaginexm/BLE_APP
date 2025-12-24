package com.mwn.yhble.ui.base;

import android.annotation.SuppressLint;
import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mwn.yhble.MainActivity;
import com.mwn.yhble.service.BluetoothLeService;

public abstract class BaseBleViewModel extends AndroidViewModel {
    private static final String TAG = "BaseBleViewModel";
    protected final MutableLiveData<String> status = new MutableLiveData<>("未连接");
    protected final MutableLiveData<String> deviceInfo = new MutableLiveData<>("未连接");
    protected final MutableLiveData<Boolean> isBleConnected = new MutableLiveData<>(false);
    protected final MutableLiveData<String> error = new MutableLiveData<>();
    protected boolean isActive = false;
    @SuppressLint("StaticFieldLeak")
    protected MainActivity mainActivity;

    public BaseBleViewModel(@NonNull Application application) {
        super(application);
    }

    protected abstract void handleDeviceFound(android.bluetooth.BluetoothDevice device);
    public void handleDataReceived(byte[] data) {
        // 基类中的默认实现，子类可以重写
//        Log.d(TAG, "收到数据: " + bytesToHexString(data));
    }
    protected abstract void onPageActive();

    public void onDeviceFound(android.bluetooth.BluetoothDevice device) {
        handleDeviceFound(device);
    }

    public void setPageActive(boolean active) {
        Log.d(TAG, "setPageActive: " + active + ", current isActive: " + isActive);
        
        if (mainActivity == null) {
            Log.e(TAG, "MainActivity未设置");
            return;
        }
        
        isActive = active;
        
        if (active) {
            Log.d(TAG, "激活当前ViewModel");
            mainActivity.setActiveViewModel(this);
            onPageActive();
        } else {
            Log.d(TAG, "停用当前ViewModel");
            mainActivity.setActiveViewModel(null);
        }
    }

    public void setMainActivity(MainActivity activity) {
        this.mainActivity = activity;
        if (activity != null) {
            // 同步当前状态
            if (activity.getActiveViewModel() == this) {
                isActive = true;
                onPageActive();
            }
        }
    }

    public LiveData<String> getStatus() {
        return status;
    }

    public LiveData<Boolean> getBleConnected() {
        return isBleConnected;
    }

    public LiveData<String> getDeviceInfo() {
        return deviceInfo;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void startScan() {
        if (mainActivity != null) {
            mainActivity.startScan();
        }
    }

    public void stopScan() {
        if (mainActivity != null) {
            mainActivity.stopScan();
        }
    }

    public void connectToDevice(String deviceAddress) {
        if (mainActivity != null) {
            // 先断开当前连接
            mainActivity.disconnect();
            // 等待一小段时间后连接新设备
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                mainActivity.connectToDevice(deviceAddress);
            }, 500);
        }
    }

    public void disconnectCurrentDevice() {
        Log.d(TAG, "disconnectCurrentDevice");
        if (mainActivity != null) {
            mainActivity.disconnect();
        }
    }

    public void writeData(byte[] data) {
        if (mainActivity != null) {
            mainActivity.writeData(data);
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (isActive && mainActivity != null) {
            mainActivity.setActiveViewModel(null);
        }
    }

    public void onConnectionStateChange(int newState) {
        // 基类中的默认实现，子类可以重写
        Log.d(TAG, "连接状态变化: " + newState);
        switch (newState) {
            case BluetoothLeService.STATE_CONNECTED:
                isBleConnected.postValue(true);
                break;
            case BluetoothLeService.STATE_DISCONNECTED:
                isBleConnected.postValue(false);
                break;
        }
    }
} 