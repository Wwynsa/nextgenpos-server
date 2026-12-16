-- 多种定价策略：保存原价、策略快照、优惠金额、优惠后金额和最终实付金额。

SET NAMES utf8mb4;

ALTER TABLE sale
    ADD COLUMN original_amount DECIMAL(10, 2) NULL COMMENT '优惠前原始总金额（元）' AFTER sale_no,
    ADD COLUMN pricing_strategy_code VARCHAR(64) NULL COMMENT '采用的定价策略编码' AFTER total_amount,
    ADD COLUMN pricing_strategy_name VARCHAR(128) NULL COMMENT '采用的定价策略名称' AFTER pricing_strategy_code,
    ADD COLUMN discount_amount DECIMAL(10, 2) NULL COMMENT '优惠金额（元）' AFTER pricing_strategy_name,
    ADD COLUMN discounted_amount DECIMAL(10, 2) NULL COMMENT '优惠后总金额（元）' AFTER discount_amount,
    ADD COLUMN final_amount DECIMAL(10, 2) NULL COMMENT '最终实际付款金额（元）' AFTER discounted_amount;

UPDATE sale s
SET s.original_amount = COALESCE(
        (SELECT SUM(si.subtotal) FROM sale_item si WHERE si.sale_id = s.id),
        s.total_amount
    ),
    s.pricing_strategy_code = 'ORIGINAL',
    s.pricing_strategy_name = '不使用优惠',
    s.discount_amount = 0.00,
    s.discounted_amount = s.total_amount,
    s.final_amount = CASE WHEN s.status = 'PAID' THEN s.total_amount ELSE NULL END;

ALTER TABLE sale
    MODIFY COLUMN original_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00
        COMMENT '优惠前原始总金额（元）',
    MODIFY COLUMN total_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00
        COMMENT '当前应付金额（优惠后金额，元）',
    MODIFY COLUMN pricing_strategy_code VARCHAR(64) NOT NULL DEFAULT 'ORIGINAL'
        COMMENT '采用的定价策略编码',
    MODIFY COLUMN pricing_strategy_name VARCHAR(128) NOT NULL DEFAULT '不使用优惠'
        COMMENT '采用的定价策略名称',
    MODIFY COLUMN discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00
        COMMENT '优惠金额（元）',
    MODIFY COLUMN discounted_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00
        COMMENT '优惠后总金额（元）',
    ADD CONSTRAINT chk_sale_original_amount CHECK (original_amount >= 0),
    ADD CONSTRAINT chk_sale_discount_amount CHECK (discount_amount >= 0),
    ADD CONSTRAINT chk_sale_discounted_amount CHECK (discounted_amount >= 0),
    ADD CONSTRAINT chk_sale_final_amount CHECK (final_amount IS NULL OR final_amount >= 0);

ALTER TABLE sale COMMENT = '销售单及定价快照';
