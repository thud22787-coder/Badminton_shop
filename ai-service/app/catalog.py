"""
Truy hồi sản phẩm TRỰC TIẾP từ MySQL (ADR-021 — thay cho Qdrant ở ADR-017).

Vì sao không dùng vector search: catalog chỉ ~40 sản phẩm và câu hỏi của khách hầu hết quy
về các ràng buộc RÕ RÀNG (ngành hàng, thương hiệu, ngân sách, trình độ, lối chơi) — những thứ
đã nằm sẵn trong cột và trong bảng product_attributes. Lọc chính xác cho kết quả đúng hơn tìm
tương đồng ngữ nghĩa ở quy mô này, mà không phải nuôi thêm vector DB lẫn pipeline embedding.

Service này chỉ ĐỌC. Mọi thao tác ghi vẫn thuộc về Spring Boot (ADR-006).
"""
import logging
from typing import Any, Dict, List, Optional

import pymysql

from .config import Settings

log = logging.getLogger(__name__)


def _connect(settings: Settings) -> pymysql.connections.Connection:
    return pymysql.connect(
        host=settings.db_host,
        port=settings.db_port,
        user=settings.db_user,
        password=settings.db_password,
        database=settings.db_name,
        charset="utf8mb4",
        cursorclass=pymysql.cursors.DictCursor,
        autocommit=True,
    )


def load_taxonomy(settings: Settings) -> Dict[str, Any]:
    """
    Danh mục, thương hiệu và các thuộc tính đang thực sự có trong DB.

    Được nhét vào system prompt để model chỉ dùng slug/giá trị CÓ THẬT khi gọi tool — nếu không
    nó sẽ bịa ra slug kiểu "vot-yonex-cao-cap" và mọi lần tìm đều ra rỗng.
    """
    with _connect(settings) as conn, conn.cursor() as cur:
        cur.execute("SELECT id, name, slug, parent_id FROM categories ORDER BY sort_order, id")
        categories = cur.fetchall()

        cur.execute("SELECT name, slug FROM brands ORDER BY name")
        brands = cur.fetchall()

        # Chỉ lấy thuộc tính của sản phẩm còn bán, và bỏ những giá trị quá tản mạn
        # (vd: trọng lượng "310g") — chúng không dùng để lọc, chỉ làm phình prompt.
        cur.execute(
            """
            SELECT pa.attr_key, pa.attr_value, COUNT(*) AS n
            FROM product_attributes pa
            JOIN products p ON p.id = pa.product_id
            WHERE p.status = 'ACTIVE'
            GROUP BY pa.attr_key, pa.attr_value
            HAVING n >= 2
            ORDER BY pa.attr_key, n DESC
            """
        )
        attribute_rows = cur.fetchall()

    attributes: Dict[str, List[str]] = {}
    for row in attribute_rows:
        attributes.setdefault(row["attr_key"], []).append(row["attr_value"])

    return {"categories": categories, "brands": brands, "attributes": attributes}


def _category_ids_including_descendants(
    cur: "pymysql.cursors.DictCursor", slug: str
) -> List[int]:
    """
    Khai triển danh mục gốc ra toàn bộ con cháu.

    Sản phẩm luôn gán vào danh mục lá, nên lọc đúng slug "giay-cau-long" sẽ ra rỗng —
    cùng bản chất với lỗi đã sửa ở backend (ADR-020).
    """
    cur.execute("SELECT id, parent_id FROM categories")
    rows = cur.fetchall()
    children: Dict[Optional[int], List[int]] = {}
    for row in rows:
        children.setdefault(row["parent_id"], []).append(row["id"])

    cur.execute("SELECT id FROM categories WHERE slug = %s", (slug,))
    start = cur.fetchone()
    if not start:
        return []

    result: List[int] = []
    pending = [start["id"]]
    while pending:
        current = pending.pop()
        if current in result:
            continue
        result.append(current)
        pending.extend(children.get(current, []))
    return result


def search_products(
    settings: Settings,
    query: Optional[str] = None,
    category: Optional[str] = None,
    brand: Optional[str] = None,
    price_min: Optional[float] = None,
    price_max: Optional[float] = None,
    attributes: Optional[Dict[str, str]] = None,
    variant: Optional[str] = None,
    limit: int = 6,
) -> List[Dict[str, Any]]:
    """Tìm sản phẩm còn bán theo các ràng buộc model trích ra từ câu hỏi của khách."""
    limit = max(1, min(int(limit or 6), 12))

    where = ["p.status = 'ACTIVE'"]
    params: List[Any] = []

    if query:
        # Khách hỏi tiếng Việt tự do nên khớp cả tên lẫn mô tả.
        where.append("(p.name LIKE %s OR p.description LIKE %s)")
        params += [f"%{query}%", f"%{query}%"]

    if brand:
        where.append("b.slug = %s")
        params.append(brand)

    if variant:
        # Cỡ giày/áo và màu nằm ở product_variants.variant_name, KHÔNG phải product_attributes.
        # Thiếu điều kiện này thì hỏi "có giày size 42 không" sẽ bị trả lời là không có,
        # dù trong kho vẫn còn — mất khách oan.
        where.append(
            "EXISTS (SELECT 1 FROM product_variants pv WHERE pv.product_id = p.id "
            "AND pv.variant_name LIKE %s AND pv.stock_quantity > 0)"
        )
        params.append(f"%{variant}%")

    # Giá hiển thị là giá sau khuyến mãi, nên lọc ngân sách phải theo giá đó.
    effective_price = "COALESCE(p.sale_price, p.base_price)"
    if price_min is not None:
        where.append(f"{effective_price} >= %s")
        params.append(price_min)
    if price_max is not None:
        where.append(f"{effective_price} <= %s")
        params.append(price_max)

    with _connect(settings) as conn, conn.cursor() as cur:
        if category:
            category_ids = _category_ids_including_descendants(cur, category)
            if not category_ids:
                # Slug không tồn tại -> không có gì khớp. Trả rỗng thay vì lờ bộ lọc đi,
                # để model biết là tìm hụt và thử lại với slug khác.
                return []
            placeholders = ",".join(["%s"] * len(category_ids))
            where.append(f"p.category_id IN ({placeholders})")
            params += category_ids

        if attributes:
            # Mỗi cặp key/value là một điều kiện TỒN TẠI riêng -> sản phẩm phải thỏa TẤT CẢ.
            for key, value in attributes.items():
                where.append(
                    "EXISTS (SELECT 1 FROM product_attributes pa "
                    "WHERE pa.product_id = p.id AND pa.attr_key = %s AND pa.attr_value LIKE %s)"
                )
                params += [key, f"%{value}%"]

        sql = f"""
            SELECT p.id, p.name, p.slug, p.description,
                   p.base_price, p.sale_price, p.rating_avg, p.rating_count,
                   b.name AS brand_name, c.name AS category_name,
                   COALESCE(SUM(v.stock_quantity), 0) AS stock
            FROM products p
            JOIN brands b ON b.id = p.brand_id
            JOIN categories c ON c.id = p.category_id
            LEFT JOIN product_variants v ON v.product_id = p.id
            WHERE {' AND '.join(where)}
            GROUP BY p.id, p.name, p.slug, p.description,
                     p.base_price, p.sale_price, p.rating_avg, p.rating_count,
                     b.name, c.name
            ORDER BY (COALESCE(SUM(v.stock_quantity), 0) > 0) DESC,
                     p.rating_avg DESC, p.rating_count DESC, p.id
            LIMIT %s
        """
        cur.execute(sql, params + [limit])
        products = cur.fetchall()

        if not products:
            return []

        # Kèm thuộc tính để model tư vấn được "vì sao hợp với bạn", không chỉ đọc tên và giá.
        ids = [p["id"] for p in products]
        placeholders = ",".join(["%s"] * len(ids))
        cur.execute(
            f"SELECT product_id, attr_key, attr_value FROM product_attributes "
            f"WHERE product_id IN ({placeholders})",
            ids,
        )
        attrs_by_product: Dict[int, Dict[str, str]] = {}
        for row in cur.fetchall():
            attrs_by_product.setdefault(row["product_id"], {})[row["attr_key"]] = row["attr_value"]

        # Chỉ lấy biến thể CÒN HÀNG: model tư vấn cỡ nào là khách mua được cỡ đó ngay.
        cur.execute(
            f"SELECT product_id, variant_name FROM product_variants "
            f"WHERE product_id IN ({placeholders}) AND stock_quantity > 0 "
            f"ORDER BY product_id, variant_name",
            ids,
        )
        variants_by_product: Dict[int, List[str]] = {}
        for row in cur.fetchall():
            variants_by_product.setdefault(row["product_id"], []).append(row["variant_name"])

    for product in products:
        product["price"] = float(product["sale_price"] or product["base_price"])
        product["base_price"] = float(product["base_price"])
        product["sale_price"] = float(product["sale_price"]) if product["sale_price"] else None
        product["rating_avg"] = float(product["rating_avg"] or 0)
        product["stock"] = int(product["stock"])
        product["attributes"] = attrs_by_product.get(product["id"], {})
        product["variants"] = variants_by_product.get(product["id"], [])
        # Mô tả dài làm phình prompt mà không thêm thông tin để chọn.
        if product.get("description"):
            product["description"] = product["description"][:200]

    return products
