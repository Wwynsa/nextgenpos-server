-- =============================================================
-- 处理销售 DDD 重构：允许 PENDING、ENDED、PAID 状态
-- 非破坏性迁移：不删除订单和商品数据
-- 用法：
--   mysql -uroot -p nextgenpos < sql/migrations/20261103_sale_ddd_pending_status.sql
--   mysql -uroot -p nextgenpos_test < sql/migrations/20261103_sale_ddd_pending_status.sql
-- =============================================================

SET NAMES utf8mb4;

ALTER TABLE `sale`
    DROP CHECK `chk_sale_status`;

ALTER TABLE `sale`
    MODIFY COLUMN `total_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00
        COMMENT '销售总金额（元）',
    MODIFY COLUMN `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING'
        COMMENT '销售状态：PENDING/ENDED/PAID';

ALTER TABLE `sale`
    ADD CONSTRAINT `chk_sale_status`
        CHECK (`status` IN ('PENDING', 'ENDED', 'PAID'));

CREATE INDEX `idx_sale_status_created_at`
    ON `sale` (`status`, `created_at`);
