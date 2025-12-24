package com.mwn.yhble.service;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mwn.yhble.YHBleApplication;
import com.mwn.yhble.ui.base.BaseBleViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BluetoothLeService {
    private static final String TAG = "BluetoothLeService";
    
    // 蓝牙连接状态常量
    public static final int STATE_DISCONNECTED = 0;
    public static final int STATE_CONNECTING = 1;
    public static final int STATE_CONNECTED = 2;
    public static final int STATE_DISCONNECTING = 3;
    
    private static final UUID SERVICE_UUID = UUID.fromString("0000FF00-0000-1000-8000-00805f9b34fb");
    private static final UUID WRITE_CHARACTERISTIC_UUID = UUID.fromString("0000FF01-0000-1000-8000-00805f9b34fb");
    private static final UUID NOTIFY_CHARACTERISTIC_UUID = UUID.fromString("0000FF02-0000-1000-8000-00805f9b34fb");
    private static final UUID CLIENT_CHARACTERISTIC_CONFIG = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    private BluetoothManager bluetoothManager;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothLeScanner bluetoothLeScanner;
    private BluetoothGatt bluetoothGatt;
    private boolean isScanning = false;

    // LiveData用于状态通知
    private final MutableLiveData<String> connectionState = new MutableLiveData<>("未连接");
    private final MutableLiveData<String> deviceInfo = new MutableLiveData<>("未连接");
    private final MutableLiveData<Boolean> isConnected = new MutableLiveData<>(false);
    private final MutableLiveData<byte[]> receivedData = new MutableLiveData<>();
    private final MutableLiveData<String> scanState = new MutableLiveData<>("未扫描");
    private final MutableLiveData<List<BluetoothDevice>> foundDevices = new MutableLiveData<>(new ArrayList<>());
    private final List<BaseBleViewModel> activeViewModels = new ArrayList<>();

    public void onCreate() {
        initializeBluetooth();
    }

    public void onDestroy() {
        if (bluetoothGatt != null) {
            bluetoothGatt.close();
            bluetoothGatt = null;
        }
        stopScan();
    }

    private void initializeBluetooth() {
        Context context = YHBleApplication.getInstance();
        bluetoothManager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        bluetoothAdapter = bluetoothManager.getAdapter();
        if (bluetoothAdapter != null && bluetoothAdapter.isEnabled()) {
            bluetoothLeScanner = bluetoothAdapter.getBluetoothLeScanner();
            Log.d(TAG, "蓝牙适配器初始化成功");
        } else {
            Log.e(TAG, "蓝牙适配器未启用或不可用");
        }
    }

    // 获取LiveData
    public LiveData<String> getConnectionState() {
        return connectionState;
    }

    public LiveData<String> getDeviceInfo() {
        return deviceInfo;
    }

    public LiveData<Boolean> getIsConnected() {
        return isConnected;
    }

    public LiveData<byte[]> getReceivedData() {
        return receivedData;
    }

    public LiveData<String> getScanState() {
        return scanState;
    }

    public LiveData<List<BluetoothDevice>> getFoundDevices() {
        return foundDevices;
    }

    // BLE操作
    public void startScan() {
        if (!isScanning && checkPermissions()) {
            isScanning = true;
            // 清空已发现的设备列表
            foundDevices.postValue(new ArrayList<>());
            
            // 确保蓝牙适配器已初始化
            if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
                initializeBluetooth();
            }
            
            ScanSettings settings = new ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
                    .setMatchMode(ScanSettings.MATCH_MODE_AGGRESSIVE)
                    .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
                    .build();
            bluetoothLeScanner.startScan(null, settings, scanCallback);
            scanState.postValue("正在扫描");
            Log.d(TAG, "开始扫描设备");
        }
    }

    public void stopScan() {
        if (isScanning) {
            isScanning = false;
            bluetoothLeScanner.stopScan(scanCallback);
            scanState.postValue("扫描已停止");
            Log.d(TAG, "停止扫描设备");
        }
    }

    public void connectToDevice(String deviceAddress) {
        if (deviceAddress != null && checkPermissions()) {
            BluetoothDevice device = bluetoothAdapter.getRemoteDevice(deviceAddress);
            if (device != null) {
                connectToDevice(device);
            }
        }
    }

    private void connectToDevice(BluetoothDevice device) {
        try {
            if (checkPermissions()) {
                Context context = YHBleApplication.getInstance();
                bluetoothGatt = device.connectGatt(context, false, gattCallback);
                connectionState.postValue("正在连接");
                Log.d(TAG, "已发起设备连接");
            }
        } catch (Exception e) {
            Log.e(TAG, "连接设备失败: " + e.getMessage());
            connectionState.postValue("连接失败");
        }
    }

    public void disconnect() {
        if (bluetoothGatt != null) {
            try {
                stopScan();
                bluetoothGatt.disconnect();
                Thread.sleep(500);
                bluetoothGatt.close();
                bluetoothGatt = null;
                connectionState.postValue("已断开");
                isConnected.postValue(false);
                deviceInfo.postValue("未连接");
                Log.d(TAG, "蓝牙连接已断开");
                
                // 清空已发现的设备列表
                foundDevices.postValue(new ArrayList<>());
                
                // 等待一小段时间后重新初始化蓝牙
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    initializeBluetooth();
                }, 1000);
            } catch (Exception e) {
                Log.e(TAG, "断开连接失败: " + e.getMessage());
            }
        }
    }

    public void writeData(byte[] data) {
        if (bluetoothGatt != null) {
            BluetoothGattService service = bluetoothGatt.getService(SERVICE_UUID);
            if (service != null) {
                BluetoothGattCharacteristic characteristic = service.getCharacteristic(WRITE_CHARACTERISTIC_UUID);
                if (characteristic != null) {
                    characteristic.setValue(data);
                    bluetoothGatt.writeCharacteristic(characteristic);
                }
            }
        }
    }

    private boolean checkPermissions() {
        Context context = YHBleApplication.getInstance();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                   ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }

    public void registerViewModel(BaseBleViewModel viewModel) {
        if (!activeViewModels.contains(viewModel)) {
            activeViewModels.add(viewModel);
            Log.d(TAG, "注册ViewModel: " + viewModel.getClass().getSimpleName());
            
            // 同步当前状态
            if (isConnected.getValue() != null && isConnected.getValue()) {
                viewModel.onConnectionStateChange(STATE_CONNECTED);
            } else {
                viewModel.onConnectionStateChange(STATE_DISCONNECTED);
            }
        }
    }

    public void unregisterViewModel(BaseBleViewModel viewModel) {
        activeViewModels.remove(viewModel);
        Log.d(TAG, "注销ViewModel: " + viewModel.getClass().getSimpleName());
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            super.onScanResult(callbackType, result);
            BluetoothDevice device = result.getDevice();
            if (device != null) {
                String deviceName = device.getName();
                // 只处理名称以"YH"开头的设备
                if (deviceName != null && deviceName.startsWith("YH")) {
                    List<BluetoothDevice> currentDevices = foundDevices.getValue();
                    if (currentDevices == null) {
                        currentDevices = new ArrayList<>();
                    }
                    
                    // 检查设备是否已存在
                    boolean deviceExists = false;
                    for (BluetoothDevice existingDevice : currentDevices) {
                        if (existingDevice.getAddress().equals(device.getAddress())) {
                            deviceExists = true;
//                            Log.d(TAG, "设备已存在，跳过: " + device.getAddress());
                            break;
                        }
                    }
                    
                    if (!deviceExists) {
                        List<BluetoothDevice> newDevices = new ArrayList<>(currentDevices);
                        newDevices.add(device);
                        foundDevices.postValue(newDevices);
                        Log.d(TAG, "发现新设备: " + deviceName + " (" + device.getAddress() + ")");
                        
                        // 通知所有活动的 ViewModel
                        for (BaseBleViewModel viewModel : activeViewModels) {
                            viewModel.onDeviceFound(device);
                        }
                    }
                } else {
//                    Log.d(TAG, "忽略非YH设备: " + (deviceName != null ? deviceName : "未知设备") + " (" + device.getAddress() + ")");
                }
            }
        }

        @Override
        public void onScanFailed(int errorCode) {
            super.onScanFailed(errorCode);
            Log.e(TAG, "扫描失败，错误码: " + errorCode);
            scanState.postValue("扫描失败");
        }
    };

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            super.onConnectionStateChange(gatt, status, newState);
            Log.d(TAG, "onConnectionStateChange: status=" + status + ", newState=" + newState);
            
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                connectionState.postValue("已连接");
                isConnected.postValue(true);
                deviceInfo.postValue(gatt.getDevice().getName() + " (" + gatt.getDevice().getAddress() + ")");
                Log.d(TAG, "设备已连接");
                
                // 通知所有活动的ViewModel
                for (BaseBleViewModel viewModel : activeViewModels) {
                    viewModel.onConnectionStateChange(STATE_CONNECTED);
                }
                
                gatt.discoverServices();
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                connectionState.postValue("已断开");
                isConnected.postValue(false);
                deviceInfo.postValue("未连接");
                Log.d(TAG, "设备已断开连接");
                
                // 通知所有活动的ViewModel
                for (BaseBleViewModel viewModel : activeViewModels) {
                    viewModel.onConnectionStateChange(STATE_DISCONNECTED);
                }
            } else if (newState == BluetoothProfile.STATE_CONNECTING) {
                connectionState.postValue("正在连接");
                // 通知所有活动的ViewModel
                for (BaseBleViewModel viewModel : activeViewModels) {
                    viewModel.onConnectionStateChange(STATE_CONNECTING);
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTING) {
                connectionState.postValue("正在断开");
                // 通知所有活动的ViewModel
                for (BaseBleViewModel viewModel : activeViewModels) {
                    viewModel.onConnectionStateChange(STATE_DISCONNECTING);
                }
            }
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            super.onServicesDiscovered(gatt, status);
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "服务发现成功");
                enableNotification(gatt, gatt.getService(SERVICE_UUID).getCharacteristic(NOTIFY_CHARACTERISTIC_UUID));
            }
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic) {
            super.onCharacteristicChanged(gatt, characteristic);
            byte[] data = characteristic.getValue();
            receivedData.postValue(data);
            Log.d(TAG, "收到数据: " + bytesToHexString(data));
            
            // 通知所有活动的ViewModel
            for (BaseBleViewModel viewModel : activeViewModels) {
                viewModel.handleDataReceived(data);
            }
        }
    };

    private void enableNotification(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic) {
        if (characteristic != null) {
            gatt.setCharacteristicNotification(characteristic, true);
            BluetoothGattDescriptor descriptor = characteristic.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG);
            if (descriptor != null) {
                descriptor.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                gatt.writeDescriptor(descriptor);
            }
        }
    }

    private String bytesToHexString(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }

    public String getConnectedDeviceAddress() {
        if (bluetoothGatt != null && bluetoothGatt.getDevice() != null) {
            String address = bluetoothGatt.getDevice().getAddress();
            Log.d(TAG, "当前连接设备地址: " + address);
            return address;
        }
        Log.d(TAG, "没有连接设备");
        return null;
    }
} 