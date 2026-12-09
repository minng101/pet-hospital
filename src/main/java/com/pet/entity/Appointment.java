package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 预约挂号实体，对应数据表 {@code appointment}。
 */
@Data
@TableName("appointment")
public class Appointment {

    /** 预约ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 单号 */
    private String orderNo;

    /** 客户ID */
    private Long userId;

    /** 宠物ID */
    private Long petId;

    /** 医生ID */
    private Long doctorId;

    /** 排班ID */
    private Long scheduleId;

    /** 就诊日期 */
    private LocalDate visitDate;

    /** 时段 */
    private String period;

    /** 症状 */
    private String symptom;

    /** 挂号费 */
    private BigDecimal fee;

    /** 状态 */
    private String status;

    /** 是否已评价 */
    private Integer rated;

    /** 下单时间 */
    private LocalDateTime createTime;

    /** 宠物名（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String petName;

    /** 医生（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String doctorName;

    /** 科室（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String department;

    /** 客户（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String userName;

    /** 病历ID（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private Long recordId;
}
