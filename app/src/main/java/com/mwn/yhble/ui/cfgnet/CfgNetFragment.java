package com.mwn.yhble.ui.cfgnet;

import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.mwn.yhble.MainActivity;
import com.mwn.yhble.databinding.FragmentCfgNetBinding;
import com.mwn.yhble.utils.BleDeviceManager;
import com.mwn.yhble.utils.PermissionHelper;

import java.util.ArrayList;
import java.util.List;

public class CfgNetFragment extends Fragment {
    private static final String TAG = "CfgNetFragment";
    private FragmentCfgNetBinding binding;
    private CfgNetViewModel viewModel;
    private AlertDialog scanDialog;
    private final List<BluetoothDevice> foundDevices = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private static final int REQUEST_ENABLE_BT = 1;
    private static final int PERMISSION_REQUEST_CODE = 2;

    private Boolean isBleConnected = false;
    private boolean isStartConfigNet = false;

    String wifiName = null;
    String wifiPassword = null;

    private MainActivity mainActivity;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof MainActivity) {
            mainActivity = (MainActivity) context;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(CfgNetViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCfgNetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupObservers();
        setupClickListeners();

        // 检查并请求权限
        if (!PermissionHelper.checkAndRequestPermissions(requireActivity())) {
            return;
        }

        // 检查蓝牙是否开启
        BluetoothManager bluetoothManager = (BluetoothManager) requireActivity().getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter bluetoothAdapter = bluetoothManager.getAdapter();
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled()) {
            Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT);
            return;
        }

        // 在View创建完成后设置MainActivity
        if (mainActivity != null && viewModel != null) {
            viewModel.setMainActivity(mainActivity);
        }
    }

    private void setupObservers() {
        viewModel.getBleConnected().observe(getViewLifecycleOwner(), isConnected -> {
            Log.d(TAG, "蓝牙连接状态变化: " + isConnected);
            isBleConnected = isConnected;
            if(isBleConnected && isStartConfigNet) {
                binding.tvCfgStatus.setText("开始配网....");
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    viewModel.readCmdDeviceNo();
                },1000);

            }

        });

        viewModel.getDeviceNo().observe(getViewLifecycleOwner(), no -> {
            binding.textDeviceNo.setText("设备编号" + no);
            if(wifiName != null && wifiPassword != null) {
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    binding.tvCfgStatus.setText("写WIFI SSID");
                    viewModel.writeCmdApSSID(wifiName);
                }, 500);
            }
        });

        /**
         * 配置网络指令流程,应答方式发送-应答
         */
        viewModel.getBleAck().observe(getViewLifecycleOwner(), ack -> {
            switch (ack) {
                case "write_ssid_ack:ok":
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        binding.tvCfgStatus.setText("写WIFI PWD");
                        viewModel.writeCmdApPWD(wifiPassword);
                    }, 500);
                    break;
                case "write_pwd_ack:ok":
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        binding.tvCfgStatus.setText("写RTC时间");
                        viewModel.writeCmdRTC();
                    }, 500);
                    break;
                case "write_rtc_ack:ok":
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        binding.tvCfgStatus.setText("写配置生效");
                        viewModel.writeCmdSmartConfigConnect();
                    }, 500);
                    break;
                case "write_cfg_ack:ok":
                    binding.tvCfgStatus.setText("配网成功");
                    break;
            }
        });
        // 观察蓝牙连接状态
        viewModel.getStatus().observe(getViewLifecycleOwner(), status -> {
            Log.d(TAG, "蓝牙状态变化: " + status);
            binding.textStatus.setText(status);
        });

        // 观察设备信息
//        viewModel.getDeviceInfo().observe(getViewLifecycleOwner(), deviceInfo -> {
//            Log.d(TAG, "设备信息变化: " + deviceInfo);
//            binding.textDeviceInfo.setText(deviceInfo);
//        });

        // 观察错误信息
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Log.e(TAG, "发生错误: " + error);
                Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show();
            }
        });

        // 观察WiFi名称
        viewModel.getWifiName().observe(getViewLifecycleOwner(), wifiName -> {
            binding.textWifiName.setText(wifiName);
        });

        // 观察设备列表更新
        viewModel.getFoundDevices().observe(getViewLifecycleOwner(), devices -> {
            Log.d(TAG, "发现设备数量: " + (devices != null ? devices.size() : 0));
            if (devices != null) {
                foundDevices.clear();
                foundDevices.addAll(devices);
                
                List<String> deviceNames = new ArrayList<>();
                for (BluetoothDevice device : devices) {
                    String name = device.getName();
                    String address = device.getAddress();
                    String displayName = name != null ? name + " (" + address + ")" : "未知设备 (" + address + ")";
                    deviceNames.add(displayName);
                    Log.d(TAG, "显示设备: " + displayName);
                }
                
                if (adapter != null) {
                    adapter.clear();
                    adapter.addAll(deviceNames);
                    adapter.notifyDataSetChanged();
                }
            }
        });
        
        // 观察设备连接状态
//        viewModel.getConnectionState().observe(getViewLifecycleOwner(), state -> {
//            Log.d(TAG, "连接状态变化: " + state);
//            if (state == BluetoothLeService.STATE_CONNECTED) {
//                // 连接成功，关闭扫描对话框
//                if (scanDialog != null && scanDialog.isShowing()) {
//                    scanDialog.dismiss();
//                }
//                // 显示连接成功提示
//                Toast.makeText(requireContext(), "设备连接成功", Toast.LENGTH_SHORT).show();
//            } else if (state == BluetoothLeService.STATE_DISCONNECTED) {
//                // 断开连接，显示提示
//                Toast.makeText(requireContext(), "设备已断开连接", Toast.LENGTH_SHORT).show();
//            }
//        });
    }

    private void setupClickListeners() {
        binding.btnStartCfg.setOnClickListener(v -> {
            // 验证WIFI信息
            wifiName = binding.textWifiName.getText().toString();
            wifiPassword = binding.editWifiPassword.getText().toString();

            if (TextUtils.isEmpty(wifiName) || "未获取到WIFI名称".equals(wifiName) || "WIFI未开启".equals(wifiName) || "未连接到WIFI".equals(wifiName)) {
                Toast.makeText(requireContext(), "请确保已连接到WIFI", Toast.LENGTH_SHORT).show();
                wifiName = null;
                wifiPassword = null;
                return;
            }

            if (TextUtils.isEmpty(wifiPassword)) {
                Toast.makeText(requireContext(), "请输入WIFI密码", Toast.LENGTH_SHORT).show();
                wifiName = null;
                wifiPassword = null;
                return;
            }

            if (wifiPassword.length() < 8) {
                Toast.makeText(requireContext(), "WIFI密码长度不能少于8位", Toast.LENGTH_SHORT).show();
                wifiName = null;
                wifiPassword = null;
                return;
            }

            try {
                // 确保蓝牙已断开
                viewModel.ensureDisconnected();

                // 显示蓝牙扫描对话框
                startCfgNet(wifiPassword);
            } catch (Exception e) {
                Toast.makeText(requireContext(), "WIFI信息转换失败", Toast.LENGTH_SHORT).show();
                Log.e("CfgNetFragment", "WIFI信息转换失败: " + e.getMessage());
            }
        });
    }

    private void showDeviceScanDialog() {
        Log.d(TAG, "显示设备扫描对话框");
        // 清空已发现的设备列表
        foundDevices.clear();
        if (adapter != null) {
            adapter.clear();
            adapter.notifyDataSetChanged();
        }
        
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("选择BLE设备");

        ListView listView = new ListView(requireContext());
        adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1);
        listView.setAdapter(adapter);

        builder.setView(listView);
        builder.setNegativeButton("取消", (dialog, which) -> {
            Log.d(TAG, "取消扫描");
            viewModel.stopScan();
            // 重置配网状态
            isStartConfigNet = false;
            dialog.dismiss();
        });

        scanDialog = builder.create();
        // 设置点击对话框外部可取消
        scanDialog.setCanceledOnTouchOutside(true);
        // 设置对话框取消监听
        scanDialog.setOnCancelListener(dialog -> {
            Log.d(TAG, "对话框被取消");
            viewModel.stopScan();
            // 重置配网状态
            isStartConfigNet = false;
        });

        listView.setOnItemClickListener((parent, view, position, id) -> {
            BluetoothDevice device = foundDevices.get(position);
            Log.d(TAG, "选择设备: " + device.getName() + " (" + device.getAddress() + ")");
            saveAndConnectDevice(device);
            scanDialog.dismiss();
        });

        // 显示对话框前先开始扫描
        Log.d(TAG, "开始扫描设备");
        viewModel.startScan();
        scanDialog.show();
    }

    public void startCfgNet(String password) {
        if (isStartConfigNet) {
            Log.w(TAG, "配网已在进行中");
            return;
        }

        Log.d(TAG, "开始配网流程");
        isStartConfigNet = true;
        
        // 确保之前的扫描已停止
        viewModel.stopScan();
        
        // 等待一小段时间后开始新的扫描
        // 显示扫描对话框
        new Handler(Looper.getMainLooper()).postDelayed(this::showDeviceScanDialog, 500);
    }

    private void saveAndConnectDevice(BluetoothDevice device) {
        // 保存设备信息
        BleDeviceManager.getInstance(requireContext()).saveDeviceInfo(
                device.getName(),
                device.getAddress()
        );

        // 连接设备
        viewModel.connectToDevice(device.getAddress());
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.i(TAG, "onResume");
        
        // 先确保页面处于非活动状态
        viewModel.setPageActive(false);
        
        // 等待一小段时间，确保之前的连接已经完全断开
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // 设置页面为活动状态，这将触发自动连接
            viewModel.setPageActive(true);
        }, 1000); // 等待1秒，确保蓝牙完全断开
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.i(TAG, "onPause");
        // 在页面暂停时断开蓝牙连接并停用页面
        viewModel.setPageActive(false);
        // 重置配网状态
        isStartConfigNet = false;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (scanDialog != null && scanDialog.isShowing()) {
            scanDialog.dismiss();
        }
        Log.i(TAG, "onDestroyView");
        // 确保蓝牙连接已断开并停用页面
        viewModel.setPageActive(false);
        // 重置配网状态
        isStartConfigNet = false;
        binding = null;
    }
}