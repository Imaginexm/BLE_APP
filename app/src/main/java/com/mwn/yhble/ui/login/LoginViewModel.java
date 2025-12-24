package com.mwn.yhble.ui.login;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mwn.yhble.data.model.User;
import com.mwn.yhble.data.repository.LocalDataRepository;
import com.mwn.yhble.utils.SharedPreferencesUtil;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 登录页面的ViewModel
 */
public class LoginViewModel extends AndroidViewModel {
    private static final String TAG = "LoginViewModel";
    
    private final LocalDataRepository repository;
    private final SharedPreferencesUtil sharedPreferencesUtil;
    private final ExecutorService executorService;
    
    private final MutableLiveData<LoginState.State> _loginState = new MutableLiveData<>();
    public final LiveData<LoginState.State> loginState = _loginState;
    
    public LoginViewModel(Application application) {
        super(application);
        this.repository = LocalDataRepository.getInstance(application);
        this.sharedPreferencesUtil = SharedPreferencesUtil.getInstance(application);
        this.executorService = Executors.newSingleThreadExecutor();
    }
    
    /**
     * 执行登录操作
     */
    public void login(String phone, String password) {
        // 输入验证
        if (phone == null || phone.trim().isEmpty()) {
            _loginState.setValue(new LoginState.Error("请输入手机号"));
            return;
        }
        
        if (password == null || password.trim().isEmpty()) {
            _loginState.setValue(new LoginState.Error("请输入密码"));
            return;
        }
        
        // 设置加载状态
        _loginState.setValue(new LoginState.Loading());
        
        // 异步执行登录验证
        executorService.execute(() -> {
            try {
                User user = repository.validateLogin(phone, password);
                
                if (user != null) {
                    // 登录成功，保存用户信息
                    saveUserSession(user);
                    _loginState.postValue(new LoginState.Success(user.getUserId(), user.getNickname()));
                } else {
                    // 登录失败
                    _loginState.postValue(new LoginState.Error("手机号或密码错误"));
                }
            } catch (Exception e) {
                _loginState.postValue(new LoginState.Error("登录过程中发生错误：" + e.getMessage()));
            }
        });
    }
    
    /**
     * 保存用户会话信息
     */
    private void saveUserSession(User user) {
        sharedPreferencesUtil.putString("current_user_id", user.getUserId());
        sharedPreferencesUtil.putString("current_user_name", user.getNickname());
        sharedPreferencesUtil.putString("current_user_phone", user.getPhoneNumber());
        sharedPreferencesUtil.putBoolean("is_logged_in", true);
    }
    
    /**
     * 检查是否已登录
     */
    public boolean isLoggedIn() {
        return sharedPreferencesUtil.getBoolean("is_logged_in", false);
    }
    
    /**
     * 获取当前登录用户信息
     */
    public User getCurrentUser() {
        if (!isLoggedIn()) {
            return null;
        }
        
        String userId = sharedPreferencesUtil.getString("current_user_id", "");
        String userName = sharedPreferencesUtil.getString("current_user_name", "");
        String userPhone = sharedPreferencesUtil.getString("current_user_phone", "");
        
        if (userId.isEmpty()) {
            return null;
        }
        
        User user = new User();
        user.setUserId(userId);
        user.setNickname(userName);
        user.setPhoneNumber(userPhone);
        return user;
    }
    
    /**
     * 退出登录
     */
    public void logout() {
        sharedPreferencesUtil.remove("current_user_id");
        sharedPreferencesUtil.remove("current_user_name");
        sharedPreferencesUtil.remove("current_user_phone");
        sharedPreferencesUtil.putBoolean("is_logged_in", false);
    }
    
    @Override
    protected void onCleared() {
        super.onCleared();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}
