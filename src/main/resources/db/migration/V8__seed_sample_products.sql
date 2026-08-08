-- =====================================================================
-- V8 — Seed 8 sản phẩm mẫu (đủ brand/category/attributes/variants/images)
-- để test API catalog (filter theo attr, giá, brand, category).
-- Dữ liệu demo — KHÔNG dùng cho production.
-- =====================================================================

-- 1. Yonex Nanoflare 800 — tấn công, cao cấp
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES (
    (SELECT id FROM brands WHERE slug = 'yonex'),
    (SELECT id FROM categories WHERE slug = 'vot-tan-cong'),
    'Yonex Nanoflare 800', 'yonex-nanoflare-800',
    'Vợt tấn công tốc độ cao, thiết kế cho lối chơi công thủ nhanh, đập cầu dứt điểm.',
    3200000, 2890000, 'ACTIVE'
);
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid, 'weight', '4U'), (@pid, 'balance', 'head-light'), (@pid, 'flex', 'stiff'),
    (@pid, 'string_tension', '24-28 lbs'), (@pid, 'play_style', 'offensive'), (@pid, 'level', 'intermediate');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid, 'NF800-BLU-G5', 'Xanh / G5', 12),
    (@pid, 'NF800-RED-G4', 'Đỏ / G4', 5);
INSERT INTO product_images (product_id, url, sort_order, is_primary) VALUES
    (@pid, 'https://cdn.example.com/products/nf800-1.jpg', 0, TRUE),
    (@pid, 'https://cdn.example.com/products/nf800-2.jpg', 1, FALSE);

-- 2. Yonex Astrox 100ZZ — tấn công, flagship
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES (
    (SELECT id FROM brands WHERE slug = 'yonex'),
    (SELECT id FROM categories WHERE slug = 'vot-tan-cong'),
    'Yonex Astrox 100ZZ', 'yonex-astrox-100zz',
    'Vợt flagship dành cho vận động viên, lực đập cực mạnh, đòi hỏi kỹ thuật cao.',
    4500000, NULL, 'ACTIVE'
);
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid, 'weight', '3U'), (@pid, 'balance', 'head-heavy'), (@pid, 'flex', 'extra-stiff'),
    (@pid, 'string_tension', '27-32 lbs'), (@pid, 'play_style', 'offensive'), (@pid, 'level', 'advanced');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid, 'AX100ZZ-WHT-G5', 'Trắng / G5', 8);
INSERT INTO product_images (product_id, url, sort_order, is_primary) VALUES
    (@pid, 'https://cdn.example.com/products/ax100zz-1.jpg', 0, TRUE);

-- 3. Victor Thruster K Falcon Claw — tấn công, tầm trung
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES (
    (SELECT id FROM brands WHERE slug = 'victor'),
    (SELECT id FROM categories WHERE slug = 'vot-tan-cong'),
    'Victor Thruster K Falcon Claw', 'victor-thruster-k-falcon-claw',
    'Vợt tấn công tầm trung, cân bằng giữa lực đập và khả năng điều khiển.',
    2500000, 2290000, 'ACTIVE'
);
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid, 'weight', '4U'), (@pid, 'balance', 'head-heavy'), (@pid, 'flex', 'medium'),
    (@pid, 'string_tension', '22-26 lbs'), (@pid, 'play_style', 'offensive'), (@pid, 'level', 'intermediate');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid, 'TKFC-BLK-G5', 'Đen / G5', 15);
INSERT INTO product_images (product_id, url, sort_order, is_primary) VALUES
    (@pid, 'https://cdn.example.com/products/tkfc-1.jpg', 0, TRUE);

-- 4. Victor Brave Sword 12 — cho người mới, giá tốt
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES (
    (SELECT id FROM brands WHERE slug = 'victor'),
    (SELECT id FROM categories WHERE slug = 'vot-nguoi-moi'),
    'Victor Brave Sword 12', 'victor-brave-sword-12',
    'Vợt nhẹ, dễ kiểm soát — lựa chọn tốt cho người mới bắt đầu, thích đập cầu.',
    1600000, 1450000, 'ACTIVE'
);
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid, 'weight', '4U'), (@pid, 'balance', 'head-heavy'), (@pid, 'flex', 'medium'),
    (@pid, 'string_tension', '20-24 lbs'), (@pid, 'play_style', 'offensive'), (@pid, 'level', 'beginner');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid, 'BS12-BLU-G5', 'Xanh / G5', 25),
    (@pid, 'BS12-YEL-G5', 'Vàng / G5', 18);
INSERT INTO product_images (product_id, url, sort_order, is_primary) VALUES
    (@pid, 'https://cdn.example.com/products/bs12-1.jpg', 0, TRUE);

-- 5. Li-Ning Aeronaut 9000 — công thủ toàn diện
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES (
    (SELECT id FROM brands WHERE slug = 'li-ning'),
    (SELECT id FROM categories WHERE slug = 'vot-toan-dien'),
    'Li-Ning Aeronaut 9000', 'li-ning-aeronaut-9000',
    'Vợt công thủ toàn diện, khung khí động học giảm cản gió, phù hợp nhiều lối chơi.',
    2100000, NULL, 'ACTIVE'
);
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid, 'weight', '4U'), (@pid, 'balance', 'even'), (@pid, 'flex', 'medium'),
    (@pid, 'string_tension', '22-26 lbs'), (@pid, 'play_style', 'all-round'), (@pid, 'level', 'intermediate');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid, 'AN9000-PUR-G5', 'Tím / G5', 10);
INSERT INTO product_images (product_id, url, sort_order, is_primary) VALUES
    (@pid, 'https://cdn.example.com/products/an9000-1.jpg', 0, TRUE);

-- 6. Li-Ning Windstorm 72 — phòng thủ
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES (
    (SELECT id FROM brands WHERE slug = 'li-ning'),
    (SELECT id FROM categories WHERE slug = 'vot-phong-thu'),
    'Li-Ning Windstorm 72', 'li-ning-windstorm-72',
    'Vợt phòng thủ, khung dẻo giúp phản xạ nhanh, kiểm soát cầu tốt ở lưới.',
    1800000, 1690000, 'ACTIVE'
);
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid, 'weight', '5U'), (@pid, 'balance', 'head-light'), (@pid, 'flex', 'flexible'),
    (@pid, 'string_tension', '20-24 lbs'), (@pid, 'play_style', 'defensive'), (@pid, 'level', 'beginner');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid, 'WS72-GRN-G5', 'Xanh lá / G5', 20);
INSERT INTO product_images (product_id, url, sort_order, is_primary) VALUES
    (@pid, 'https://cdn.example.com/products/ws72-1.jpg', 0, TRUE);

-- 7. Mizuno Fortius 10 — công thủ toàn diện, cao cấp
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES (
    (SELECT id FROM brands WHERE slug = 'mizuno'),
    (SELECT id FROM categories WHERE slug = 'vot-toan-dien'),
    'Mizuno Fortius 10', 'mizuno-fortius-10',
    'Vợt toàn diện cao cấp, cân bằng tốt giữa lực và tốc độ, phù hợp trình độ khá trở lên.',
    2600000, NULL, 'ACTIVE'
);
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid, 'weight', '4U'), (@pid, 'balance', 'even'), (@pid, 'flex', 'medium-stiff'),
    (@pid, 'string_tension', '23-27 lbs'), (@pid, 'play_style', 'all-round'), (@pid, 'level', 'advanced');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid, 'FT10-BLK-G5', 'Đen / G5', 7);
INSERT INTO product_images (product_id, url, sort_order, is_primary) VALUES
    (@pid, 'https://cdn.example.com/products/ft10-1.jpg', 0, TRUE);

-- 8. Yonex Nanoflare 001 Ability — người mới, giá rẻ nhất
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES (
    (SELECT id FROM brands WHERE slug = 'yonex'),
    (SELECT id FROM categories WHERE slug = 'vot-nguoi-moi'),
    'Yonex Nanoflare 001 Ability', 'yonex-nanoflare-001-ability',
    'Vợt vào nghề giá tốt, trọng lượng nhẹ, dễ làm quen cho người mới chơi.',
    990000, 890000, 'ACTIVE'
);
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid, 'weight', '5U'), (@pid, 'balance', 'even'), (@pid, 'flex', 'flexible'),
    (@pid, 'string_tension', '18-22 lbs'), (@pid, 'play_style', 'all-round'), (@pid, 'level', 'beginner');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid, 'NF001A-BLU-G5', 'Xanh / G5', 30),
    (@pid, 'NF001A-PNK-G5', 'Hồng / G5', 22);
INSERT INTO product_images (product_id, url, sort_order, is_primary) VALUES
    (@pid, 'https://cdn.example.com/products/nf001a-1.jpg', 0, TRUE);
