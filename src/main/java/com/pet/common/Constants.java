package com.pet.common;

import java.util.List;

/**
 * 业务常量：科室、状态字典等集中定义，避免页面与代码各写一份。
 */
public final class Constants {

    private Constants() {
    }

    public static final List<String> DEPARTMENTS = List.of(
            "全科与预防保健", "内科", "外科", "急诊与重症", "皮肤科", "牙科", "影像科", "中兽医");

    public static final String AP_BOOKED = "BOOKED";
    public static final String AP_DONE = "DONE";
    public static final String AP_CANCELED = "CANCELED";
    public static final String AP_NOSHOW = "NOSHOW";

    /** 状态码 → 中文标签 */
    public static String apLabel(String status) {
        return switch (status == null ? "" : status) {
            case AP_BOOKED -> "待就诊";
            case AP_DONE -> "已完成";
            case AP_CANCELED -> "已取消";
            case AP_NOSHOW -> "爽约";
            default -> status;
        };
    }

    public static String periodLabel(String period) {
        return "PM".equals(period) ? "下午" : "上午";
    }

    public static String speciesLabel(String species) {
        return switch (species == null ? "" : species) {
            case "DOG" -> "犬";
            case "CAT" -> "猫";
            default -> "异宠";
        };
    }
}
