-- 多支付方式：保存系统支付订单号与支付宝/微信第三方交易号。

ALTER TABLE payment
    ADD COLUMN payment_no VARCHAR(64) NULL COMMENT '本系统支付订单号' AFTER method,
    ADD COLUMN channel_trade_no VARCHAR(64) NULL
        COMMENT '第三方支付订单号：支付宝交易号/微信支付单号' AFTER payment_no;

UPDATE payment
SET payment_no = CONCAT('LEGACY-', id)
WHERE payment_no IS NULL;

ALTER TABLE payment
    MODIFY COLUMN payment_no VARCHAR(64) NOT NULL COMMENT '本系统支付订单号',
    MODIFY COLUMN method VARCHAR(16) NOT NULL DEFAULT 'CASH'
        COMMENT '支付方式：CASH/WECHAT/ALIPAY',
    MODIFY COLUMN tendered DECIMAL(10, 2) NOT NULL
        COMMENT '实收金额（移动支付等于应付金额）',
    ADD UNIQUE KEY uk_payment_payment_no (payment_no),
    ADD UNIQUE KEY uk_payment_channel_trade_no (channel_trade_no),
    DROP CHECK chk_payment_method,
    ADD CONSTRAINT chk_payment_method CHECK (method IN ('CASH', 'WECHAT', 'ALIPAY'));

ALTER TABLE payment COMMENT = '销售支付记录';
