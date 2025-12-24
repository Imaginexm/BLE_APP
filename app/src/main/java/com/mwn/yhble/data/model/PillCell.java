package com.mwn.yhble.data.model;

import java.io.Serializable;

/**
 * 单个药格的数据模型
 * 对应药盒中的一个物理格子，包含状态和时间信息
 */
public class PillCell implements Serializable {
    private int index;              // 0-27 的物理索引
    private String displayTime;     // 显示的时间字符串 (如 "08:30")
    private long planTimestamp;     // 计划服药的毫秒时间戳 (用于比较时间)
    private CellState state;        // 当前格子的状态
    private boolean isNext;         // 是否是"下一顿" (用于特殊UI显示)

    public PillCell() {
        // 默认构造函数，用于JSON反序列化
        this.isNext = false;
    }

    public PillCell(int index, String displayTime, long planTimestamp, CellState state) {
        this.index = index;
        this.displayTime = displayTime;
        this.planTimestamp = planTimestamp;
        this.state = state;
        this.isNext = false;
    }

    public PillCell(int index, String displayTime, long planTimestamp, CellState state, boolean isNext) {
        this.index = index;
        this.displayTime = displayTime;
        this.planTimestamp = planTimestamp;
        this.state = state;
        this.isNext = isNext;
    }

    // Getters and Setters
    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public String getDisplayTime() {
        return displayTime;
    }

    public void setDisplayTime(String displayTime) {
        this.displayTime = displayTime;
    }

    public long getPlanTimestamp() {
        return planTimestamp;
    }

    public void setPlanTimestamp(long planTimestamp) {
        this.planTimestamp = planTimestamp;
    }

    public CellState getState() {
        return state;
    }

    public void setState(CellState state) {
        this.state = state;
    }

    public boolean isNext() {
        return isNext;
    }

    public void setNext(boolean next) {
        isNext = next;
    }

    // 便利方法
    public boolean isEmpty() {
        return state == CellState.EMPTY;
    }

    public boolean isActive() {
        return state == CellState.ACTIVE;
    }

    public boolean isTaken() {
        return state == CellState.TAKEN;
    }

    public boolean isMissed() {
        return state == CellState.MISSED;
    }

    public boolean isUpcoming() {
        return state == CellState.UPCOMING;
    }

    public boolean isIdle() {
        return state == CellState.IDLE;
    }

    @Override
    public String toString() {
        return "PillCell{" +
                "index=" + index +
                ", displayTime='" + displayTime + '\'' +
                ", planTimestamp=" + planTimestamp +
                ", state=" + state +
                ", isNext=" + isNext +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PillCell pillCell = (PillCell) o;
        return index == pillCell.index;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(index);
    }
}
