package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 宠物档案实体，对应数据表 {@code pet}。
 */
@Data
@TableName("pet")
public class Pet {

    /** 宠物ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 主人ID */
    private Long userId;

    /** 昵称 */
    private String name;

    /** 物种 */
    private String species;

    /** 品种 */
    private String breed;

    /** 性别 */
    private String gender;

    /** 出生日期 */
    private LocalDate birthday;

    /** 体重 */
    private BigDecimal weight;

    /** 是否绝育 */
    private Integer sterilized;

    /** 头像 */
    private String avatar;

    /** 备注 */
    private String remark;

    /** 建档时间 */
    private LocalDateTime createTime;

    /** 主人姓名（非表字段，仅用于页面展示） */
    @TableField(exist = false)
    private String ownerName;
}
