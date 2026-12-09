package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 药品实体，对应数据表 {@code medicine}。
 */
@Data
@TableName("medicine")
public class Medicine {

    /** 药品ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 名称 */
    private String name;

    /** 分类 */
    private String category;

    /** 规格 */
    private String spec;

    /** 单位 */
    private String unit;

    /** 单价 */
    private BigDecimal price;

    /** 库存 */
    private Integer stock;

    /** 预警值 */
    private Integer warnStock;

    /** 状态 */
    private Integer status;

    /** 入库时间 */
    private LocalDateTime createTime;
}
