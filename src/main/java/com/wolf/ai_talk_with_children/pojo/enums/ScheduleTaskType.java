package com.wolf.ai_talk_with_children.pojo.enums;

import lombok.Getter;

@Getter
public enum ScheduleTaskType {
    /**
     * 定时任务类型枚举类
     */
    SYSTEM(0, " system", "系统模式"),
    CRON_SCHEDULE(1, "cron_schedule", "定时模式"),
    COUNTDOWN(2, "countdown", "倒计时模式");
//    IMMEDIATE(3, "immediate", "立即执行"),
//    MANUAL(4, "manual", "手动执行");
    
    private final int number;
    private final String value;
    private final String name;

    ScheduleTaskType(int number, String value, String name) {
        this.number = number;
        this.value = value;
        this.name = name;
    }
    /**
     * 根据数字获取枚举值
     * @param number 数字
     * @return 对应的枚举值，如果不存在则返回null
     */
    public static ScheduleTaskType getByNumber(int number) {
        for (ScheduleTaskType type : values()) {
            if (type.number == number) {
                return type;
            }
        }
        return null;
    }

    /**
     * 根据代码获取枚举值
     * @param code 代码
     * @return 对应的枚举值，如果不存在则返回null
     */
    public static ScheduleTaskType getByCode(String code) {
        if (code == null) {
            return null;
        }
        for (ScheduleTaskType type : values()) {
            if (type.value.equals(code)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 根据数字获取枚举值，如果不存在则抛出异常
     * @param number 数字
     * @return 对应的枚举值
     * @throws IllegalArgumentException 如果数字不存在
     */
    public static ScheduleTaskType getByNumberOrThrow(int number) {
        ScheduleTaskType type = getByNumber(number);
        if (type == null) {
            throw new IllegalArgumentException("Unknown TaskExecutionType number: " + number);
        }
        return type;
    }

    /**
     * 根据代码获取枚举值，如果不存在则抛出异常
     * @param code 代码
     * @return 对应的枚举值
     * @throws IllegalArgumentException 如果代码不存在
     */
    public static ScheduleTaskType getByCodeOrThrow(String code) {
        ScheduleTaskType type = getByCode(code);
        if (type == null) {
            throw new IllegalArgumentException("Unknown TaskExecutionType code: " + code);
        }
        return type;
    }

    /**
     * 根据数字获取代码
     * @param number 数字
     * @return 对应的代码，如果不存在则返回null
     */
    public static String getCodeByNumber(int number) {
        ScheduleTaskType type = getByNumber(number);
        return type != null ? type.getValue() : null;
    }

    /**
     * 根据数字获取代码，如果不存在则抛出异常
     * @param number 数字
     * @return 对应的代码
     * @throws IllegalArgumentException 如果数字不存在
     */
    public static String getCodeByNumberOrThrow(int number) {
        ScheduleTaskType type = getByNumberOrThrow(number);
        return type.getValue();
    }


    @Override
    public String toString() {
        return "TaskExecutionType{" +
                "number=" + number +
                ", code='" + value + '\'' +
                ", name='" + name + '\'' +
                '}';
    }
}
