package com.mwn.yhble.model;

import java.io.Serializable;
import java.util.Calendar;
import java.util.Date;

public class MedicinePackage implements Serializable {
    private int index; // 药包序号 (1-30)
    private String packageId; // 6位随机ID
    private Date takeTime; // 服药时间
    private String elderName = "王小花"; // 老人名称
    private String medicineInfo = "感冒药x1"; // 药物信息
//    private boolean taken; // 是否已服用

    public enum Status{
        NOT_TAKEN,     // 未取药
        TAKEN,         // 已取药
        MISSED,        // 错过取药
    }

    private Status status = Status.NOT_TAKEN;

    public MedicinePackage(int index) {
        this.index = index;
        this.packageId = generateRandomId();
        this.takeTime = calculateTakeTime(index);
    }

    private String generateRandomId() {
        return String.format("%06d", (int)(Math.random() * 1000000));
    }

    private Date calculateTakeTime(int index) {
        Calendar cal = Calendar.getInstance();
        cal.set(2025, Calendar.JULY, 28, 0, 0, 0); // 起始日期 2025-07-28

        // 计算天数偏移 (每4个药包为一天)
        int daysOffset = (index - 1) / 4;
        int timeSlot = (index - 1) % 4;

        cal.add(Calendar.DAY_OF_YEAR, daysOffset);

        // 设置具体时间
        switch (timeSlot) {
            case 0: cal.set(Calendar.HOUR_OF_DAY, 7); break;  // 7:00
            case 1: cal.set(Calendar.HOUR_OF_DAY, 12); break; // 12:00
            case 2: cal.set(Calendar.HOUR_OF_DAY, 18); break; // 18:00
            case 3: cal.set(Calendar.HOUR_OF_DAY, 22); break; // 22:00
        }

        return cal.getTime();
    }

    // Getters and Setters
    public int getIndex() { return index; }
    public String getPackageId() { return packageId; }
    public Date getTakeTime() { return takeTime; }
    public String getElderName() { return elderName; }
    public String getMedicineInfo() { return medicineInfo; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}