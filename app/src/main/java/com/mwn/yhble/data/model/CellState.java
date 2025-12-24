package com.mwn.yhble.data.model;

/**
 * 药格的状态枚举
 */
public enum CellState {
    EMPTY,    // 空格子 (灰色/不可点) - 无服药时间配置的格子 或 已服药完成的格子
    IDLE,     // 闲置 (未到时间，且不是下一顿) - 只显示药品图标
    UPCOMING, // 预告 (未到时间，但是下一顿) - 显示时间 + 勾选框
    ACTIVE,   // 提醒中 (到了时间，30分钟内) - 高亮 + 时间 + 勾选框
    MISSED,   // 漏服 (超时未服) - 显示时间 + 红叉
    TAKEN     // 已服 - 显示时间 + 对勾 (保留用于兼容性，实际不再使用)
}
