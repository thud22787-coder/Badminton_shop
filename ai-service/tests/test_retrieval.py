"""
Test tầng truy hồi — chạy trên MySQL THẬT (dev), không mock.

Mock DB ở đây sẽ vô nghĩa: thứ dễ sai là chính câu SQL và cách dữ liệu được gán vào bảng
(vd: cỡ giày nằm ở product_variants chứ không phải product_attributes — bug đã xảy ra thật).
Test tự bỏ qua nếu không kết nối được DB, để không làm gãy CI ở môi trường chưa có MySQL.

Chạy:  cd ai-service && python -m pytest tests/ -v
"""
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from app.catalog import load_taxonomy, search_products  # noqa: E402
from app.config import load_settings  # noqa: E402


@pytest.fixture(scope="module")
def settings():
    s = load_settings()
    try:
        load_taxonomy(s)
    except Exception as exc:  # noqa: BLE001
        pytest.skip(f"Không kết nối được MySQL: {exc}")
    return s


def test_taxonomy_co_du_du_lieu_de_grounding(settings):
    """Thiếu taxonomy thì model sẽ bịa slug và mọi lần tìm đều ra rỗng."""
    tax = load_taxonomy(settings)
    assert len(tax["categories"]) > 0
    assert len(tax["brands"]) > 0
    assert "level" in tax["attributes"], "cần thuộc tính level để tư vấn theo trình độ"


def test_danh_muc_goc_gom_ca_danh_muc_con(settings):
    """Sản phẩm gán vào danh mục lá, nên lọc danh mục gốc phải ra >= danh mục lá (ADR-020)."""
    root = search_products(settings, category="giay-cau-long", limit=12)
    leaf = search_products(settings, category="giay-nam", limit=12)
    assert len(leaf) > 0
    assert len(root) >= len(leaf)


def test_slug_khong_ton_tai_tra_ve_rong(settings):
    """Phải rỗng chứ không được lờ bộ lọc đi và trả về toàn bộ catalog."""
    assert search_products(settings, category="danh-muc-khong-co-that") == []


def test_loc_khoang_gia_dung(settings):
    rows = search_products(settings, price_min=1_000_000, price_max=2_000_000, limit=12)
    assert rows, "phải có sản phẩm trong khoảng 1-2 triệu"
    assert all(1_000_000 <= r["price"] <= 2_000_000 for r in rows)


def test_gia_dung_theo_gia_khuyen_mai(settings):
    """Khách quan tâm giá phải trả, nên lọc ngân sách phải theo sale_price khi có."""
    rows = search_products(settings, limit=12)
    for r in rows:
        expected = r["sale_price"] if r["sale_price"] else r["base_price"]
        assert r["price"] == expected


def test_loc_theo_thuoc_tinh(settings):
    rows = search_products(settings, attributes={"level": "beginner"}, limit=12)
    assert rows
    assert all("beginner" in r["attributes"].get("level", "") for r in rows)


def test_tim_theo_co_giay_con_hang(settings):
    """
    Hồi quy cho bug thật: chatbot từng trả lời "shop chưa có giày size 42" trong khi kho còn
    3 mẫu, vì cỡ nằm ở product_variants.variant_name chứ không phải product_attributes.
    """
    rows = search_products(settings, category="giay-cau-long", variant="42", limit=12)
    assert rows, "phải tìm được giày size 42 đang còn hàng"
    for r in rows:
        assert any("42" in v for v in r["variants"]), f"{r['name']} không có phiên bản size 42"


def test_co_khong_ton_tai_tra_ve_rong(settings):
    assert search_products(settings, category="giay-cau-long", variant="99") == []


def test_ket_qua_kem_du_thong_tin_de_tu_van(settings):
    """Model cần thông số và phiên bản còn hàng, không chỉ tên với giá."""
    rows = search_products(settings, category="giay-cau-long", limit=3)
    assert rows
    assert rows[0]["attributes"], "thiếu thuộc tính thì model không giải thích được vì sao hợp"
    assert "variants" in rows[0]


def test_hang_con_ton_duoc_uu_tien_len_truoc(settings):
    rows = search_products(settings, limit=12)
    stocks = [r["stock"] > 0 for r in rows]
    # Đã còn hàng thì không được xếp sau hàng đã hết.
    assert stocks == sorted(stocks, reverse=True)


def test_dieu_kien_chong_nhau_tra_ve_rong(settings):
    assert search_products(settings, brand="yonex", price_max=1000) == []
