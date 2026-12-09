package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 疫苗接种实体，对应数据表 {@code vaccination}。
 */
@Data
@TableName("vaccination")
public class Vaccination {

    /** 记录ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 宠物ID */
    private Long petId;

    /** 疫苗名称 */
    private String vaccineName;

    /** 接种日期 */
    private LocalDate injectDate;

    /** 下次接种 */
    private LocalDate nextDate;

    /** 接种医生 */
    private String vet;

    /** 备注 */
    private String remark;

    /** 录入时间 */
    private LocalDateTime createTime;

    /** 宠物名（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String petName;

    /** 距下次接种天数（非表字段） */
    @TableField(exist = false)
    private Integer daysLeft;

    /** 提醒状态（非表字段） */
    @TableField(exist = false)
    private String remindStatus;
}
