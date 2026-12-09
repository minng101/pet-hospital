package com.pet.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 公告实体，对应数据表 {@code notice}。
 */
@Data
@TableName("notice")
public class Notice {

    /** 公告ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 发布人 */
    private String author;

    /** 状态 */
    private Integer status;

    /** 发布时间 */
    private LocalDateTime createTime;
}
