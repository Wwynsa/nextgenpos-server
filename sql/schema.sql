-- =============================================================
-- NextGenPos MIS - 建表脚本
-- 用法：mysql -uroot -p nextgenpos < sql/schema.sql
-- 注意：本脚本是可重建开发库的完整脚本，会删除并重建商品、分类和销售表。
-- =============================================================

SET NAMES utf8mb4;

DROP TABLE IF EXISTS `sale_return_item`;
DROP TABLE IF EXISTS `sale_refund`;
DROP TABLE IF EXISTS `sale_return`;
DROP TABLE IF EXISTS `sale_item`;
DROP TABLE IF EXISTS `payment`;
DROP TABLE IF EXISTS `sale`;
DROP TABLE IF EXISTS `product`;
DROP TABLE IF EXISTS `category`;

CREATE TABLE `category`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `code`        VARCHAR(32)     NOT NULL COMMENT '分类编码，全局唯一',
    `name`        VARCHAR(64)     NOT NULL COMMENT '分类名称',
    `description` VARCHAR(255)             DEFAULT NULL COMMENT '分类描述',
    `sort_order`  INT             NOT NULL DEFAULT 0 COMMENT '排序值，值越小越靠前',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_code` (`code`),
    KEY `idx_category_name` (`name`),
    KEY `idx_category_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='商品分类';

CREATE TABLE `product`
(
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `category_id`    BIGINT UNSIGNED NOT NULL COMMENT '所属分类 ID',
    `item_id`        VARCHAR(64)     NOT NULL COMMENT '商品编码，全局唯一',
    `name`           VARCHAR(128)    NOT NULL COMMENT '商品名称',
    `description`    VARCHAR(500)             DEFAULT NULL COMMENT '商品描述',
    `main_image_url` VARCHAR(500)             DEFAULT NULL COMMENT '主图地址',
    `price`          DECIMAL(10, 2)  NOT NULL DEFAULT 0.00 COMMENT '销售单价（元）',
    `stock`          INT             NOT NULL DEFAULT 0 COMMENT '库存数量',
    `unit`           VARCHAR(16)              DEFAULT NULL COMMENT '计量单位',
    `status`         TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1-上架，0-下架',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_product_item_id` (`item_id`),
    KEY `idx_product_category_id` (`category_id`),
    KEY `idx_product_name` (`name`),
    KEY `idx_product_status` (`status`),
    CONSTRAINT `fk_product_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='商品';

CREATE TABLE `sale`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `sale_no`      VARCHAR(32)     NOT NULL COMMENT '业务单号，全局唯一',
    `original_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '优惠前原始总金额（元）',
    `total_amount` DECIMAL(10, 2)  NOT NULL DEFAULT 0.00 COMMENT '当前应付金额（优惠后金额，元）',
    `pricing_strategy_code` VARCHAR(64) NOT NULL DEFAULT 'ORIGINAL' COMMENT '采用的定价策略编码',
    `pricing_strategy_name` VARCHAR(128) NOT NULL DEFAULT '不使用优惠' COMMENT '采用的定价策略名称',
    `discount_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '优惠金额（元）',
    `discounted_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '优惠后总金额（元）',
    `final_amount` DECIMAL(10, 2) NULL COMMENT '支付完成后的最终实际付款金额（元）',
    `status`       VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT '销售状态：PENDING/ENDED/PAID',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sale_sale_no` (`sale_no`),
    KEY `idx_sale_created_at` (`created_at`),
    KEY `idx_sale_status_created_at` (`status`, `created_at`),
    CONSTRAINT `chk_sale_original_amount` CHECK (`original_amount` >= 0),
    CONSTRAINT `chk_sale_total_amount` CHECK (`total_amount` >= 0),
    CONSTRAINT `chk_sale_discount_amount` CHECK (`discount_amount` >= 0),
    CONSTRAINT `chk_sale_discounted_amount` CHECK (`discounted_amount` >= 0),
    CONSTRAINT `chk_sale_final_amount` CHECK (`final_amount` IS NULL OR `final_amount` >= 0),
    CONSTRAINT `chk_sale_status` CHECK (`status` IN ('PENDING', 'ENDED', 'PAID'))
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='销售单';

CREATE TABLE `sale_item`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `sale_id`      BIGINT UNSIGNED NOT NULL COMMENT '销售单 ID',
    `product_id`   BIGINT UNSIGNED NOT NULL COMMENT '商品 ID（逻辑关联 product.id，保留历史快照）',
    `product_name` VARCHAR(128)    NOT NULL COMMENT '下单时商品名称快照',
    `price`        DECIMAL(10, 2)  NOT NULL COMMENT '下单时商品单价快照（元）',
    `quantity`     INT UNSIGNED    NOT NULL COMMENT '购买数量',
    `returned_quantity` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '累计已退数量',
    `subtotal`     DECIMAL(10, 2)  NOT NULL COMMENT '行小计（元）',
    PRIMARY KEY (`id`),
    KEY `idx_sale_item_sale_id` (`sale_id`),
    KEY `idx_sale_item_product_id` (`product_id`),
    CONSTRAINT `fk_sale_item_sale` FOREIGN KEY (`sale_id`) REFERENCES `sale` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `chk_sale_item_quantity` CHECK (`quantity` > 0),
    CONSTRAINT `chk_sale_item_returned_quantity`
        CHECK (`returned_quantity` <= `quantity`),
    CONSTRAINT `chk_sale_item_price` CHECK (`price` >= 0),
    CONSTRAINT `chk_sale_item_subtotal` CHECK (`subtotal` >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='销售单明细';

CREATE TABLE `payment`
(
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `sale_id`       BIGINT UNSIGNED NOT NULL COMMENT '销售单 ID，一单一笔支付',
    `method`        VARCHAR(16)     NOT NULL DEFAULT 'CASH' COMMENT '支付方式：CASH/WECHAT/ALIPAY',
    `payment_no`    VARCHAR(64)     NOT NULL COMMENT '本系统支付订单号',
    `channel_trade_no` VARCHAR(64)  NULL COMMENT '第三方支付订单号：支付宝交易号/微信支付单号',
    `amount`        DECIMAL(10, 2)  NOT NULL COMMENT '应付金额（元）',
    `tendered`      DECIMAL(10, 2)  NOT NULL COMMENT '实收金额（移动支付等于应付金额）',
    `change_amount` DECIMAL(10, 2)  NOT NULL COMMENT '找零金额（元）',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '支付时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_payment_sale_id` (`sale_id`),
    UNIQUE KEY `uk_payment_payment_no` (`payment_no`),
    UNIQUE KEY `uk_payment_channel_trade_no` (`channel_trade_no`),
    KEY `idx_payment_created_at` (`created_at`, `sale_id`),
    CONSTRAINT `fk_payment_sale` FOREIGN KEY (`sale_id`) REFERENCES `sale` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `chk_payment_method` CHECK (`method` IN ('CASH', 'WECHAT', 'ALIPAY')),
    CONSTRAINT `chk_payment_amount` CHECK (`amount` >= 0),
    CONSTRAINT `chk_payment_tendered` CHECK (`tendered` >= `amount`),
    CONSTRAINT `chk_payment_change_amount` CHECK (`change_amount` >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='销售支付记录';

CREATE TABLE `sale_return`
(
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `return_no`     VARCHAR(32)     NOT NULL COMMENT '退货单号',
    `sale_id`       BIGINT UNSIGNED NOT NULL COMMENT '原销售单 ID',
    `refund_amount` DECIMAL(10, 2)  NOT NULL COMMENT '退款总额',
    `reason`        VARCHAR(500)    NOT NULL COMMENT '退货原因',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '退货时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sale_return_no` (`return_no`),
    KEY `idx_sale_return_sale_id` (`sale_id`),
    KEY `idx_sale_return_created_at` (`created_at`),
    CONSTRAINT `fk_sale_return_sale` FOREIGN KEY (`sale_id`) REFERENCES `sale` (`id`),
    CONSTRAINT `chk_sale_return_amount` CHECK (`refund_amount` >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='销售退货单';

CREATE TABLE `sale_return_item`
(
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `return_id`      BIGINT UNSIGNED NOT NULL COMMENT '退货单 ID',
    `sale_item_id`   BIGINT UNSIGNED NOT NULL COMMENT '原销售明细 ID',
    `product_id`     BIGINT UNSIGNED NOT NULL COMMENT '商品 ID 快照',
    `product_name`   VARCHAR(128)    NOT NULL COMMENT '退货商品名称快照',
    `price`          DECIMAL(10, 2)  NOT NULL COMMENT '退货单价快照',
    `quantity`       INT UNSIGNED    NOT NULL COMMENT '退货数量',
    `refund_subtotal` DECIMAL(10, 2) NOT NULL COMMENT '本行退款小计',
    PRIMARY KEY (`id`),
    KEY `idx_sale_return_item_return_id` (`return_id`),
    KEY `idx_sale_return_item_sale_item_id` (`sale_item_id`),
    CONSTRAINT `fk_sale_return_item_return` FOREIGN KEY (`return_id`) REFERENCES `sale_return` (`id`)
        ON DELETE CASCADE,
    CONSTRAINT `fk_sale_return_item_sale_item` FOREIGN KEY (`sale_item_id`) REFERENCES `sale_item` (`id`),
    CONSTRAINT `chk_sale_return_item_quantity` CHECK (`quantity` > 0),
    CONSTRAINT `chk_sale_return_item_subtotal` CHECK (`refund_subtotal` >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='销售退货明细';

CREATE TABLE `sale_refund`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `return_id`   BIGINT UNSIGNED NOT NULL COMMENT '退货单 ID，一次退货一笔退款',
    `sale_id`     BIGINT UNSIGNED NOT NULL COMMENT '原销售单 ID',
    `method`      VARCHAR(16)     NOT NULL DEFAULT 'CASH' COMMENT '退款方式',
    `amount`      DECIMAL(10, 2)  NOT NULL COMMENT '退款金额',
    `refunded_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '退款时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sale_refund_return_id` (`return_id`),
    KEY `idx_sale_refund_sale_id` (`sale_id`),
    KEY `idx_sale_refund_refunded_at` (`refunded_at`),
    CONSTRAINT `fk_sale_refund_return` FOREIGN KEY (`return_id`) REFERENCES `sale_return` (`id`),
    CONSTRAINT `fk_sale_refund_sale` FOREIGN KEY (`sale_id`) REFERENCES `sale` (`id`),
    CONSTRAINT `chk_sale_refund_method` CHECK (`method` = 'CASH'),
    CONSTRAINT `chk_sale_refund_amount` CHECK (`amount` >= 0)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='现金退款记录';
