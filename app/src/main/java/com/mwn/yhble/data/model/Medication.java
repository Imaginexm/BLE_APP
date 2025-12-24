package com.mwn.yhble.data.model;

import androidx.annotation.DrawableRes;
import java.io.Serializable;

/**
 * 药品数据模型
 * 包含药品基本信息和用药说明
 */
public class Medication implements Serializable {
    private String medicationId;
    private String medName;
    private int dosePerTime;        // 每次剂量 (例如: 2)
    private int timesPerDay;        // 每日次数 (例如: 2)
    private String mealRelation;    // 与餐关系 (例如: "饭后")
    private String displayInstruction;  // 显示说明
    @DrawableRes
    private int iconResId;          // 图标资源ID
    private int dailyDose;          // 每日总剂量

    public Medication() {
        // 默认构造函数，用于JSON反序列化
    }

    public Medication(String medicationId, String medName, int dosePerTime, int timesPerDay, 
                     String mealRelation, String displayInstruction, int iconResId, int dailyDose) {
        this.medicationId = medicationId;
        this.medName = medName;
        this.dosePerTime = dosePerTime;
        this.timesPerDay = timesPerDay;
        this.mealRelation = mealRelation;
        this.displayInstruction = displayInstruction;
        this.iconResId = iconResId;
        this.dailyDose = dailyDose;
    }

    // Getters and Setters
    public String getMedicationId() {
        return medicationId;
    }

    public void setMedicationId(String medicationId) {
        this.medicationId = medicationId;
    }

    public String getMedName() {
        return medName;
    }

    public void setMedName(String medName) {
        this.medName = medName;
    }

    public int getDosePerTime() {
        return dosePerTime;
    }

    public void setDosePerTime(int dosePerTime) {
        this.dosePerTime = dosePerTime;
    }

    public int getTimesPerDay() {
        return timesPerDay;
    }

    public void setTimesPerDay(int timesPerDay) {
        this.timesPerDay = timesPerDay;
    }

    public String getMealRelation() {
        return mealRelation;
    }

    public void setMealRelation(String mealRelation) {
        this.mealRelation = mealRelation;
    }

    public String getDisplayInstruction() {
        return displayInstruction;
    }

    public void setDisplayInstruction(String displayInstruction) {
        this.displayInstruction = displayInstruction;
    }

    public int getIconResId() {
        return iconResId;
    }

    public void setIconResId(int iconResId) {
        this.iconResId = iconResId;
    }

    public int getDailyDose() {
        return dailyDose;
    }

    public void setDailyDose(int dailyDose) {
        this.dailyDose = dailyDose;
    }

    // 便利方法
    public String getFormattedInstruction() {
        return String.format("每次%d粒，每日%d次，%s", dosePerTime, timesPerDay, mealRelation);
    }

    @Override
    public String toString() {
        return "Medication{" +
                "medicationId='" + medicationId + '\'' +
                ", medName='" + medName + '\'' +
                ", dosePerTime=" + dosePerTime +
                ", timesPerDay=" + timesPerDay +
                ", mealRelation='" + mealRelation + '\'' +
                ", displayInstruction='" + displayInstruction + '\'' +
                ", iconResId=" + iconResId +
                ", dailyDose=" + dailyDose +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Medication that = (Medication) o;
        return medicationId != null && medicationId.equals(that.medicationId);
    }

    @Override
    public int hashCode() {
        return medicationId != null ? medicationId.hashCode() : 0;
    }
}
