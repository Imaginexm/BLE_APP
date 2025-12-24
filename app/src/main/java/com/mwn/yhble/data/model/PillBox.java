package com.mwn.yhble.data.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 药盒数据模型
 * 包含药盒基本信息和所有药格
 */
public class PillBox implements Serializable {
    private String pillBoxId;
    private String ownerUserId;
    private String nickname;
    private int batteryLevel;       // 0-100
    private boolean isConnected;
    private List<PillCell> cells;   // 一个药盒包含多个药格 (通常是28个)
    private int daysRemaining;      // 剩余天数

    public PillBox() {
        // 默认构造函数，用于JSON反序列化
        this.cells = new ArrayList<>();
        this.batteryLevel = 0;
        this.isConnected = false;
        this.daysRemaining = 0;
    }

    public PillBox(String pillBoxId, String ownerUserId, String nickname) {
        this.pillBoxId = pillBoxId;
        this.ownerUserId = ownerUserId;
        this.nickname = nickname;
        this.cells = new ArrayList<>();
        this.batteryLevel = 100; // 默认满电
        this.isConnected = false;
        this.daysRemaining = 7; // 默认7天
    }

    public PillBox(String pillBoxId, String ownerUserId, String nickname, 
                   int batteryLevel, boolean isConnected, List<PillCell> cells, int daysRemaining) {
        this.pillBoxId = pillBoxId;
        this.ownerUserId = ownerUserId;
        this.nickname = nickname;
        this.batteryLevel = batteryLevel;
        this.isConnected = isConnected;
        this.cells = cells != null ? new ArrayList<>(cells) : new ArrayList<>();
        this.daysRemaining = daysRemaining;
    }

    // Getters and Setters
    public String getPillBoxId() {
        return pillBoxId;
    }

    public void setPillBoxId(String pillBoxId) {
        this.pillBoxId = pillBoxId;
    }

    public String getOwnerUserId() {
        return ownerUserId;
    }

    public void setOwnerUserId(String ownerUserId) {
        this.ownerUserId = ownerUserId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public int getBatteryLevel() {
        return batteryLevel;
    }

    public void setBatteryLevel(int batteryLevel) {
        this.batteryLevel = Math.max(0, Math.min(100, batteryLevel)); // 限制范围0-100
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void setConnected(boolean connected) {
        isConnected = connected;
    }

    public List<PillCell> getCells() {
        return cells;
    }

    public void setCells(List<PillCell> cells) {
        this.cells = cells != null ? new ArrayList<>(cells) : new ArrayList<>();
    }

    public int getDaysRemaining() {
        return daysRemaining;
    }

    public void setDaysRemaining(int daysRemaining) {
        this.daysRemaining = Math.max(0, daysRemaining); // 不能为负数
    }

    // 便利方法
    public void addCell(PillCell cell) {
        if (cells == null) {
            cells = new ArrayList<>();
        }
        cells.add(cell);
    }

    public PillCell getCellByIndex(int index) {
        if (cells != null) {
            for (PillCell cell : cells) {
                if (cell.getIndex() == index) {
                    return cell;
                }
            }
        }
        return null;
    }

    public boolean isBatteryLow() {
        return batteryLevel < 20;
    }

    public boolean isBatteryCritical() {
        return batteryLevel < 10;
    }

    public int getTotalCellCount() {
        return cells != null ? cells.size() : 0;
    }

    public int getActiveCellCount() {
        if (cells == null) return 0;
        int count = 0;
        for (PillCell cell : cells) {
            if (cell.isActive()) {
                count++;
            }
        }
        return count;
    }

    public int getTakenCellCount() {
        if (cells == null) return 0;
        int count = 0;
        for (PillCell cell : cells) {
            if (cell.isTaken()) {
                count++;
            }
        }
        return count;
    }

    public int getMissedCellCount() {
        if (cells == null) return 0;
        int count = 0;
        for (PillCell cell : cells) {
            if (cell.isMissed()) {
                count++;
            }
        }
        return count;
    }

    @Override
    public String toString() {
        return "PillBox{" +
                "pillBoxId='" + pillBoxId + '\'' +
                ", ownerUserId='" + ownerUserId + '\'' +
                ", nickname='" + nickname + '\'' +
                ", batteryLevel=" + batteryLevel +
                ", isConnected=" + isConnected +
                ", cellCount=" + getTotalCellCount() +
                ", daysRemaining=" + daysRemaining +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PillBox pillBox = (PillBox) o;
        return pillBoxId != null && pillBoxId.equals(pillBox.pillBoxId);
    }

    @Override
    public int hashCode() {
        return pillBoxId != null ? pillBoxId.hashCode() : 0;
    }
}
