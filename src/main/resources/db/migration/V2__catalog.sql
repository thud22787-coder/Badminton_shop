-- =====================================================================
-- V2 — Danh mục sản phẩm: categories, brands, products, attributes,
--      variants, images  (nhóm catalog)
-- =====================================================================

CREATE TABLE categories (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    parent_id   BIGINT       NULL,
    name        VARCHAR(150) NOT NULL,
    slug        VARCHAR(180) NOT NULL,
    sort_order  INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_categories_slug (slug),
    KEY idx_categories_parent (parent_id),
    CONSTRAINT fk_categories_parent FOREIGN KEY (parent_id)
        REFERENCES categories (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE brands (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(150) NOT NULL,
    slug        VARCHAR(180) NOT NULL,
    logo_url    VARCHAR(500) NULL,
    description TEXT         NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_brands_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE products (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    brand_id     BIGINT        NOT NULL,
    category_id  BIGINT        NOT NULL,
    name         VARCHAR(255)  NOT NULL,
    slug         VARCHAR(280)  NOT NULL,
    description  TEXT          NULL,
    base_price   DECIMAL(12,2) NOT NULL,
    sale_price   DECIMAL(12,2) NULL,
    status       ENUM('ACTIVE','HIDDEN','OUT_OF_STOCK') NOT NULL DEFAULT 'ACTIVE',
    rating_avg   DECIMAL(3,2)  NOT NULL DEFAULT 0.00,
    rating_count INT           NOT NULL DEFAULT 0,
    created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_products_slug (slug),
    KEY idx_products_brand (brand_id),
    KEY idx_products_category (category_id),
    KEY idx_products_status_price (status, base_price),
    FULLTEXT KEY ft_products_name_desc (name, description),
    CONSTRAINT fk_products_brand FOREIGN KEY (brand_id)
        REFERENCES brands (id) ON DELETE RESTRICT,
    CONSTRAINT fk_products_category FOREIGN KEY (category_id)
        REFERENCES categories (id) ON DELETE RESTRICT,
    CONSTRAINT chk_products_base_price CHECK (base_price >= 0),
    CONSTRAINT chk_products_sale_price CHECK (sale_price IS NULL OR sale_price >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Thuộc tính key-value: nền tảng để RAG/AI truy hồi khi tư vấn vợt
CREATE TABLE product_attributes (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    product_id  BIGINT       NOT NULL,
    attr_key    VARCHAR(60)  NOT NULL COMMENT 'weight, balance, flex, string_tension, play_style, level...',
    attr_value  VARCHAR(255) NOT NULL COMMENT '4U, head-heavy, stiff, 24-28lbs, offensive, beginner...',
    PRIMARY KEY (id),
    UNIQUE KEY uk_attr_product_key (product_id, attr_key),
    KEY idx_attr_key_value (attr_key, attr_value),
    CONSTRAINT fk_attr_product FOREIGN KEY (product_id)
        REFERENCES products (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Biến thể: nơi giữ SKU + tồn kho (theo màu / cỡ cán)
CREATE TABLE product_variants (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    product_id     BIGINT        NOT NULL,
    sku            VARCHAR(80)   NOT NULL,
    variant_name   VARCHAR(150)  NOT NULL COMMENT 'vd: Xanh / Grip G5',
    price_override DECIMAL(12,2) NULL COMMENT 'NULL = dùng giá sản phẩm',
    stock_quantity INT           NOT NULL DEFAULT 0,
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_variants_sku (sku),
    KEY idx_variants_product (product_id),
    CONSTRAINT fk_variants_product FOREIGN KEY (product_id)
        REFERENCES products (id) ON DELETE CASCADE,
    CONSTRAINT chk_variants_stock CHECK (stock_quantity >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE product_images (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    product_id  BIGINT       NOT NULL,
    url         VARCHAR(500) NOT NULL,
    sort_order  INT          NOT NULL DEFAULT 0,
    is_primary  BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    KEY idx_images_product (product_id),
    CONSTRAINT fk_images_product FOREIGN KEY (product_id)
        REFERENCES products (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
