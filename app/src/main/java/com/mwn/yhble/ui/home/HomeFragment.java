package com.mwn.yhble.ui.home;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import com.mwn.yhble.MainActivity;
import com.mwn.yhble.R;
import com.mwn.yhble.databinding.FragmentHomeBinding;
import com.mwn.yhble.ui.home.adapter.PillBoxPagerAdapter;
import com.mwn.yhble.data.model.PillBox;
import com.mwn.yhble.utils.AlarmScheduler;

// 蓝牙相关导入
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.os.Handler;
import android.os.Looper;
import com.mwn.yhble.utils.MyUtils;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.TimeZone;

// 调试模式相关导入
import com.mwn.yhble.config.DebugConfig;
import com.mwn.yhble.debug.BleDebugLogger;

public class HomeFragment extends Fragment {
    private static final String TAG = "HomeFragment";
    
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private PillBoxPagerAdapter pagerAdapter;
    private MainActivity mainActivity;

    // 蓝牙相关变量
    private boolean isStartCheckBleStatus = false;
    private boolean isReconnecting = false;
    private boolean isBleConnected = false;
    
    // 调试模式相关变量
    private BleDebugLogger debugLogger;
    
    // 权限相关
    private static final int PERMISSION_REQUEST_CODE = 1;
    private static final String[] PERMISSIONS = {
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.POST_NOTIFICATIONS
    };

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof MainActivity) {
            mainActivity = (MainActivity) context;
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        
        // 检查权限
        checkPermissions();
        
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // 获取ViewModel实例
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        
        // 设置MainActivity引用
        if (mainActivity != null && viewModel != null) {
            viewModel.setMainActivity(mainActivity);
        }
        
        setupViewPager();
        setupClickListeners();
        observeViewModel();
        
        // 初始化调试窗口
        setupDebugWindow();
        
        // 连接DotsIndicator到ViewPager2
        binding.dotsIndicator.setViewPager2(binding.viewPagerPillbox);
    }

    private void setupViewPager() {
        pagerAdapter = new PillBoxPagerAdapter(java.util.Collections.emptyList());
        
        // 设置药格点击监听器
        pagerAdapter.setOnCellClickListener((pillBoxId, cellIndex, cell) -> {
            // 标记为已服药
            viewModel.markCellAsTaken(pillBoxId, cellIndex);
            Toast.makeText(requireContext(), "已标记为服药完成", Toast.LENGTH_SHORT).show();
        });
        
        binding.viewPagerPillbox.setAdapter(pagerAdapter);
    }

    private void setupClickListeners() {
        // --- 1. 绑定新药盒 ---
        binding.buttonAddDevice.setOnClickListener(v -> {
            // 确保你在 nav_graph.xml 中定义了这个 action
            // NavController navController = Navigation.findNavController(v);
            // navController.navigate(R.id.action_homeFragment_to_bindDeviceFragment);
            Toast.makeText(requireContext(), "绑定新设备功能待开发", Toast.LENGTH_SHORT).show();
        });

        // --- 2. 设置闹钟时间 ---
        binding.buttonChangeTime.setOnClickListener(v -> {
            // A. 获取当前 ViewPager 正在显示的页码索引
            int currentItemIndex = binding.viewPagerPillbox.getCurrentItem();

            // B. 获取当前的药盒列表数据
            List<PillBox> currentList = viewModel.getPillBoxes().getValue();

            // C. 安全检查：确保列表不为空，且索引有效
            if (currentList != null && !currentList.isEmpty() && currentItemIndex < currentList.size()) {

                // D. 拿到当前屏幕上显示的那个药盒对象
                PillBox currentPillBox = currentList.get(currentItemIndex);

                // E. 只通知 ViewModel 加载数据
                viewModel.loadAlarmTimesFor(currentPillBox.getPillBoxId(), currentPillBox.getNickname());

            } else {
                // 如果当前没有药盒数据
                Toast.makeText(requireContext(), "暂无绑定的药盒", Toast.LENGTH_SHORT).show();
            }
        });

        // --- 3. 消息通知 ---
        binding.buttonNotifications.setOnClickListener(v -> {
            // NotificationBottomSheet 功能待开发
            Toast.makeText(requireContext(), "消息通知功能待开发", Toast.LENGTH_SHORT).show();
        });
    }

    private void observeViewModel() {
        // 1. 观察药盒列表数据
        viewModel.getPillBoxes().observe(getViewLifecycleOwner(), pillBoxList -> {
            if (pillBoxList != null) {
                pagerAdapter.updateData(pillBoxList);
            }
        });

        // 2. 观察连接状态
        viewModel.getConnectionStatus().observe(getViewLifecycleOwner(), statusText -> {
            if (statusText != null) {
                binding.textViewConnectionStatus.setText(statusText);
            }
        });

        // 3. 观察闹钟数据 & 处理保存逻辑
        viewModel.getAlarmTimesData().observe(getViewLifecycleOwner(), alarmData -> {
            if (alarmData != null) {
                String pillBoxName = alarmData.first;
                Map<String, String> timesMap = alarmData.second;
                // 弹出窗口
                showSetTimeDialog(pillBoxName, timesMap);
            }
        });
        
        // 4. 观察蓝牙连接状态
        viewModel.getBleConnected().observe(getViewLifecycleOwner(), isConnected -> {
            Log.d(TAG, "蓝牙连接状态变化: " + isConnected);
            isBleConnected = isConnected;
            if (isConnected) {
                isReconnecting = false;
            } else {
                if (isStartCheckBleStatus && !isReconnecting) {
                    isReconnecting = true;
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (!isBleConnected) {
                            viewModel.setPageActive(true);
                        }
                    }, 3000);
                }
            }
        });
        
        // 5. 观察接收到的蓝牙数据
        viewModel.getReceivedData().observe(getViewLifecycleOwner(), data -> {
            if (data != null) {
                Log.d(TAG, "收到数据: " + MyUtils.bytesToHexString(data));
                
                if (DebugConfig.DEBUG_MODE && debugLogger != null) {
                    debugLogger.addLog("RECV", data);
                    updateDebugWindow();
                }
            }
        });
        
        // 6. 观察发送的蓝牙数据
        viewModel.getSendData().observe(getViewLifecycleOwner(), data -> {
            if (data != null) {
                Log.d(TAG, "发送数据: " + MyUtils.bytesToHexString(data));

                if (DebugConfig.DEBUG_MODE && debugLogger != null) {
                    debugLogger.addLog("SEND", data);

                    // 如果是闹钟命令，解析时间并追加可读时间到调试窗口
                    try {
                        if (data.length >= 8 && data[2] == (byte) 0x30) { // CMD_ALARM_CLOCK
                            // 按协议：packet[3]=enable, packet[4..7]=timestamp(4 bytes big-endian)
                            long ts = ((data[4] & 0xFFL) << 24) | ((data[5] & 0xFFL) << 16) | ((data[6] & 0xFFL) << 8) | (data[7] & 0xFFL);
                            Date date = new Date(ts * 1000L);
                            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                            String local = sdf.format(date);
                            sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                            String utc = sdf.format(date);

                            String info = String.format("Alarm time -> ts=%d UTC=%s Local=%s", ts, utc, local);
                            debugLogger.addLog("SEND-TIME", info);
                        }
                    } catch (Exception e) {
                        Log.w(TAG, "解析闹钟时间失败", e);
                    }

                    updateDebugWindow();
                }
            }
        });
        
        // 7. 观察蓝牙ACK响应
        viewModel.getBleAck().observe(getViewLifecycleOwner(), ack -> {
            Log.d(TAG, "收到ACK: " + ack);
            // 可以在这里处理特殊的ACK响应，如显示提示信息等
            if ("receive_event".equals(ack)) {
                Toast.makeText(requireContext(), "检测到取药事件", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * 显示设置时间弹窗的方法，包含保存逻辑
     */
    private void showSetTimeDialog(String pillBoxName, Map<String, String> timesMap) {
        SetTimeBottomSheet sheet = new SetTimeBottomSheet(
            pillBoxName,
            timesMap,
            newTimes -> {
                // === 用户点击"保存"后的回调 ===

                // 1. 我们需要知道当前是在给哪个药盒保存设置
                // 再次获取当前 ViewPager 显示的 Item
                int currentItemIndex = binding.viewPagerPillbox.getCurrentItem();
                List<PillBox> currentList = viewModel.getPillBoxes().getValue();

                if (currentList != null && !currentList.isEmpty() && currentItemIndex < currentList.size()) {
                    PillBox currentPillBox = currentList.get(currentItemIndex);

                    // 2. 真正调用 ViewModel 去保存数据！
                    // 这里会将数据写入 SharedPreferences
                    viewModel.saveAlarmTimes(currentPillBox.getPillBoxId(), newTimes);
                    checkAlarmPermissionAndSave(currentPillBox.getPillBoxId(), newTimes);
                }
            }
        );
        sheet.show(getParentFragmentManager(), "SetTime");
    }

    // 检查并请求精确闹钟权限 (Android 12+)
    private void checkAlarmPermissionAndSave(String pillBoxId, Map<String, String> newTimes) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            android.app.AlarmManager alarmManager = requireContext().getSystemService(android.app.AlarmManager.class);
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                // 如果没有权限，跳转到系统设置页面让用户开启
                Toast.makeText(requireContext(), "请允许设置闹钟权限以接收服药提醒", Toast.LENGTH_LONG).show();
                Intent intent = new Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + requireContext().getPackageName())
                );
                startActivity(intent);
                return; // 暂停保存，等用户开完权限回来再说
            }
        }

        // 如果有权限（或者系统版本低不需要权限），直接保存
        viewModel.saveAlarmTimes(pillBoxId, newTimes);
        Toast.makeText(requireContext(), "设置已保存", Toast.LENGTH_SHORT).show();
    }

    // ========== 蓝牙相关方法 ==========

    /**
     * 初始化调试窗口
     * 根据 DebugConfig.DEBUG_MODE 决定是否显示调试窗口
     */
    private void setupDebugWindow() {
        if (DebugConfig.DEBUG_MODE) {
            // 显示调试窗口
            binding.debugWindowContainer.setVisibility(View.VISIBLE);
            debugLogger = new BleDebugLogger();
            Log.d(TAG, "调试模式已启用");
        } else {
            // 隐藏调试窗口
            binding.debugWindowContainer.setVisibility(View.GONE);
            Log.d(TAG, "调试模式已关闭");
        }
    }

    /**
     * 更新调试窗口的日志显示
     * 自动滚动到最新日志
     */
    private void updateDebugWindow() {
        if (!DebugConfig.DEBUG_MODE || debugLogger == null) {
            return;
        }

        binding.debugLogText.setText(debugLogger.getFormattedLog());
        
        // 自动滚动到底部（最新的日志）
        binding.debugScrollView.post(() -> {
            binding.debugScrollView.fullScroll(ScrollView.FOCUS_DOWN);
        });
    }

    private void checkPermissions() {
        List<String> permissionsNeeded = new ArrayList<>();
        for (String permission : PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(requireContext(), permission)
                    != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(permission);
            }
        }

        if (!permissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(requireActivity(),
                    permissionsNeeded.toArray(new String[0]),
                    PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (!allGranted) {
                Toast.makeText(requireContext(), "需要所有权限才能正常运行", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.i(TAG, "onResume");
        
        // 先确保页面处于非活动状态
        viewModel.setPageActive(false);
        
        // 等待一小段时间，确保之前的连接已经完全断开
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            viewModel.setPageActive(true);
        }, 1000);
        
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            isStartCheckBleStatus = true;
        }, 1000);
    }

    @Override
    public void onPause() {
        super.onPause();
        Log.i(TAG, "onPause");
        isStartCheckBleStatus = false;
        viewModel.setPageActive(false);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        Log.i(TAG, "onDestroyView");
        isStartCheckBleStatus = false;
        viewModel.setPageActive(false);
        binding = null;
    }
}
