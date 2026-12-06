-- 处理退货：销售实体的销售明细增加累计已退数量，并新增退货单、退货明细和退款记录。
-- 用法：
--   mysql -uroot -p nextgenpos < sql/migrations/20261115_sale_returns.sql
--   mysql -uroot -p nextgenpos_test < sql/migrations/20261115_sale_returns.sql

SET NAMES utf8mb4;

ALTER TABLE sale_item
    ADD COLUMN returned_quantity INT UNSIGNED NOT NULL DEFAULT 0
        COMMENT '累计已退数量' AFTER quantity,
    ADD CONSTRAINT chk_sale_item_returned_quantity
        CHECK (returned_quantity <= quantity);

CREATE TABLE sale_return
(
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    return_no     VARCHAR(32)     NOT NULL,
    sale_id       BIGINT UNSIGNED NOT NULL,
    refund_amount DECIMAL(10, 2)  NOT NULL,
    reason        VARCHAR(500)    NOT NULL,
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sale_return_no (return_no),
    KEY idx_sale_return_sale_id (sale_id),
    KEY idx_sale_return_created_at (created_at),
    CONSTRAINT fk_sale_return_sale FOREIGN KEY (sale_id) REFERENCES sale (id),
    CONSTRAINT chk_sale_return_amount CHECK (refund_amount >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE sale_return_item
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    return_id       BIGINT UNSIGNED NOT NULL,
    sale_item_id    BIGINT UNSIGNED NOT NULL,
    product_id      BIGINT UNSIGNED NOT NULL,
    product_name    VARCHAR(128)    NOT NULL,
    price           DECIMAL(10, 2)  NOT NULL,
    quantity        INT UNSIGNED    NOT NULL,
    refund_subtotal DECIMAL(10, 2)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_sale_return_item_return_id (return_id),
    KEY idx_sale_return_item_sale_item_id (sale_item_id),
    CONSTRAINT fk_sale_return_item_return FOREIGN KEY (return_id) REFERENCES sale_return (id)
        ON DELETE CASCADE,
    CONSTRAINT fk_sale_return_item_sale_item FOREIGN KEY (sale_item_id) REFERENCES sale_item (id),
    CONSTRAINT chk_sale_return_item_quantity CHECK (quantity > 0),
    CONSTRAINT chk_sale_return_item_subtotal CHECK (refund_subtotal >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE sale_refund
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    return_id   BIGINT UNSIGNED NOT NULL,
    sale_id     BIGINT UNSIGNED NOT NULL,
    method      VARCHAR(16)     NOT NULL DEFAULT 'CASH',
    amount      DECIMAL(10, 2)  NOT NULL,
    refunded_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sale_refund_return_id (return_id),
    KEY idx_sale_refund_sale_id (sale_id),
    KEY idx_sale_refund_refunded_at (refunded_at),
    CONSTRAINT fk_sale_refund_return FOREIGN KEY (return_id) REFERENCES sale_return (id),
    CONSTRAINT fk_sale_refund_sale FOREIGN KEY (sale_id) REFERENCES sale (id),
    CONSTRAINT chk_sale_refund_method CHECK (method = 'CASH'),
    CONSTRAINT chk_sale_refund_amount CHECK (amount >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;
