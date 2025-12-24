package com.mwn.yhble.data.model;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

/**
 * 摆药步骤数据模型
 * 用于指导用户按步骤摆放药品到正确的格子中
 */
public class PlacementStep implements Serializable {
    private int stepIndex;              // 当前步骤序号 (1, 2, 3...)
    private int totalSteps;             // 总步骤数 (等于药品种类数)
    private Medication medication;      // 当前要摆放的药品对象
    private Set<Integer> targetCells;   // 需要点亮的格子索引集合 (0-27)
    private String quantityDescription; // 提示文字，例如 "每次 2 粒"

    public PlacementStep() {
        // 默认构造函数，用于JSON反序列化
        this.targetCells = new HashSet<>();
    }

    public PlacementStep(int stepIndex, int totalSteps, Medication medication, 
                        Set<Integer> targetCells, String quantityDescription) {
        this.stepIndex = stepIndex;
        this.totalSteps = totalSteps;
        this.medication = medication;
        this.targetCells = targetCells != null ? new HashSet<>(targetCells) : new HashSet<>();
        this.quantityDescription = quantityDescription;
    }

    // Getters and Setters
    public int getStepIndex() {
        return stepIndex;
    }

    public void setStepIndex(int stepIndex) {
        this.stepIndex = stepIndex;
    }

    public int getTotalSteps() {
        return totalSteps;
    }

    public void setTotalSteps(int totalSteps) {
        this.totalSteps = totalSteps;
    }

    public Medication getMedication() {
        return medication;
    }

    public void setMedication(Medication medication) {
        this.medication = medication;
    }

    public Set<Integer> getTargetCells() {
        return targetCells;
    }

    public void setTargetCells(Set<Integer> targetCells) {
        this.targetCells = targetCells != null ? new HashSet<>(targetCells) : new HashSet<>();
    }

    public String getQuantityDescription() {
        return quantityDescription;
    }

    public void setQuantityDescription(String quantityDescription) {
        this.quantityDescription = quantityDescription;
    }

    // 便利方法
    public void addTargetCell(int cellIndex) {
        if (targetCells == null) {
            targetCells = new HashSet<>();
        }
        targetCells.add(cellIndex);
    }

    public void removeTargetCell(int cellIndex) {
        if (targetCells != null) {
            targetCells.remove(cellIndex);
        }
    }

    public boolean containsTargetCell(int cellIndex) {
        return targetCells != null && targetCells.contains(cellIndex);
    }

    public int getTargetCellCount() {
        return targetCells != null ? targetCells.size() : 0;
    }

    public boolean isFirstStep() {
        return stepIndex == 1;
    }

    public boolean isLastStep() {
        return stepIndex == totalSteps;
    }

    public String getStepTitle() {
        return String.format("步骤 %d/%d", stepIndex, totalSteps);
    }

    public String getStepDescription() {
        if (medication != null) {
            return String.format("请放入 %s", medication.getMedName());
        }
        return "请按提示放入药品";
    }

    public String getFullDescription() {
        StringBuilder sb = new StringBuilder();
        sb.append(getStepTitle()).append("\n");
        sb.append(getStepDescription()).append("\n");
        if (quantityDescription != null && !quantityDescription.isEmpty()) {
            sb.append(quantityDescription);
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return "PlacementStep{" +
                "stepIndex=" + stepIndex +
                ", totalSteps=" + totalSteps +
                ", medication=" + (medication != null ? medication.getMedName() : "null") +
                ", targetCellCount=" + getTargetCellCount() +
                ", quantityDescription='" + quantityDescription + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PlacementStep that = (PlacementStep) o;
        return stepIndex == that.stepIndex && totalSteps == that.totalSteps;
    }

    @Override
    public int hashCode() {
        return stepIndex * 31 + totalSteps;
    }
}
