package com.wolf.ai_talk_with_children.pojo.enums;

/**
 * 任务执行模式枚举
 */
public enum TaskExecutionMode {
    /**
     * 立刻执行模式 - AI自主决策执行
     */
    immediately("immediately", "全托管模式"),

    /**
     * 计时执行模式 - 需要用户确认每步操作
     */
    schedule("schedule", "交互式模式");

    private final String code;
    private final String description;

    TaskExecutionMode(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * 根据代码获取枚举值
     */
    public static TaskExecutionMode fromCode(String code) {
        for (TaskExecutionMode mode : TaskExecutionMode.values()) {
            if (mode.code.equals(code)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("未知的执行模式代码: " + code);
    }
}
