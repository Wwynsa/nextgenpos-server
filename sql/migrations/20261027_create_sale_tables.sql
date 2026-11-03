-- =============================================================
-- 处理销售 MVP：在已有 nextgenpos 库上非破坏性新增销售相关表
-- 不会删除或重建 category/product，也不会修改业务数据
-- 用法：mysql -uroot -p nextgenpos < sql/migrations/20261027_create_sale_tables.sql
-- =============================================================

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `sale`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `sale_no`      VARCHAR(32)     NOT NULL COMMENT '业务单号，全局唯一',
    `total_amount` DECIMAL(10, 2)  NOT NULL COMMENT '销售总金额（元）',
    `status`       VARCHAR(16)     NOT NULL DEFAULT 'PAID' COMMENT '销售状态，支付成功即 PAID',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sale_sale_no` (`sale_no`),
    KEY `idx_sale_created_at` (`created_at`),
    CONSTRAINT `chk_sale_total_amount` CHECK (`total_amount` >= 0),
    CONSTRAINT `chk_sale_status` CHECK (`status` IN ('PAID'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='销售单';

CREATE TABLE IF NOT EXISTS `sale_item`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `sale_id`      BIGINT UNSIGNED NOT NULL COMMENT '销售单 ID',
    `product_id`   BIGINT UNSIGNED NOT NULL COMMENT '商品 ID（逻辑关联，保留历史快照）',
    `product_name` VARCHAR(128)    NOT NULL COMMENT '下单时商品名称快照',
    `price`        DECIMAL(10, 2)  NOT NULL COMMENT '下单时商品单价快照（元）',
    `quantity`     INT UNSIGNED    NOT NULL COMMENT '购买数量',
    `subtotal`     DECIMAL(10, 2)  NOT NULL COMMENT '行小计（元）',
    PRIMARY KEY (`id`),
    KEY `idx_sale_item_sale_id` (`sale_id`),
    KEY `idx_sale_item_product_id` (`product_id`),
    CONSTRAINT `fk_sale_item_sale` FOREIGN KEY (`sale_id`) REFERENCES `sale` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `chk_sale_item_quantity` CHECK (`quantity` > 0),
    CONSTRAINT `chk_sale_item_price` CHECK (`price` >= 0),
    CONSTRAINT `chk_sale_item_subtotal` CHECK (`subtotal` >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='销售单明细';

CREATE TABLE IF NOT EXISTS `payment`
(
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `sale_id`       BIGINT UNSIGNED NOT NULL COMMENT '销售单 ID，一单一笔支付',
    `method`        VARCHAR(16)     NOT NULL DEFAULT 'CASH' COMMENT '支付方式，MVP 固定 CASH',
    `amount`        DECIMAL(10, 2)  NOT NULL COMMENT '应付金额（元）',
    `tendered`      DECIMAL(10, 2)  NOT NULL COMMENT '实收现金（元）',
    `change_amount` DECIMAL(10, 2)  NOT NULL COMMENT '找零金额（元）',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '支付时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_payment_sale_id` (`sale_id`),
    CONSTRAINT `fk_payment_sale` FOREIGN KEY (`sale_id`) REFERENCES `sale` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `chk_payment_method` CHECK (`method` = 'CASH'),
    CONSTRAINT `chk_payment_amount` CHECK (`amount` >= 0),
    CONSTRAINT `chk_payment_tendered` CHECK (`tendered` >= `amount`),
    CONSTRAINT `chk_payment_change_amount` CHECK (`change_amount` >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='现金支付记录';
