-- ============================================================================
--  宠物医院系统 —— 数据库建表脚本（幂等：IF NOT EXISTS）
-- ============================================================================

CREATE TABLE IF NOT EXISTS `sys_user` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username`    VARCHAR(50) NOT NULL COMMENT '登录用户名',
    `password`    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密码',
    `real_name`   VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名',
    `phone`       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    `email`       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `role`        VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色 ADMIN/DOCTOR/USER',
    `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS `pet` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '宠物ID',
    `user_id`     BIGINT      NOT NULL COMMENT '主人用户ID',
    `name`        VARCHAR(50) NOT NULL COMMENT '宠物昵称',
    `species`     VARCHAR(20) NOT NULL DEFAULT 'DOG' COMMENT '物种 DOG/CAT/OTHER',
    `breed`       VARCHAR(50)  DEFAULT NULL COMMENT '品种',
    `gender`      VARCHAR(10)  DEFAULT 'M' COMMENT '性别 M/F',
    `birthday`    DATE         DEFAULT NULL COMMENT '出生日期',
    `weight`      DECIMAL(5,2) DEFAULT NULL COMMENT '体重(kg)',
    `sterilized`  TINYINT     NOT NULL DEFAULT 0 COMMENT '是否绝育 1是 0否',
    `avatar`      VARCHAR(255) DEFAULT NULL COMMENT '头像',
    `remark`      VARCHAR(255) DEFAULT NULL COMMENT '备注/过敏史',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建档时间',
    PRIMARY KEY (`id`),
    KEY `idx_pet_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物档案表';

CREATE TABLE IF NOT EXISTS `doctor` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '医生ID',
    `user_id`     BIGINT       DEFAULT NULL COMMENT '关联登录账号',
    `name`        VARCHAR(50) NOT NULL COMMENT '姓名',
    `title`       VARCHAR(50)  DEFAULT NULL COMMENT '职称',
    `department`  VARCHAR(50) NOT NULL COMMENT '科室',
    `specialty`   VARCHAR(255) DEFAULT NULL COMMENT '擅长领域',
    `intro`       VARCHAR(500) DEFAULT NULL COMMENT '简介',
    `avatar`      VARCHAR(255) DEFAULT NULL COMMENT '头像',
    `visit_fee`   DECIMAL(8,2) NOT NULL DEFAULT 30.00 COMMENT '挂号费',
    `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '1在岗 0停诊',
    PRIMARY KEY (`id`),
    KEY `idx_doc_dept` (`department`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生表';

CREATE TABLE IF NOT EXISTS `doctor_schedule` (
    `id`         BIGINT  NOT NULL AUTO_INCREMENT COMMENT '排班ID',
    `doctor_id`  BIGINT  NOT NULL COMMENT '医生ID',
    `work_date`  DATE    NOT NULL COMMENT '出诊日期',
    `period`     VARCHAR(10) NOT NULL COMMENT '时段 AM上午/PM下午',
    `capacity`   INT     NOT NULL DEFAULT 6 COMMENT '号源总数',
    `booked`     INT     NOT NULL DEFAULT 0 COMMENT '已预约数',
    `status`     TINYINT NOT NULL DEFAULT 1 COMMENT '1可约 0停诊',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_doc_date_period` (`doctor_id`,`work_date`,`period`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生排班表';

CREATE TABLE IF NOT EXISTS `appointment` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '预约ID',
    `order_no`   VARCHAR(32) NOT NULL COMMENT '预约单号',
    `user_id`    BIGINT      NOT NULL COMMENT '客户ID',
    `pet_id`     BIGINT      NOT NULL COMMENT '宠物ID',
    `doctor_id`  BIGINT      NOT NULL COMMENT '医生ID',
    `schedule_id` BIGINT     NOT NULL COMMENT '排班ID',
    `visit_date` DATE        NOT NULL COMMENT '就诊日期',
    `period`     VARCHAR(10) NOT NULL COMMENT '时段',
    `symptom`    VARCHAR(500) DEFAULT NULL COMMENT '症状描述',
    `fee`        DECIMAL(8,2) NOT NULL DEFAULT 0 COMMENT '挂号费',
    `status`     VARCHAR(20) NOT NULL DEFAULT 'BOOKED' COMMENT 'BOOKED待就诊/DONE已完成/CANCELED已取消/NOSHOW爽约',
    `rated`      TINYINT     NOT NULL DEFAULT 0 COMMENT '是否已评价',
    `create_time` DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_ap_user` (`user_id`),
    KEY `idx_ap_doc` (`doctor_id`,`visit_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约挂号表';

CREATE TABLE IF NOT EXISTS `medical_record` (
    `id`              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '病历ID',
    `appointment_id`  BIGINT      NOT NULL COMMENT '预约ID',
    `pet_id`          BIGINT      NOT NULL COMMENT '宠物ID',
    `doctor_id`       BIGINT      NOT NULL COMMENT '接诊医生',
    `chief_complaint` VARCHAR(500) DEFAULT NULL COMMENT '主诉',
    `diagnosis`       VARCHAR(500) DEFAULT NULL COMMENT '诊断结果',
    `treatment`       VARCHAR(1000) DEFAULT NULL COMMENT '处置措施',
    `advice`          VARCHAR(500) DEFAULT NULL COMMENT '医嘱',
    `revisit_date`    DATE        DEFAULT NULL COMMENT '建议复诊日期',
    `medicine_fee`    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '药费',
    `other_fee`       DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '其他费用',
    `total_fee`       DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '合计费用',
    `create_time`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '接诊时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_record_ap` (`appointment_id`),
    KEY `idx_rec_pet` (`pet_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子病历表';

CREATE TABLE IF NOT EXISTS `prescription` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '明细ID',
    `record_id`     BIGINT      NOT NULL COMMENT '病历ID',
    `medicine_id`   BIGINT      NOT NULL COMMENT '药品ID',
    `medicine_name` VARCHAR(100) NOT NULL COMMENT '药品名称快照',
    `quantity`      INT         NOT NULL DEFAULT 1 COMMENT '数量',
    `unit_price`    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '单价',
    `amount`        DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '小计',
    `usage_desc`    VARCHAR(200) DEFAULT NULL COMMENT '用法用量',
    PRIMARY KEY (`id`),
    KEY `idx_pre_record` (`record_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='处方明细表';

CREATE TABLE IF NOT EXISTS `medicine` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '药品ID',
    `name`        VARCHAR(100) NOT NULL COMMENT '药品名称',
    `category`    VARCHAR(50)  DEFAULT NULL COMMENT '分类',
    `spec`        VARCHAR(100) DEFAULT NULL COMMENT '规格',
    `unit`        VARCHAR(20)  DEFAULT '盒' COMMENT '单位',
    `price`       DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '单价',
    `stock`       INT         NOT NULL DEFAULT 0 COMMENT '库存',
    `warn_stock`  INT         NOT NULL DEFAULT 10 COMMENT '库存预警值',
    `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='药品库存表';

CREATE TABLE IF NOT EXISTS `hospitalization` (
    `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '住院ID',
    `pet_id`     BIGINT      NOT NULL COMMENT '宠物ID',
    `doctor_id`  BIGINT      NOT NULL COMMENT '主治医生',
    `ward`       VARCHAR(50) NOT NULL COMMENT '病房号',
    `reason`     VARCHAR(500) DEFAULT NULL COMMENT '入院原因',
    `in_date`    DATE        NOT NULL COMMENT '入院日期',
    `out_date`   DATE         DEFAULT NULL COMMENT '出院日期',
    `daily_fee`  DECIMAL(8,2) NOT NULL DEFAULT 0 COMMENT '每日费用',
    `total_fee`  DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '累计费用',
    `status`     VARCHAR(20) NOT NULL DEFAULT 'IN' COMMENT 'IN在院 OUT已出院',
    `create_time` DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登记时间',
    PRIMARY KEY (`id`),
    KEY `idx_hosp_pet` (`pet_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='住院登记表';

CREATE TABLE IF NOT EXISTS `vaccination` (
    `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    `pet_id`       BIGINT      NOT NULL COMMENT '宠物ID',
    `vaccine_name` VARCHAR(100) NOT NULL COMMENT '疫苗名称',
    `inject_date`  DATE        NOT NULL COMMENT '接种日期',
    `next_date`    DATE         DEFAULT NULL COMMENT '下次接种日期',
    `vet`          VARCHAR(50)  DEFAULT NULL COMMENT '接种医生',
    `remark`       VARCHAR(200) DEFAULT NULL COMMENT '备注',
    `create_time`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '录入时间',
    PRIMARY KEY (`id`),
    KEY `idx_vac_pet` (`pet_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='疫苗接种表';

CREATE TABLE IF NOT EXISTS `review` (
    `id`             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '评价ID',
    `appointment_id` BIGINT      NOT NULL COMMENT '预约ID',
    `doctor_id`      BIGINT      NOT NULL COMMENT '医生ID',
    `user_id`        BIGINT      NOT NULL COMMENT '评价人',
    `rating`         INT         NOT NULL DEFAULT 5 COMMENT '评分1-5',
    `content`        VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
    `create_time`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_review_ap` (`appointment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='服务评价表';

CREATE TABLE IF NOT EXISTS `notice` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '公告ID',
    `title`       VARCHAR(100) NOT NULL COMMENT '标题',
    `content`     VARCHAR(1000) NOT NULL COMMENT '内容',
    `author`      VARCHAR(50)  DEFAULT NULL COMMENT '发布人',
    `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '1发布 0下线',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医院公告表';

CREATE TABLE IF NOT EXISTS clinic_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    recipient BIGINT NOT NULL,
    body VARCHAR(512) NOT NULL,
    link VARCHAR(160) NOT NULL,
    seen BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX inbox (recipient,id),
    INDEX unread (recipient,seen,id)
);
