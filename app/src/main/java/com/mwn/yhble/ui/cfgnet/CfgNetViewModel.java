package com.mwn.yhble.ui.cfgnet;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.mwn.yhble.service.BluetoothLeService;
import com.mwn.yhble.ui.base.BaseBleViewModel;
import com.mwn.yhble.utils.BluetoothCommandUtils;
import com.mwn.yhble.utils.MyUtils;
import com.mwn.yhble.utils.WifiHelper;

import java.util.ArrayList;
import java.util.List;

public class CfgNetViewModel extends BaseBleViewModel {
    private static final String TAG = "CfgNetViewModel";
    private final MutableLiveData<String> wifiInfo = new MutableLiveData<>("未获取到WiFi信息");
    private final MutableLiveData<String> wifiName = new MutableLiveData<>();
    private final MutableLiveData<List<android.bluetooth.BluetoothDevice>> foundDevices = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Integer> connectionState = new MutableLiveData<>();

    private final MutableLiveData<String> ap_ssid = new MutableLiveData<>();
    private final MutableLiveData<String> ap_pwd = new MutableLiveData<>();
    private final MutableLiveData<String> device_no = new MutableLiveData<>();
    private final MutableLiveData<String> ble_ack = new MutableLiveData<>();

    private WifiHelper wifiHelper;

    public CfgNetViewModel(@NonNull Application application) {
        super(application);
        wifiHelper = new WifiHelper(application);
        setupWifiListener();
        updateWifiName();
    }

    private void setupWifiListener() {
        wifiHelper.setWifiStateListener(new WifiHelper.WifiStateListener() {
            @Override
            public void onWifiStateChanged(boolean enabled) {
                if (!enabled) {
                    wifiName.postValue("WIFI未开启");
                }
            }

            @Override
            public void onWifiConnected(String ssid) {
                wifiName.postValue(ssid);
            }

            @Override
            public void onWifiDisconnected() {
                wifiName.postValue("未连接到WIFI");
            }
        });
    }

    private void updateWifiName() {
        String name = wifiHelper.getCurrentWifiName();
        wifiName.postValue(name);
    }

    @Override
    protected void handleDeviceFound(android.bluetooth.BluetoothDevice device) {
        Log.d(TAG, "发现设备: " + device.getName() + " (" + device.getAddress() + ")");
        List<android.bluetooth.BluetoothDevice> currentDevices = foundDevices.getValue();
        if (currentDevices == null) {
            currentDevices = new ArrayList<>();
        }
        
        // 检查设备是否已存在
        boolean deviceExists = false;
        for (android.bluetooth.BluetoothDevice existingDevice : currentDevices) {
            if (existingDevice.getAddress().equals(device.getAddress())) {
                deviceExists = true;
                Log.d(TAG, "设备已存在，跳过: " + device.getAddress());
                break;
            }
        }
        
        if (!deviceExists) {
            List<android.bluetooth.BluetoothDevice> newDevices = new ArrayList<>(currentDevices);
            newDevices.add(device);
            foundDevices.postValue(newDevices);
            Log.d(TAG, "添加新设备到列表，当前设备数量: " + newDevices.size());
        }
    }

    @Override
    public void handleDataReceived(byte[] data) {
        Log.d(TAG, "收到数据: " + MyUtils.bytesToHexString(data));
        // 处理配网相关的数据
        BluetoothCommandUtils.CommandResult result = BluetoothCommandUtils.parseResponse(data);
        if(result == null) return;
        Log.i(TAG, String.format("RECV CMD = %02X",result.commandType));
        if(result.commandType == BluetoothCommandUtils.CMD_DEVICE_ID && result.getDataAsString() != null) {
            device_no.postValue(result.getDataAsString());
        }
        else if(result.commandType == BluetoothCommandUtils.CMD_SSID) {
            if(result.responseType == BluetoothCommandUtils.TYPE_WRITE_RESPONSE) {
                ble_ack.postValue("write_ssid_ack:ok");
            }
        }
        else if(result.commandType == BluetoothCommandUtils.CMD_PWD) {
            if(result.responseType == BluetoothCommandUtils.TYPE_WRITE_RESPONSE) {
                ble_ack.postValue("write_pwd_ack:ok");
            }
        }
        else if(result.commandType == BluetoothCommandUtils.CMD_NETWORK_CONFIG) {
            if(result.responseType == BluetoothCommandUtils.TYPE_WRITE_RESPONSE) {
                ble_ack.postValue("write_cfg_ack:ok");
            }
        }
        else if(result.commandType == BluetoothCommandUtils.CMD_RTC_SET) {
            if(result.responseType == BluetoothCommandUtils.TYPE_WRITE_RESPONSE) {
                ble_ack.postValue("write_rtc_ack:ok");
            }
        }
    }

    public LiveData<String> getWifiInfo() {
        return wifiInfo;
    }

    public LiveData<String> getWifiName() {
        return wifiName;
    }

    public LiveData<List<android.bluetooth.BluetoothDevice>> getFoundDevices() {
        return foundDevices;
    }

    public LiveData<String> getDeviceNo() {
        return device_no;
    }

    public LiveData<String> getApSSID() {
        return ap_ssid;
    }

    public LiveData<String> getApPWD() {
        return ap_pwd;
    }
    public LiveData<String> getBleAck() {
        return ble_ack;
    }
    public void writeCmdApSSID(String ssid) {
        byte[][] a = BluetoothCommandUtils.generateWriteSsidCommand(ssid);
        if(a.length == 1) writeData(a[0]);
        else if(a.length == 2) {
            writeData(a[0]);
            writeData(a[1]);
        }
    }

    public void writeCmdApPWD(String pwd) {
        byte [] a = BluetoothCommandUtils.generateWritePwdCommand(pwd);
        writeData(a);
    }

    public void writeCmdSmartConfigConnect() {
        byte [] a = BluetoothCommandUtils.generateNetworkConfigCommand();
        writeData(a);
    }
    public void writeCmdRTC() {
        byte[] a = BluetoothCommandUtils.generateWriteRTCCommand();
        writeData(a);
    }

    public void readCmdDeviceNo() {
        byte [] a = BluetoothCommandUtils.generateReadDeviceIdCommand();
        writeData(a);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        wifiHelper.unregisterWifiReceiver();
    }

    @Override
    protected void onPageActive() {
        Log.d(TAG, "配网页面激活");
        // 断开当前蓝牙连接
        disconnectCurrentDevice();
        // 获取当前WiFi信息
        updateWifiInfo();
    }

//    private void showScanDialog() {
//        // TODO: 实现扫描对话框
//    }

    private void updateWifiInfo() {
        // TODO: 实现WiFi信息更新
        wifiInfo.postValue("当前WiFi: Test_SSID");
    }

    public void startScan() {
        Log.d(TAG, "开始扫描设备");
        // 清空已发现的设备列表
        foundDevices.postValue(new ArrayList<>());
        super.startScan();
    }

    public void stopScan() {
        Log.d(TAG, "停止扫描设备");
        super.stopScan();
    }

    public void connectToDevice(String deviceAddress) {
        Log.d(TAG, "连接设备: " + deviceAddress);
        super.connectToDevice(deviceAddress);
    }

    public void writeData(byte[] data) {
        super.writeData(data);
    }

    public void disconnectCurrentDevice() {
        super.disconnectCurrentDevice();
    }

    public void ensureDisconnected() {
        disconnectCurrentDevice();
        status.postValue("状态：已断开");
        deviceInfo.postValue("设备信息：未连接");
    }

    @Override
    public void onConnectionStateChange(int newState) {
        super.onConnectionStateChange(newState);
        Log.d(TAG, "连接状态变化: " + newState);
        connectionState.postValue(newState);
        
        switch (newState) {
            case BluetoothLeService.STATE_CONNECTED:
                // 获取当前连接的设备地址
                String deviceAddress = mainActivity != null ? mainActivity.getConnectedDeviceAddress() : null;
                if (deviceAddress != null) {
                    status.postValue("已连接(" + deviceAddress + ")");
                } else {
                    status.postValue("已连接");
                }
                break;
            case BluetoothLeService.STATE_DISCONNECTED:
                status.postValue("未连接");
                break;
            case BluetoothLeService.STATE_CONNECTING:
                status.postValue("正在连接...");
                break;
            case BluetoothLeService.STATE_DISCONNECTING:
                status.postValue("正在断开...");
                break;
        }
    }

    public LiveData<Integer> getConnectionState() {
        return connectionState;
    }
}
   