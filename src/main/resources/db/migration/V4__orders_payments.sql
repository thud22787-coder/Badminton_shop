-- =====================================================================
-- V4 — Đơn hàng & thanh toán: orders, order_items, payments
-- Ghi chú: order_items lưu SNAPSHOT tên + giá tại thời điểm mua.
-- =====================================================================

CREATE TABLE orders (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    user_id          BIGINT        NOT NULL,
    order_code       VARCHAR(30)   NOT NULL,
    status           ENUM('PENDING','PAID','SHIPPING','DELIVERED','COMPLETED','CANCELLED','REFUNDED')
                                   NOT NULL DEFAULT 'PENDING',
    subtotal_amount  DECIMAL(12,2) NOT NULL,
    shipping_fee     DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_amount     DECIMAL(12,2) NOT NULL,
    shipping_address JSON          NOT NULL COMMENT 'snapshot địa chỉ giao lúc đặt',
    note             VARCHAR(500)  NULL,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_orders_code (order_code),
    KEY idx_orders_user (user_id),
    KEY idx_orders_status_created (status, created_at),
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_orders_total CHECK (total_amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_items (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    order_id      BIGINT        NOT NULL,
    variant_id    BIGINT        NOT NULL,
    product_name  VARCHAR(255)  NOT NULL COMMENT 'snapshot',
    variant_name  VARCHAR(150)  NOT NULL COMMENT 'snapshot',
    sku           VARCHAR(80)   NOT NULL COMMENT 'snapshot',
    unit_price    DECIMAL(12,2) NOT NULL COMMENT 'snapshot giá lúc mua',
    quantity      INT           NOT NULL,
    line_total    DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_order_items_order (order_id),
    KEY idx_order_items_variant (variant_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id)
        REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_order_items_variant FOREIGN KEY (variant_id)
        REFERENCES product_variants (id) ON DELETE RESTRICT,
    CONSTRAINT chk_order_items_qty CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payments (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    order_id       BIGINT        NOT NULL,
    method         ENUM('COD','VNPAY','MOMO','BANK_TRANSFER') NOT NULL,
    status         ENUM('PENDING','SUCCESS','FAILED','REFUNDED') NOT NULL DEFAULT 'PENDING',
    amount         DECIMAL(12,2) NOT NULL,
    transaction_id VARCHAR(120)  NULL COMMENT 'mã giao dịch từ cổng thanh toán',
    paid_at        TIMESTAMP     NULL,
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_payments_order (order_id),
    KEY idx_payments_txn (transaction_id),
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id)
        REFERENCES orders (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
