package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 医生实体，对应数据表 {@code doctor}。
 */
@Data
@TableName("doctor")
public class Doctor {

    /** 医生ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联账号 */
    private Long userId;

    /** 姓名 */
    private String name;

    /** 职称 */
    private String title;

    /** 科室 */
    private String department;

    /** 擅长 */
    private String specialty;

    /** 简介 */
    private String intro;

    /** 头像 */
    private String avatar;

    /** 挂号费 */
    private BigDecimal visitFee;

    /** 状态 */
    private Integer status;

    /** 平均评分（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private Double ratingAvg;

    /** 评价数（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private Integer reviewCount;
}
