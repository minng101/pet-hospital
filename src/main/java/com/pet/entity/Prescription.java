package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 处方明细实体，对应数据表 {@code prescription}。
 */
@Data
@TableName("prescription")
public class Prescription {

    /** 明细ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 病历ID */
    private Long recordId;

    /** 药品ID */
    private Long medicineId;

    /** 药品名称 */
    private String medicineName;

    /** 数量 */
    private Integer quantity;

    /** 单价 */
    private BigDecimal unitPrice;

    /** 小计 */
    private BigDecimal amount;

    /** 用法用量 */
    private String usageDesc;
}
