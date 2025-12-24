package com.mwn.yhble.manager;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.os.Handler;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class BleManager {
    private static final String TAG = "BleManager";
    private static final long SCAN_PERIOD = 10000; // 扫描时间10秒

    private BluetoothManager bluetoothManager;
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothLeScanner bluetoothLeScanner;
    private boolean isScanning = false;
    private Handler handler = new Handler();
    private List<BluetoothDevice> foundDevices = new ArrayList<>();
    private BleManagerListener listener;

    public BleManager(Context context) {
        bluetoothManager = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        bluetoothAdapter = bluetoothManager.getAdapter();
        bluetoothLeScanner = bluetoothAdapter.getBluetoothLeScanner();
    }

    public void setListener(BleManagerListener listener) {
        this.listener = listener;
    }

    public void startScan() {
        if (!isScanning) {
            foundDevices.clear();
            isScanning = true;
            handler.postDelayed(() -> stopScan(), SCAN_PERIOD);
            bluetoothLeScanner.startScan(scanCallback);
            if (listener != null) {
                listener.onScanStarted();
            }
        }
    }

    public void stopScan() {
        if (isScanning) {
            isScanning = false;
            bluetoothLeScanner.stopScan(scanCallback);
            if (listener != null) {
                listener.onScanStopped();
            }
        }
    }

    public List<BluetoothDevice> getFoundDevices() {
        return foundDevices;
    }

    private ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            super.onScanResult(callbackType, result);
            BluetoothDevice device = result.getDevice();
            if (device != null && !foundDevices.contains(device)) {
                foundDevices.add(device);
                if (listener != null) {
                    listener.onDeviceFound(device);
                }
            }
        }
    };

    public interface BleManagerListener {
        void onScanStarted();
        void onScanStopped();
        void onDeviceFound(BluetoothDevice device);
    }
} 