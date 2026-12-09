package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 医生排班实体，对应数据表 {@code doctor_schedule}。
 */
@Data
@TableName("doctor_schedule")
public class DoctorSchedule {

    /** 排班ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 医生ID */
    private Long doctorId;

    /** 出诊日期 */
    private LocalDate workDate;

    /** 时段 */
    private String period;

    /** 号源 */
    private Integer capacity;

    /** 已约 */
    private Integer booked;

    /** 状态 */
    private Integer status;

    /** 医生姓名（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String doctorName;

    /** 科室（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String department;
}
