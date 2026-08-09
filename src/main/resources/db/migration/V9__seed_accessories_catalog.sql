-- =====================================================================
-- V9 — Mở rộng catalog từ "chỉ bán vợt" sang shop cầu lông đầy đủ:
--      giày, quả cầu, túi/balo, cước & quấn cán, bảo hộ, trang phục.
--      (xem ADR-020 — quyết định mở rộng ngành hàng)
--
-- Chỉ THÊM dữ liệu, không đổi schema. Bộ attributes key-value của từng
-- ngành hàng được chọn để phục vụ lọc và RAG/AI tư vấn ở Phase 4
-- (giữ đúng nguyên tắc key-value ở PROJECT_CONTEXT § Important Constraints).
-- Dữ liệu demo — KHÔNG dùng cho production.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Thương hiệu bổ sung (mạnh về phụ kiện / phân khúc phổ thông)
-- ---------------------------------------------------------------------
INSERT INTO brands (name, slug, description) VALUES
    ('Kumpoo',   'kumpoo',   'Thương hiệu cầu lông phổ thông, mạnh ở giày và quả cầu.'),
    ('Kawasaki', 'kawasaki', 'Thương hiệu thể thao giá tốt, phổ biến ở phân khúc phong trào.'),
    ('LP Support','lp-support','Thương hiệu đồ bảo hộ thể thao (băng, bó khớp).');

-- ---------------------------------------------------------------------
-- 2. Ngành hàng mới — danh mục gốc + danh mục con
-- ---------------------------------------------------------------------
INSERT INTO categories (name, slug, parent_id, sort_order) VALUES
    ('Giày cầu lông', 'giay-cau-long', NULL, 2),
    ('Quả cầu lông',  'qua-cau-long',  NULL, 3),
    ('Túi & Balo',    'tui-balo',      NULL, 4),
    ('Phụ kiện',      'phu-kien',      NULL, 5),
    ('Trang phục',    'trang-phuc',    NULL, 6);

SET @cat_giay    := (SELECT id FROM categories WHERE slug = 'giay-cau-long');
SET @cat_cau     := (SELECT id FROM categories WHERE slug = 'qua-cau-long');
SET @cat_tui     := (SELECT id FROM categories WHERE slug = 'tui-balo');
SET @cat_phukien := (SELECT id FROM categories WHERE slug = 'phu-kien');
SET @cat_trangphuc := (SELECT id FROM categories WHERE slug = 'trang-phuc');

INSERT INTO categories (name, slug, parent_id, sort_order) VALUES
    ('Giày nam',          'giay-nam',        @cat_giay, 1),
    ('Giày nữ',           'giay-nu',         @cat_giay, 2),
    ('Cầu lông vũ',       'cau-long-vu',     @cat_cau, 1),
    ('Cầu nhựa',          'cau-nhua',        @cat_cau, 2),
    ('Balo cầu lông',     'balo-cau-long',   @cat_tui, 1),
    ('Túi đựng vợt',      'tui-dung-vot',    @cat_tui, 2),
    ('Cước căng vợt',     'cuoc-cang-vot',   @cat_phukien, 1),
    ('Quấn cán vợt',      'quan-can-vot',    @cat_phukien, 2),
    ('Bảo hộ thể thao',   'bao-ho-the-thao', @cat_phukien, 3),
    ('Áo cầu lông',       'ao-cau-long',     @cat_trangphuc, 1),
    ('Quần & Váy',        'quan-vay',        @cat_trangphuc, 2),
    ('Tất thể thao',      'tat-the-thao',    @cat_trangphuc, 3);

-- =====================================================================
-- 3. GIÀY CẦU LÔNG
-- =====================================================================

-- 3.1 Yonex Power Cushion 65Z3 (nam)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='giay-nam'),
    'Yonex Power Cushion 65Z3 Nam', 'yonex-power-cushion-65z3-nam',
    'Giày thi đấu cao cấp với đế Power Cushion+ giảm chấn, bám sân tốt, hỗ trợ đổi hướng nhanh.',
    2890000, 2590000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nam'), (@pid,'sole','cao su non-marking'), (@pid,'cushioning','Power Cushion+'),
    (@pid,'weight','310g'), (@pid,'level','advanced'), (@pid,'usage','thi đấu');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-65Z3-40','Size 40',6), (@pid,'YNX-65Z3-41','Size 41',9),
    (@pid,'YNX-65Z3-42','Size 42',8), (@pid,'YNX-65Z3-43','Size 43',4);

-- 3.2 Victor A970NH (nam)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='victor'), (SELECT id FROM categories WHERE slug='giay-nam'),
    'Victor A970NH Nam', 'victor-a970nh-nam',
    'Giày thi đấu ôm chân, công nghệ Energy Max hoàn trả lực, phù hợp lối chơi di chuyển nhiều.',
    2450000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nam'), (@pid,'sole','cao su non-marking'), (@pid,'cushioning','Energy Max'),
    (@pid,'weight','320g'), (@pid,'level','intermediate'), (@pid,'usage','thi đấu');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'VIC-A970-40','Size 40',5), (@pid,'VIC-A970-41','Size 41',7), (@pid,'VIC-A970-42','Size 42',6);

-- 3.3 Li-Ning Ranger IV (nam)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='li-ning'), (SELECT id FROM categories WHERE slug='giay-nam'),
    'Li-Ning Ranger IV Nam', 'li-ning-ranger-iv-nam',
    'Giày tập luyện tầm trung, đế bám tốt, form rộng thoải mái cho người chơi phong trào.',
    1890000, 1690000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nam'), (@pid,'sole','cao su non-marking'), (@pid,'cushioning','Bounse+'),
    (@pid,'weight','330g'), (@pid,'level','beginner'), (@pid,'usage','tập luyện');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'LN-RG4-40','Size 40',12), (@pid,'LN-RG4-41','Size 41',10), (@pid,'LN-RG4-42','Size 42',9);

-- 3.4 Kawasaki K-566 (nam, giá tốt)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='kawasaki'), (SELECT id FROM categories WHERE slug='giay-nam'),
    'Kawasaki K-566 Nam', 'kawasaki-k-566-nam',
    'Giày cầu lông giá tốt cho người mới, nhẹ và thoáng, phù hợp chơi sân trong nhà.',
    890000, 790000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nam'), (@pid,'sole','cao su non-marking'), (@pid,'cushioning','EVA'),
    (@pid,'weight','300g'), (@pid,'level','beginner'), (@pid,'usage','phong trào');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'KWS-566-39','Size 39',15), (@pid,'KWS-566-40','Size 40',20), (@pid,'KWS-566-41','Size 41',14);

-- 3.5 Yonex Eclipsion Z3 (nữ)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='giay-nu'),
    'Yonex Power Cushion Eclipsion Z3 Nữ', 'yonex-eclipsion-z3-nu',
    'Giày nữ cao cấp, ổn định cổ chân tốt, hỗ trợ trụ vững khi đánh cầu đôi.',
    3190000, 2890000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nữ'), (@pid,'sole','cao su non-marking'), (@pid,'cushioning','Power Cushion+'),
    (@pid,'weight','290g'), (@pid,'level','advanced'), (@pid,'usage','thi đấu');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-ECZ3-36','Size 36',7), (@pid,'YNX-ECZ3-37','Size 37',8), (@pid,'YNX-ECZ3-38','Size 38',5);

-- 3.6 Victor A391 (nữ)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='victor'), (SELECT id FROM categories WHERE slug='giay-nu'),
    'Victor A391 Nữ', 'victor-a391-nu',
    'Giày nữ tầm trung, nhẹ và êm, thiết kế thoáng khí phù hợp chơi thường xuyên.',
    1750000, 1590000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nữ'), (@pid,'sole','cao su non-marking'), (@pid,'cushioning','EnergyCell'),
    (@pid,'weight','285g'), (@pid,'level','intermediate'), (@pid,'usage','tập luyện');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'VIC-A391-36','Size 36',9), (@pid,'VIC-A391-37','Size 37',11), (@pid,'VIC-A391-38','Size 38',6);

-- 3.7 Kumpoo KH-E23 (nữ, giá tốt)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='kumpoo'), (SELECT id FROM categories WHERE slug='giay-nu'),
    'Kumpoo KH-E23 Nữ', 'kumpoo-kh-e23-nu',
    'Giày nữ giá mềm, trọng lượng nhẹ, lựa chọn hợp lý cho người mới tập chơi.',
    950000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nữ'), (@pid,'sole','cao su non-marking'), (@pid,'cushioning','EVA'),
    (@pid,'weight','275g'), (@pid,'level','beginner'), (@pid,'usage','phong trào');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'KMP-E23-36','Size 36',13), (@pid,'KMP-E23-37','Size 37',15), (@pid,'KMP-E23-38','Size 38',10);

-- =====================================================================
-- 4. QUẢ CẦU LÔNG
-- =====================================================================

-- 4.1 Yonex AS-30
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='cau-long-vu'),
    'Cầu lông Yonex AS-30 (hộp 12 quả)', 'cau-yonex-as-30',
    'Cầu lông vũ ngỗng cao cấp dùng trong thi đấu chuyên nghiệp, đường bay ổn định, độ bền cao.',
    850000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'material','lông vũ ngỗng'), (@pid,'speed','78'), (@pid,'quantity','12 quả/hộp'),
    (@pid,'durability','cao'), (@pid,'usage','thi đấu');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-AS30-78','Tốc độ 78',25), (@pid,'YNX-AS30-79','Tốc độ 79',18);

-- 4.2 Yonex AS-20
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='cau-long-vu'),
    'Cầu lông Yonex AS-20 (hộp 12 quả)', 'cau-yonex-as-20',
    'Cầu lông vũ tầm trung, cân bằng giữa độ bền và giá, phù hợp tập luyện thường xuyên.',
    690000, 640000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'material','lông vũ ngỗng'), (@pid,'speed','77'), (@pid,'quantity','12 quả/hộp'),
    (@pid,'durability','khá'), (@pid,'usage','tập luyện');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-AS20-77','Tốc độ 77',30), (@pid,'YNX-AS20-78','Tốc độ 78',28);

-- 4.3 Victor Gold No.1
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='victor'), (SELECT id FROM categories WHERE slug='cau-long-vu'),
    'Cầu lông Victor Gold No.1 (hộp 12 quả)', 'cau-victor-gold-no1',
    'Cầu lông vũ vịt chất lượng ổn định, giá hợp lý cho nhóm chơi phong trào.',
    520000, 480000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'material','lông vũ vịt'), (@pid,'speed','77'), (@pid,'quantity','12 quả/hộp'),
    (@pid,'durability','trung bình'), (@pid,'usage','phong trào');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'VIC-GN1-77','Tốc độ 77',40);

-- 4.4 Kumpoo KP-100
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='kumpoo'), (SELECT id FROM categories WHERE slug='cau-long-vu'),
    'Cầu lông Kumpoo KP-100 (hộp 12 quả)', 'cau-kumpoo-kp-100',
    'Cầu giá rẻ cho người mới tập, đủ dùng cho các buổi đánh nhẹ nhàng.',
    320000, 290000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'material','lông vũ vịt'), (@pid,'speed','76'), (@pid,'quantity','12 quả/hộp'),
    (@pid,'durability','thấp'), (@pid,'usage','tập luyện');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'KMP-KP100-76','Tốc độ 76',50);

-- 4.5 Yonex Mavis 350 (nhựa)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='cau-nhua'),
    'Cầu nhựa Yonex Mavis 350 (hộp 6 quả)', 'cau-nhua-yonex-mavis-350',
    'Cầu nhựa siêu bền, tiết kiệm chi phí — lựa chọn tốt cho tập luyện và chơi ngoài trời.',
    450000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'material','nylon'), (@pid,'speed','trung bình'), (@pid,'quantity','6 quả/hộp'),
    (@pid,'durability','rất cao'), (@pid,'usage','tập luyện');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-M350-WHT','Trắng',22), (@pid,'YNX-M350-YEL','Vàng',17);

-- 4.6 Li-Ning A+30 (nhựa)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='li-ning'), (SELECT id FROM categories WHERE slug='cau-nhua'),
    'Cầu nhựa Li-Ning A+30 (hộp 6 quả)', 'cau-nhua-li-ning-a30',
    'Cầu nhựa giá tốt, chịu lực đập tốt, phù hợp sân phong trào và người mới.',
    280000, 250000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'material','nylon'), (@pid,'speed','trung bình'), (@pid,'quantity','6 quả/hộp'),
    (@pid,'durability','cao'), (@pid,'usage','phong trào');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'LN-A30-WHT','Trắng',35);

-- =====================================================================
-- 5. TÚI & BALO
-- =====================================================================

-- 5.1 Yonex BA-92012 Backpack
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='balo-cau-long'),
    'Balo Yonex BA-92012', 'balo-yonex-ba-92012',
    'Balo cầu lông có ngăn đựng vợt riêng và ngăn giày thoáng khí, quai đeo êm vai.',
    1290000, 1150000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'capacity','2 vợt'), (@pid,'compartments','3 ngăn'), (@pid,'shoe_pocket','có'),
    (@pid,'material','polyester chống nước'), (@pid,'usage','đi tập hàng ngày');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-BA92012-BLK','Đen',12), (@pid,'YNX-BA92012-NVY','Xanh navy',8);

-- 5.2 Victor BR3021 Backpack
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='victor'), (SELECT id FROM categories WHERE slug='balo-cau-long'),
    'Balo Victor BR3021', 'balo-victor-br3021',
    'Balo gọn nhẹ, nhiều ngăn phụ, phù hợp mang vợt đi làm hoặc đi học.',
    890000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'capacity','2 vợt'), (@pid,'compartments','2 ngăn'), (@pid,'shoe_pocket','có'),
    (@pid,'material','polyester'), (@pid,'usage','đi tập hàng ngày');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'VIC-BR3021-BLK','Đen',14), (@pid,'VIC-BR3021-RED','Đỏ',6);

-- 5.3 Yonex Pro Racquet Bag 92026 (túi 6 vợt)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='tui-dung-vot'),
    'Túi vợt Yonex Pro 92026 (6 vợt)', 'tui-vot-yonex-pro-92026',
    'Túi thi đấu chuyên nghiệp chứa tới 6 vợt, có ngăn giữ nhiệt bảo vệ cước và khung vợt.',
    2190000, 1990000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'capacity','6 vợt'), (@pid,'compartments','3 ngăn'), (@pid,'thermal_lining','có'),
    (@pid,'material','polyester cao cấp'), (@pid,'usage','thi đấu');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-92026-BLK','Đen',7), (@pid,'YNX-92026-BLU','Xanh',5);

-- 5.4 Victor BR9612 (túi 3 vợt)
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='victor'), (SELECT id FROM categories WHERE slug='tui-dung-vot'),
    'Túi vợt Victor BR9612 (3 vợt)', 'tui-vot-victor-br9612',
    'Túi vợt 3 ngăn gọn nhẹ, dễ mang theo, phù hợp người chơi phong trào.',
    690000, 620000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'capacity','3 vợt'), (@pid,'compartments','2 ngăn'), (@pid,'thermal_lining','không'),
    (@pid,'material','polyester'), (@pid,'usage','phong trào');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'VIC-BR9612-BLK','Đen',16);

-- =====================================================================
-- 6. PHỤ KIỆN — CƯỚC, QUẤN CÁN, BẢO HỘ
-- =====================================================================

-- 6.1 Yonex BG65
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='cuoc-cang-vot'),
    'Cước căng vợt Yonex BG65', 'cuoc-yonex-bg65',
    'Cước bền nhất dòng phổ thông của Yonex, phù hợp người đánh mạnh hay đứt cước.',
    120000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gauge','0.70mm'), (@pid,'tension_range','20-27 lbs'), (@pid,'characteristic','bền'),
    (@pid,'length','10m'), (@pid,'level','beginner');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-BG65-WHT','Trắng',45), (@pid,'YNX-BG65-YEL','Vàng',38);

-- 6.2 Yonex Exbolt 65
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='cuoc-cang-vot'),
    'Cước căng vợt Yonex Exbolt 65', 'cuoc-yonex-exbolt-65',
    'Cước đàn hồi cao cho âm thanh đanh và lực đập tốt, dành cho người chơi trình độ khá.',
    190000, 170000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gauge','0.65mm'), (@pid,'tension_range','22-30 lbs'), (@pid,'characteristic','đàn hồi'),
    (@pid,'length','10m'), (@pid,'level','advanced');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-EB65-WHT','Trắng',20), (@pid,'YNX-EB65-BLK','Đen',15);

-- 6.3 Li-Ning No.1
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='li-ning'), (SELECT id FROM categories WHERE slug='cuoc-cang-vot'),
    'Cước căng vợt Li-Ning No.1', 'cuoc-li-ning-no1',
    'Cước giá tốt, cân bằng giữa độ bền và cảm giác đánh, hợp người chơi phong trào.',
    95000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gauge','0.68mm'), (@pid,'tension_range','20-26 lbs'), (@pid,'characteristic','cân bằng'),
    (@pid,'length','10m'), (@pid,'level','intermediate');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'LN-NO1-WHT','Trắng',30);

-- 6.4 Yonex AC102EX Super Grap
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='quan-can-vot'),
    'Quấn cán Yonex AC102EX Super Grap (3 cuốn)', 'quan-can-yonex-ac102ex',
    'Quấn cán bán chạy nhất của Yonex, độ bám tốt, thấm hút mồ hôi hiệu quả.',
    95000, 85000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'grip_type','quấn cán'), (@pid,'thickness','0.6mm'), (@pid,'material','PU'),
    (@pid,'quantity','3 cuốn'), (@pid,'absorption','tốt');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-AC102-BLK','Đen',60), (@pid,'YNX-AC102-WHT','Trắng',55),
    (@pid,'YNX-AC102-MIX','Nhiều màu',40);

-- 6.5 Yonex AC402 Towel Grip
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='quan-can-vot'),
    'Quấn cán khăn Yonex AC402', 'quan-can-khan-yonex-ac402',
    'Quấn cán vải khăn thấm hút cực tốt, phù hợp người ra nhiều mồ hôi tay.',
    85000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'grip_type','quấn cán khăn'), (@pid,'thickness','1.0mm'), (@pid,'material','cotton'),
    (@pid,'quantity','1 cuốn'), (@pid,'absorption','rất tốt');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-AC402-WHT','Trắng',35), (@pid,'YNX-AC402-BLU','Xanh',28);

-- 6.6 Victor GR262
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='victor'), (SELECT id FROM categories WHERE slug='quan-can-vot'),
    'Quấn cán Victor GR262 (3 cuốn)', 'quan-can-victor-gr262',
    'Quấn cán giá tốt, bề mặt nhám nhẹ chống trơn khi tay ướt.',
    75000, 65000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'grip_type','quấn cán'), (@pid,'thickness','0.6mm'), (@pid,'material','PU'),
    (@pid,'quantity','3 cuốn'), (@pid,'absorption','khá');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'VIC-GR262-MIX','Nhiều màu',48);

-- 6.7 Băng cổ tay Yonex AC489
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='bao-ho-the-thao'),
    'Băng cổ tay Yonex AC489 (đôi)', 'bang-co-tay-yonex-ac489',
    'Băng cổ tay thấm mồ hôi, giữ ấm khớp và hạn chế trượt tay khi cầm vợt.',
    150000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'body_part','cổ tay'), (@pid,'material','cotton co giãn'), (@pid,'quantity','2 chiếc'),
    (@pid,'support_level','nhẹ');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-AC489-BLK','Đen',25), (@pid,'YNX-AC489-WHT','Trắng',30);

-- 6.8 Bó gối LP 758
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='lp-support'), (SELECT id FROM categories WHERE slug='bao-ho-the-thao'),
    'Bó gối thể thao LP 758', 'bo-goi-lp-758',
    'Bó gối hỗ trợ khớp gối khi di chuyển và bật nhảy nhiều, giảm nguy cơ chấn thương.',
    320000, 280000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'body_part','đầu gối'), (@pid,'material','neoprene'), (@pid,'quantity','1 chiếc'),
    (@pid,'support_level','trung bình');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'LP-758-M','Size M',14), (@pid,'LP-758-L','Size L',11), (@pid,'LP-758-XL','Size XL',7);

-- =====================================================================
-- 7. TRANG PHỤC
-- =====================================================================

-- 7.1 Áo Yonex nam
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='ao-cau-long'),
    'Áo cầu lông Yonex 10488 Nam', 'ao-yonex-10488-nam',
    'Áo thi đấu nam chất liệu thoáng khí, công nghệ thoát ẩm nhanh, form vừa vặn.',
    890000, 790000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nam'), (@pid,'material','polyester thoáng khí'), (@pid,'fit','vừa vặn'),
    (@pid,'sleeve','ngắn tay'), (@pid,'usage','thi đấu');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-10488-M','Size M',18), (@pid,'YNX-10488-L','Size L',20), (@pid,'YNX-10488-XL','Size XL',12);

-- 7.2 Áo Li-Ning nữ
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='li-ning'), (SELECT id FROM categories WHERE slug='ao-cau-long'),
    'Áo cầu lông Li-Ning AAYS045 Nữ', 'ao-li-ning-aays045-nu',
    'Áo nữ dáng thể thao, vải co giãn 4 chiều, thoải mái khi vung tay.',
    650000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nữ'), (@pid,'material','polyester co giãn'), (@pid,'fit','ôm nhẹ'),
    (@pid,'sleeve','ngắn tay'), (@pid,'usage','tập luyện');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'LN-045-S','Size S',15), (@pid,'LN-045-M','Size M',17), (@pid,'LN-045-L','Size L',10);

-- 7.3 Quần Yonex nam
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='quan-vay'),
    'Quần cầu lông Yonex 15121 Nam', 'quan-yonex-15121-nam',
    'Quần short thể thao nam có túi đựng cầu, chất vải nhẹ và nhanh khô.',
    750000, NULL, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nam'), (@pid,'material','polyester nhanh khô'), (@pid,'fit','vừa vặn'),
    (@pid,'pocket','có túi đựng cầu'), (@pid,'usage','thi đấu');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-15121-M','Size M',16), (@pid,'YNX-15121-L','Size L',19), (@pid,'YNX-15121-XL','Size XL',9);

-- 7.4 Váy Victor nữ
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='victor'), (SELECT id FROM categories WHERE slug='quan-vay'),
    'Váy cầu lông Victor K-91300 Nữ', 'vay-victor-k-91300-nu',
    'Váy thể thao nữ có quần lót trong, thoải mái di chuyển và giữ dáng đẹp khi thi đấu.',
    690000, 620000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'gender','nữ'), (@pid,'material','polyester co giãn'), (@pid,'fit','ôm nhẹ'),
    (@pid,'lining','có quần lót trong'), (@pid,'usage','thi đấu');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'VIC-91300-S','Size S',12), (@pid,'VIC-91300-M','Size M',14), (@pid,'VIC-91300-L','Size L',8);

-- 7.5 Tất Yonex
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='yonex'), (SELECT id FROM categories WHERE slug='tat-the-thao'),
    'Tất cầu lông Yonex 19120 (3 đôi)', 'tat-yonex-19120',
    'Tất thể thao đệm dày phần gót và mũi, giảm phồng rộp khi di chuyển nhiều.',
    250000, 220000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'material','cotton pha'), (@pid,'cushion','đệm gót và mũi'), (@pid,'quantity','3 đôi'),
    (@pid,'height','cổ trung');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'YNX-19120-WHT','Trắng',32), (@pid,'YNX-19120-BLK','Đen',26);

-- 7.6 Tất Victor
INSERT INTO products (brand_id, category_id, name, slug, description, base_price, sale_price, status)
VALUES ((SELECT id FROM brands WHERE slug='victor'), (SELECT id FROM categories WHERE slug='tat-the-thao'),
    'Tất cầu lông Victor SK155', 'tat-victor-sk155',
    'Tất thể thao giá tốt, thoáng khí, co giãn ôm chân.',
    120000, 99000, 'ACTIVE');
SET @pid := LAST_INSERT_ID();
INSERT INTO product_attributes (product_id, attr_key, attr_value) VALUES
    (@pid,'material','cotton pha'), (@pid,'cushion','đệm gót'), (@pid,'quantity','1 đôi'),
    (@pid,'height','cổ ngắn');
INSERT INTO product_variants (product_id, sku, variant_name, stock_quantity) VALUES
    (@pid,'VIC-SK155-WHT','Trắng',44), (@pid,'VIC-SK155-BLK','Đen',39);
