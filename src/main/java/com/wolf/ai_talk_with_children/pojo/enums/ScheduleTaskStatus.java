package com.wolf.ai_talk_with_children.pojo.enums;

import lombok.Getter;

/**
 * 任务状态枚举
 * 任务状态(未启动,运行中,已暂停,已停止)
 */
@Getter
public enum ScheduleTaskStatus {
    
    /**
     * 未启动
     */
    NOT_STARTED(1, "NOT_STARTED", "未启动"),
    
    /**
     * 运行中
     */
    RUNNING(2, "RUNNING", "运行中"),
    /**
     * 执行中
     */
    EXECUTING(3, "EXECUTING", "执行中");
    
//    /**
//     * 已暂停
//     */
//    PAUSED(3, "PAUSED", "已暂停"),
//
//    /**
//     * 已停止
//     */
//    STOPPED(4, "STOPPED", "已停止");

    private final Integer code;
    private final String value;
    private final String description;

    ScheduleTaskStatus(Integer code, String value, String description) {
        this.code = code;
        this.value = value;
        this.description = description;
    }

    /**
     * 根据代码获取枚举值
     * @param code 代码
     * @return 对应的枚举值，如果不存在则返回null
     */
    public static ScheduleTaskStatus getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (ScheduleTaskStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 根据代码获取枚举值，如果不存在则抛出异常
     * @param code 代码
     * @return 对应的枚举值
     * @throws IllegalArgumentException 如果代码不存在
     */
    public static ScheduleTaskStatus getByCodeOrThrow(Integer code) {
        ScheduleTaskStatus status = getByCode(code);
        if (status == null) {
            throw new IllegalArgumentException("Unknown TaskStatus code: " + code);
        }
        return status;
    }

    /**
     * 根据英文名称获取枚举值
     * @param englishName 英文名称
     * @return 对应的枚举值，如果不存在则返回null
     */
    public static ScheduleTaskStatus getByValue(String englishName) {
        if (englishName == null) {
            return null;
        }
        for (ScheduleTaskStatus status : values()) {
            if (status.value.equals(englishName)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 根据英文名称获取枚举值，如果不存在则抛出异常
     * @param englishName 英文名称
     * @return 对应的枚举值
     * @throws IllegalArgumentException 如果英文名称不存在
     */
    public static ScheduleTaskStatus getByEnglishNameOrThrow(String englishName) {
        ScheduleTaskStatus status = getByValue(englishName);
        if (status == null) {
            throw new IllegalArgumentException("Unknown TaskStatus english name: " + englishName);
        }
        return status;
    }

    @Override
    public String toString() {
        return "TaskStatusEnum{" +
                "code='" + code + '\'' +
                ", englishName='" + value + '\'' +
                ", description='" + description + '\'' +
                '}';
    }
}
