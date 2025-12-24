package com.mwn.yhble;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.mwn.yhble.databinding.ActivityMainBinding;
import com.mwn.yhble.manager.GlobalBleManager;
import com.mwn.yhble.ui.base.BaseBleViewModel;
import com.mwn.yhble.utils.PermissionHelper;
import com.mwn.yhble.utils.SharedPreferencesUtil;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private ActivityMainBinding binding;
    private GlobalBleManager bleManager;
    private boolean hasPerformedInitialNavigation = false;
    private BaseBleViewModel activeViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 隐藏ActionBar
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }


        // 检查并请求权限
        if (!PermissionHelper.checkAndRequestPermissions(this)) {
            Toast.makeText(this, "需要权限才能使用BLE功能", Toast.LENGTH_LONG).show();
        }

        // 初始化全局BLE管理器
        bleManager = GlobalBleManager.getInstance(this);
        
        // 添加数据测试按钮 (临时)
        addDataTestButton();

        // 延迟初始化Navigation组件，确保NavHostFragment已完全加载
        binding.getRoot().post(() -> initNavigation());
    }
    
    /**
     * 初始化导航组件
     */
    private void initNavigation() {
        try {
            AppBarConfiguration appBarConfiguration = new AppBarConfiguration.Builder(
                    R.id.navigation_home, R.id.navigation_cfgnet, R.id.navigation_login)
                    .build();
            NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
            
            // 手动设置底部导航的点击监听器
            binding.navView.setOnItemSelectedListener(item -> {
                int itemId = item.getItemId();
                Log.d(TAG, "底部导航被点击: " + getResources().getResourceEntryName(itemId));
                
                // 使用popUpTo来确保正确的导航行为
                NavOptions navOptions = new NavOptions.Builder()
                        .setPopUpTo(navController.getGraph().getStartDestinationId(), false)
                        .setLaunchSingleTop(true)
                        .build();
                
                try {
                    navController.navigate(itemId, null, navOptions);
                    return true;
                } catch (Exception e) {
                    Log.e(TAG, "导航失败: " + e.getMessage(), e);
                    return false;
                }
            });
            
            // 添加导航监听器用于调试和同步底部导航状态
            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                String destName = getResources().getResourceEntryName(destination.getId());
                Log.d(TAG, "导航到: " + destination.getLabel() + " (ID: " + destination.getId() + ", Name: " + destName + ")");
                // 同步底部导航的选中状态
                if (binding.navView.getMenu().findItem(destination.getId()) != null) {
                    binding.navView.getMenu().findItem(destination.getId()).setChecked(true);
                }
            });
            
            // 检查登录状态
            checkLoginStatusAndNavigate(navController);
            
            // 处理通知跳转
            handleNotificationNavigation();
            
            Log.d(TAG, "Navigation初始化成功");
        } catch (Exception e) {
            Log.e(TAG, "Navigation初始化失败: " + e.getMessage(), e);
        }
    }

    // 移除了菜单相关代码，因为不再使用ActionBar

    private void handleNotificationNavigation() {
        try {
            Intent intent = getIntent();
            if (intent != null && "home".equals(intent.getStringExtra("navigateTo"))) {
                // 临时导航到设备页面
                NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
                navController.navigate(R.id.navigation_devices);
            }
        } catch (Exception e) {
            Log.e("MainActivity", "通知导航失败: " + e.getMessage(), e);
        }
    }

    // 设置当前活动的ViewModel
    public void setActiveViewModel(BaseBleViewModel viewModel) {
        if (activeViewModel != null) {
            // 注销之前的ViewModel
            bleManager.unregisterViewModel(activeViewModel);
        }
        activeViewModel = viewModel;
        if (viewModel != null) {
            // 注册新的ViewModel
            bleManager.registerViewModel(viewModel);
        }
    }

    // 获取当前活动的ViewModel
    public BaseBleViewModel getActiveViewModel() {
        return activeViewModel;
    }

    // 提供BLE操作接口给Fragment使用
    public void startScan() {
        bleManager.startScan();
    }

    public void stopScan() {
        bleManager.stopScan();
    }

    public void connectToDevice(String deviceAddress) {
        bleManager.connectToDevice(deviceAddress);
    }

    public void disconnect() {
        bleManager.disconnect();
    }

    public void writeData(byte[] data) {
        bleManager.writeData(data);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PermissionHelper.PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (!allGranted) {
                Toast.makeText(this, "部分权限被拒绝，可能影响BLE功能使用", Toast.LENGTH_LONG).show();
            }
        }
    }

    /**
     * 添加数据测试按钮 (临时测试用)
     */
    /**
     * 检查登录状态并导航到正确的页面
     */
    private void checkLoginStatusAndNavigate(NavController navController) {
        // 防止重复执行，只在应用首次启动时执行
        if (hasPerformedInitialNavigation) {
            Log.d(TAG, "已执行过初始导航，跳过");
            return;
        }
        
        // 初始化SharedPreferencesUtil
        SharedPreferencesUtil.init(this);
        
        // 检查是否已登录 (这里可以检查保存的用户信息)
        String currentUserId = SharedPreferencesUtil.loadString("current_user_id", null);
        
        // 只在首次启动时检查登录状态，不强制跳转以免干扰底部导航
        int currentDestination = navController.getCurrentDestination().getId();
        Log.d(TAG, "当前目标: " + currentDestination + ", 登录用户: " + currentUserId);
        
        // 只有当前在启动目标页面时才进行初始导航
        if (currentDestination == R.id.navigation_login) {
            if (currentUserId != null && !currentUserId.isEmpty()) {
                // 已登录，导航到Home页面
                Log.d(TAG, "用户已登录，跳转到首页");
                navController.navigate(R.id.navigation_home);
            } else {
                // 未登录，保持在登录页面
                Log.d(TAG, "用户未登录，保持在登录页");
            }
        }
        
        // 标记已执行过初始导航
        hasPerformedInitialNavigation = true;
    }

    private void addDataTestButton() {
        // 创建测试按钮
        android.widget.Button testButton = new android.widget.Button(this);
        testButton.setText("测试数据层");
        testButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, DataTestActivity.class);
            startActivity(intent);
        });
        
        // 添加到布局 (这里简化处理，实际应该添加到合适的位置)
        // 由于当前布局比较复杂，建议通过菜单或其他方式触发
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 注意：不要在这里释放全局BLE管理器，因为其他页面可能还在使用
    }

    public String getConnectedDeviceAddress() {
        if (bleManager != null) {
            return bleManager.getConnectedDeviceAddress();
        }
        return null;
    }
}