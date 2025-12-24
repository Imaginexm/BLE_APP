package com.mwn.yhble.ui.login;

import android.os.Bundle;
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
import androidx.navigation.fragment.NavHostFragment;

import com.mwn.yhble.MainActivity;
import com.mwn.yhble.R;
import com.mwn.yhble.databinding.FragmentLoginBinding;

/**
 * 用户登录界面
 */
public class LoginFragment extends Fragment {
    private static final String TAG = "LoginFragment";
    
    private FragmentLoginBinding binding;
    private LoginViewModel viewModel;
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 初始化ViewModel
        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);
        
        // 检查是否已经登录，如果已登录则直接跳转
        if (viewModel.isLoggedIn()) {
            navigateToConnectDevice();
            return;
        }
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        // 隐藏底部导航栏
        hideBottomNavigation();
        
        setupClickListeners();
        observeViewModel();
    }
    
    /**
     * 设置点击事件
     */
    private void setupClickListeners() {
        binding.buttonLogin.setOnClickListener(v -> {
            String phone = binding.etPhone.getText().toString().trim();
            String password = binding.etPassword.getText().toString().trim();
            viewModel.login(phone, password);
        });
    }
    
    /**
     * 观察ViewModel的状态变化
     */
    private void observeViewModel() {
        viewModel.loginState.observe(getViewLifecycleOwner(), state -> {
            if (state instanceof LoginState.Loading) {
                handleLoadingState();
            } else if (state instanceof LoginState.Success) {
                handleSuccessState((LoginState.Success) state);
            } else if (state instanceof LoginState.Error) {
                handleErrorState((LoginState.Error) state);
            }
        });
    }
    
    /**
     * 处理加载状态
     */
    private void handleLoadingState() {
        binding.buttonLogin.setEnabled(false);
        binding.buttonLogin.setText("登录中...");
        Log.d(TAG, "用户正在登录...");
    }
    
    /**
     * 处理登录成功状态
     */
    private void handleSuccessState(LoginState.Success successState) {
        binding.buttonLogin.setEnabled(true);
        binding.buttonLogin.setText("登录");
        
        Log.d(TAG, "登录成功: " + successState.userName + " (ID: " + successState.userId + ")");
        Toast.makeText(requireContext(), "欢迎，" + successState.userName + "！", Toast.LENGTH_SHORT).show();
        
        // 显示底部导航栏
        showBottomNavigation();
        
        // 跳转到设备连接页面
        navigateToConnectDevice();
    }
    
    /**
     * 处理登录错误状态
     */
    private void handleErrorState(LoginState.Error errorState) {
        binding.buttonLogin.setEnabled(true);
        binding.buttonLogin.setText("登录");
        
        Log.e(TAG, "登录失败: " + errorState.message);
        Toast.makeText(requireContext(), errorState.message, Toast.LENGTH_SHORT).show();
    }
    
    /**
     * 跳转到主页
     */
    private void navigateToConnectDevice() {
        try {
            // 导航到Home页面
            NavController navController = Navigation.findNavController(requireView());
            navController.navigate(R.id.navigation_home);
            Log.d(TAG, "登录成功，跳转到首页");
        } catch (Exception e) {
            Log.e(TAG, "导航失败: " + e.getMessage(), e);
            Toast.makeText(requireContext(), "页面跳转失败", Toast.LENGTH_SHORT).show();
        }
    }
    
    /**
     * 隐藏底部导航栏
     */
    private void hideBottomNavigation() {
        if (getActivity() instanceof MainActivity) {
            MainActivity activity = (MainActivity) getActivity();
            activity.findViewById(R.id.nav_view).setVisibility(android.view.View.GONE);
        }
    }
    
    /**
     * 显示底部导航栏
     */
    private void showBottomNavigation() {
        if (getActivity() instanceof MainActivity) {
            MainActivity activity = (MainActivity) getActivity();
            activity.findViewById(R.id.nav_view).setVisibility(android.view.View.VISIBLE);
        }
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
