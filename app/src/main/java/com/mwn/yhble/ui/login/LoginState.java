package com.mwn.yhble.ui.login;

/**
 * 登录状态枚举
 * 用于表示登录过程中的各种状态
 */
public class LoginState {
    
    // 基础状态类
    public static abstract class State {}
    
    // 加载中状态
    public static class Loading extends State {}
    
    // 成功状态
    public static class Success extends State {
        public final String userId;
        public final String userName;
        
        public Success(String userId, String userName) {
            this.userId = userId;
            this.userName = userName;
        }
    }
    
    // 错误状态
    public static class Error extends State {
        public final String message;
        
        public Error(String message) {
            this.message = message;
        }
    }
}
