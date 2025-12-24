package com.mwn.yhble.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.text.TextUtils;
import android.util.Log;

public class WifiHelper {
    private static final String TAG = "WifiHelper";
    private final android.net.wifi.WifiManager wifiManager;
    private final Context context;
    private WifiStateListener listener;

    public static class WifiStateReceiver extends BroadcastReceiver {
        private final WifiHelper wifiHelper;

        public WifiStateReceiver(WifiHelper wifiHelper) {
            this.wifiHelper = wifiHelper;
        }

        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (WifiManager.WIFI_STATE_CHANGED_ACTION.equals(action)) {
                int wifiState = intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE, WifiManager.WIFI_STATE_UNKNOWN);
                if (wifiState == WifiManager.WIFI_STATE_ENABLED) {
                    // WIFI已开启
                    if (wifiHelper.listener != null) {
                        wifiHelper.listener.onWifiStateChanged(true);
                    }
                } else if (wifiState == WifiManager.WIFI_STATE_DISABLED) {
                    // WIFI已关闭
                    if (wifiHelper.listener != null) {
                        wifiHelper.listener.onWifiStateChanged(false);
                    }
                }
            } else if (WifiManager.NETWORK_STATE_CHANGED_ACTION.equals(action)) {
                NetworkInfo networkInfo = intent.getParcelableExtra(WifiManager.EXTRA_NETWORK_INFO);
                if (networkInfo != null && networkInfo.isConnected()) {
                    // WIFI已连接
                    if (wifiHelper.listener != null) {
                        wifiHelper.listener.onWifiConnected(wifiHelper.getCurrentWifiName());
                    }
                } else {
                    // WIFI已断开
                    if (wifiHelper.listener != null) {
                        wifiHelper.listener.onWifiDisconnected();
                    }
                }
            }
        }
    }

    private final WifiStateReceiver wifiReceiver;

    public WifiHelper(Context context) {
        this.context = context.getApplicationContext();
        wifiManager = (android.net.wifi.WifiManager) this.context.getSystemService(Context.WIFI_SERVICE);
        wifiReceiver = new WifiStateReceiver(this);
        registerWifiReceiver();
    }

    private void registerWifiReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        filter.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        context.registerReceiver(wifiReceiver, filter);
    }

    public void unregisterWifiReceiver() {
        try {
            context.unregisterReceiver(wifiReceiver);
        } catch (Exception e) {
            Log.e(TAG, "注销广播接收器失败: " + e.getMessage());
        }
    }

    public void setWifiStateListener(WifiStateListener listener) {
        this.listener = listener;
    }

    public String getCurrentWifiName() {
        if (wifiManager == null) {
            return "WIFI未开启";
        }

        if (!wifiManager.isWifiEnabled()) {
            return "WIFI未开启";
        }

        WifiInfo wifiInfo = wifiManager.getConnectionInfo();
        if (wifiInfo == null) {
            return "未连接到WIFI";
        }

        String ssid = wifiInfo.getSSID();
        if (TextUtils.isEmpty(ssid)) {
            return "未连接到WIFI";
        }

        // 移除SSID中的引号
        if (ssid.startsWith("\"") && ssid.endsWith("\"")) {
            ssid = ssid.substring(1, ssid.length() - 1);
        }

        return ssid;
    }

    public interface WifiStateListener {
        void onWifiStateChanged(boolean enabled);
        void onWifiConnected(String ssid);
        void onWifiDisconnected();
    }
} 