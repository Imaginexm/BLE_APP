package com.mwn.yhble.data.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 处方数据模型
 * 包含处方基本信息、药品列表和提醒时间
 */
public class Prescription implements Serializable {
    private String prescriptionId;
    private String boundPillBoxId;
    private String name;
    private String effectiveDateStart;
    private String effectiveDateEnd;
    private boolean isActive;
    private String dataFileName;        // 存储对应的CSV文件名
    private List<Medication> medications;   // 药品列表
    private Map<String, String> reminderTimes; // 提醒时间映射

    public Prescription() {
        // 默认构造函数，用于JSON反序列化
        this.medications = new ArrayList<>();
        this.reminderTimes = new HashMap<>();
        this.isActive = true;
    }

    public Prescription(String prescriptionId, String boundPillBoxId, String name, 
                       String effectiveDateStart, String effectiveDateEnd) {
        this.prescriptionId = prescriptionId;
        this.boundPillBoxId = boundPillBoxId;
        this.name = name;
        this.effectiveDateStart = effectiveDateStart;
        this.effectiveDateEnd = effectiveDateEnd;
        this.isActive = true;
        this.medications = new ArrayList<>();
        this.reminderTimes = new HashMap<>();
    }

    public Prescription(String prescriptionId, String boundPillBoxId, String name,
                       String effectiveDateStart, String effectiveDateEnd, boolean isActive,
                       String dataFileName, List<Medication> medications, Map<String, String> reminderTimes) {
        this.prescriptionId = prescriptionId;
        this.boundPillBoxId = boundPillBoxId;
        this.name = name;
        this.effectiveDateStart = effectiveDateStart;
        this.effectiveDateEnd = effectiveDateEnd;
        this.isActive = isActive;
        this.dataFileName = dataFileName;
        this.medications = medications != null ? new ArrayList<>(medications) : new ArrayList<>();
        this.reminderTimes = reminderTimes != null ? new HashMap<>(reminderTimes) : new HashMap<>();
    }

    // Getters and Setters
    public String getPrescriptionId() {
        return prescriptionId;
    }

    public void setPrescriptionId(String prescriptionId) {
        this.prescriptionId = prescriptionId;
    }

    public String getBoundPillBoxId() {
        return boundPillBoxId;
    }

    public void setBoundPillBoxId(String boundPillBoxId) {
        this.boundPillBoxId = boundPillBoxId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEffectiveDateStart() {
        return effectiveDateStart;
    }

    public void setEffectiveDateStart(String effectiveDateStart) {
        this.effectiveDateStart = effectiveDateStart;
    }

    public String getEffectiveDateEnd() {
        return effectiveDateEnd;
    }

    public void setEffectiveDateEnd(String effectiveDateEnd) {
        this.effectiveDateEnd = effectiveDateEnd;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public String getDataFileName() {
        return dataFileName;
    }

    public void setDataFileName(String dataFileName) {
        this.dataFileName = dataFileName;
    }

    public List<Medication> getMedications() {
        return medications;
    }

    public void setMedications(List<Medication> medications) {
        this.medications = medications != null ? new ArrayList<>(medications) : new ArrayList<>();
    }

    public Map<String, String> getReminderTimes() {
        return reminderTimes;
    }

    public void setReminderTimes(Map<String, String> reminderTimes) {
        this.reminderTimes = reminderTimes != null ? new HashMap<>(reminderTimes) : new HashMap<>();
    }

    // 便利方法
    public void addMedication(Medication medication) {
        if (medications == null) {
            medications = new ArrayList<>();
        }
        medications.add(medication);
    }

    public void removeMedication(String medicationId) {
        if (medications != null) {
            medications.removeIf(med -> med.getMedicationId().equals(medicationId));
        }
    }

    public Medication getMedicationById(String medicationId) {
        if (medications != null) {
            for (Medication medication : medications) {
                if (medication.getMedicationId().equals(medicationId)) {
                    return medication;
                }
            }
        }
        return null;
    }

    public void addReminderTime(String timeSlot, String time) {
        if (reminderTimes == null) {
            reminderTimes = new HashMap<>();
        }
        reminderTimes.put(timeSlot, time);
    }

    public String getReminderTime(String timeSlot) {
        return reminderTimes != null ? reminderTimes.get(timeSlot) : null;
    }

    public int getMedicationCount() {
        return medications != null ? medications.size() : 0;
    }

    public int getReminderTimeCount() {
        return reminderTimes != null ? reminderTimes.size() : 0;
    }

    // 检查处方是否在有效期内
    public boolean isInEffectivePeriod() {
        // 这里可以添加日期比较逻辑
        return isActive;
    }

    @Override
    public String toString() {
        return "Prescription{" +
                "prescriptionId='" + prescriptionId + '\'' +
                ", boundPillBoxId='" + boundPillBoxId + '\'' +
                ", name='" + name + '\'' +
                ", effectiveDateStart='" + effectiveDateStart + '\'' +
                ", effectiveDateEnd='" + effectiveDateEnd + '\'' +
                ", isActive=" + isActive +
                ", dataFileName='" + dataFileName + '\'' +
                ", medicationCount=" + getMedicationCount() +
                ", reminderTimeCount=" + getReminderTimeCount() +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Prescription that = (Prescription) o;
        return prescriptionId != null && prescriptionId.equals(that.prescriptionId);
    }

    @Override
    public int hashCode() {
        return prescriptionId != null ? prescriptionId.hashCode() : 0;
    }
}
