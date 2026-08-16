-- =====================================================================
-- V7 — Seed dữ liệu tham chiếu: thương hiệu & danh mục vợt phổ biến
-- Chỉ dữ liệu "reference" ổn định. KHÔNG seed dữ liệu test ở đây.
-- =====================================================================

INSERT INTO brands (name, slug, description) VALUES
    ('Yonex',  'yonex',  'Thương hiệu vợt cầu lông Nhật Bản hàng đầu.'),
    ('Victor', 'victor', 'Thương hiệu vợt cầu lông Đài Loan.'),
    ('Li-Ning','li-ning','Thương hiệu thể thao Trung Quốc.'),
    ('Mizuno', 'mizuno', 'Thương hiệu thể thao Nhật Bản.');

INSERT INTO categories (name, slug, parent_id, sort_order) VALUES
    ('Vợt cầu lông', 'vot-cau-long', NULL, 1);

SET @root := (SELECT id FROM categories WHERE slug = 'vot-cau-long');

INSERT INTO categories (name, slug, parent_id, sort_order) VALUES
    ('Vợt tấn công',    'vot-tan-cong',    @root, 1),
    ('Vợt phòng thủ',   'vot-phong-thu',   @root, 2),
    ('Vợt công thủ toàn diện', 'vot-toan-dien', @root, 3),
    ('Vợt cho người mới', 'vot-nguoi-moi', @root, 4);
