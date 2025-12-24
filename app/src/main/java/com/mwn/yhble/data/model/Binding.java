package com.mwn.yhble.data.model;

import java.io.Serializable;

/**
 * 绑定关系数据模型
 * 对应 bindings.csv 文件
 * 用于记录"谁(watcher)"关注了"哪个药盒(watched)"
 */
public class Binding implements Serializable {
    private String bindingId;        // 绑定关系的唯一ID
    private String watcherUserId;    // 关注者（例如子女）的ID
    private String watchedPillBoxId; // 被关注的药盒ID

    public Binding() {
        // 默认构造函数，用于JSON反序列化
    }

    public Binding(String bindingId, String watcherUserId, String watchedPillBoxId) {
        this.bindingId = bindingId;
        this.watcherUserId = watcherUserId;
        this.watchedPillBoxId = watchedPillBoxId;
    }

    // Getters and Setters
    public String getBindingId() {
        return bindingId;
    }

    public void setBindingId(String bindingId) {
        this.bindingId = bindingId;
    }

    public String getWatcherUserId() {
        return watcherUserId;
    }

    public void setWatcherUserId(String watcherUserId) {
        this.watcherUserId = watcherUserId;
    }

    public String getWatchedPillBoxId() {
        return watchedPillBoxId;
    }

    public void setWatchedPillBoxId(String watchedPillBoxId) {
        this.watchedPillBoxId = watchedPillBoxId;
    }

    @Override
    public String toString() {
        return "Binding{" +
                "bindingId='" + bindingId + '\'' +
                ", watcherUserId='" + watcherUserId + '\'' +
                ", watchedPillBoxId='" + watchedPillBoxId + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Binding binding = (Binding) o;
        return bindingId != null && bindingId.equals(binding.bindingId);
    }

    @Override
    public int hashCode() {
        return bindingId != null ? bindingId.hashCode() : 0;
    }
}
