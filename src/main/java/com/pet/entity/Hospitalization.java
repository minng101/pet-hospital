package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 住院登记实体，对应数据表 {@code hospitalization}。
 */
@Data
@TableName("hospitalization")
public class Hospitalization {

    /** 住院ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 宠物ID */
    private Long petId;

    /** 医生ID */
    private Long doctorId;

    /** 病房 */
    private String ward;

    /** 入院原因 */
    private String reason;

    /** 入院日期 */
    private LocalDate inDate;

    /** 出院日期 */
    private LocalDate outDate;

    /** 每日费用 */
    private BigDecimal dailyFee;

    /** 累计费用 */
    private BigDecimal totalFee;

    /** 状态 */
    private String status;

    /** 登记时间 */
    private LocalDateTime createTime;

    /** 宠物名（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String petName;

    /** 医生（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String doctorName;

    /** 住院天数（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private Integer days;
}
