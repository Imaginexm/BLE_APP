package com.mwn.yhble.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

public class BleDeviceManager {
    private static final String TAG = "BleDeviceManager";
    private static final String PREF_NAME = "ble_device_prefs";
    private static final String KEY_DEVICE_NAME = "device_name";
    private static final String KEY_DEVICE_ADDRESS = "device_address";
    private static final String KEY_DEVICE_SAVED = "device_saved";

    private final SharedPreferences preferences;
    private static BleDeviceManager instance;

    private BleDeviceManager(Context context) {
        preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized BleDeviceManager getInstance(Context context) {
        if (instance == null) {
            instance = new BleDeviceManager(context.getApplicationContext());
        }
        return instance;
    }

    public void saveDeviceInfo(String name, String address) {
        Log.d(TAG, "保存设备信息: " + name + " (" + address + ")");
        preferences.edit()
                .putString(KEY_DEVICE_NAME, name)
                .putString(KEY_DEVICE_ADDRESS, address)
                .putBoolean(KEY_DEVICE_SAVED, true)
                .apply();
    }

    public BleDeviceInfo getSavedDeviceInfo() {
        if (!preferences.getBoolean(KEY_DEVICE_SAVED, false)) {
            return null;
        }
        return new BleDeviceInfo(
                preferences.getString(KEY_DEVICE_NAME, ""),
                preferences.getString(KEY_DEVICE_ADDRESS, "")
        );
    }

    public void clearSavedDeviceInfo() {
        Log.d(TAG, "清除保存的设备信息");
        preferences.edit()
                .remove(KEY_DEVICE_NAME)
                .remove(KEY_DEVICE_ADDRESS)
                .putBoolean(KEY_DEVICE_SAVED, false)
                .apply();
    }

    public boolean hasSavedDevice() {
        return preferences.getBoolean(KEY_DEVICE_SAVED, false);
    }

    public static class BleDeviceInfo {
        public final String name;
        public final String address;

        public BleDeviceInfo(String name, String address) {
            this.name = name;
            this.address = address;
        }
    }
} 