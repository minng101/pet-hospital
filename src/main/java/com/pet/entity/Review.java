package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 服务评价实体，对应数据表 {@code review}。
 */
@Data
@TableName("review")
public class Review {

    /** 评价ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 预约ID */
    private Long appointmentId;

    /** 医生ID */
    private Long doctorId;

    /** 评价人 */
    private Long userId;

    /** 评分 */
    private Integer rating;

    /** 内容 */
    private String content;

    /** 评价时间 */
    private LocalDateTime createTime;

    /** 用户（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String userName;

    /** 医生（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String doctorName;
}
