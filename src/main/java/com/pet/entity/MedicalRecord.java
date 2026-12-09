package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 电子病历实体，对应数据表 {@code medical_record}。
 */
@Data
@TableName("medical_record")
public class MedicalRecord {

    /** 病历ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 预约ID */
    private Long appointmentId;

    /** 宠物ID */
    private Long petId;

    /** 医生ID */
    private Long doctorId;

    /** 主诉 */
    private String chiefComplaint;

    /** 诊断 */
    private String diagnosis;

    /** 处置 */
    private String treatment;

    /** 医嘱 */
    private String advice;

    /** 复诊日期 */
    private LocalDate revisitDate;

    /** 药费 */
    private BigDecimal medicineFee;

    /** 其他费用 */
    private BigDecimal otherFee;

    /** 合计 */
    private BigDecimal totalFee;

    /** 接诊时间 */
    private LocalDateTime createTime;

    /** 宠物名（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String petName;

    /** 医生（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String doctorName;

    /** 处方明细（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private java.util.List<Prescription> items;
}
