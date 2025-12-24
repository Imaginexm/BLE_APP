package com.mwn.yhble.data.model;

import java.io.Serializable;

/**
 * 用户数据模型
 * 对应用户表，记录用户基本信息
 */
public class User implements Serializable {
    private String userId;
    private String phoneNumber;
    private String password;
    private String nickname;

    public User() {
        // 默认构造函数，用于JSON反序列化
    }

    public User(String userId, String phoneNumber, String password, String nickname) {
        this.userId = userId;
        this.phoneNumber = phoneNumber;
        this.password = password;
        this.nickname = nickname;
    }

    // Getters and Setters
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    @Override
    public String toString() {
        return "User{" +
                "userId='" + userId + '\'' +
                ", phoneNumber='" + phoneNumber + '\'' +
                ", nickname='" + nickname + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return userId != null && userId.equals(user.userId);
    }

    @Override
    public int hashCode() {
        return userId != null ? userId.hashCode() : 0;
    }
}
