-- 数据仪表盘按实际支付时间筛选订单，该索引避免全表扫描 payment 表。
-- 用法：
--   mysql -uroot -p nextgenpos < sql/migrations/20261109_dashboard_indexes.sql
--   mysql -uroot -p nextgenpos_test < sql/migrations/20261109_dashboard_indexes.sql

SET NAMES utf8mb4;

CREATE INDEX idx_payment_created_at
    ON payment (created_at, sale_id);
