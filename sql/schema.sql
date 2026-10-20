-- =============================================================
-- NextGenPos MIS - 建表脚本
-- 用法：mysql -uroot -p nextgenpos < sql/schema.sql
-- =============================================================

SET NAMES utf8mb4;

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