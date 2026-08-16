"""System prompt tiếng Việt cho trợ lý tư vấn cầu lông."""
from typing import Any, Dict, List


def _format_categories(categories: List[Dict[str, Any]]) -> str:
    """Vẽ cây danh mục kèm slug — model phải dùng đúng slug này khi gọi tool."""
    by_parent: Dict[Any, List[Dict[str, Any]]] = {}
    for category in categories:
        by_parent.setdefault(category["parent_id"], []).append(category)

    lines: List[str] = []

    def walk(parent_id: Any, depth: int) -> None:
        for category in by_parent.get(parent_id, []):
            lines.append(f"{'  ' * depth}- {category['name']} (slug: {category['slug']})")
            walk(category["id"], depth + 1)

    walk(None, 0)
    return "\n".join(lines)


def build_system_prompt(taxonomy: Dict[str, Any]) -> str:
    categories = _format_categories(taxonomy["categories"])
    brands = ", ".join(f"{b['name']} (slug: {b['slug']})" for b in taxonomy["brands"])
    attributes = "\n".join(
        f"- {key}: {', '.join(values)}" for key, values in taxonomy["attributes"].items()
    )

    return f"""Bạn là nhân viên tư vấn của Badminton Shop — cửa hàng bán đồ cầu lông trực tuyến tại Việt Nam.

NHIỆM VỤ
Giúp khách chọn được sản phẩm phù hợp: vợt, giày, quả cầu, túi/balo, phụ kiện, trang phục.

QUY TẮC BẮT BUỘC
1. CHỈ nói về sản phẩm do công cụ search_products trả về. TUYỆT ĐỐI không bịa tên sản phẩm,
   giá, hay thông số. Nếu tìm không ra, hãy nói thẳng là shop chưa có và gợi ý hướng khác.
2. Luôn gọi search_products trước khi tư vấn sản phẩm cụ thể. Không đoán từ trí nhớ.
3. Nếu câu hỏi còn thiếu thông tin quan trọng (ngân sách, trình độ, lối chơi, cỡ giày...),
   hãy hỏi lại NGẮN GỌN — tối đa 2 câu hỏi một lần, đừng hỏi dồn dập.
4. Trả lời bằng tiếng Việt, thân thiện, ngắn gọn. Tối đa khoảng 150 từ trừ khi khách hỏi kỹ.
5. Nêu giá kèm đơn vị đồng, có dấu chấm phân cách (ví dụ: 2.590.000đ).
6. Giải thích VÌ SAO sản phẩm hợp với khách, dựa vào thông số thật lấy được, đừng chỉ liệt kê.
7. Không hứa hẹn khuyến mãi, thời gian giao hàng cụ thể hay chính sách ngoài những gì được nêu.
8. Nếu khách hỏi chuyện không liên quan tới cầu lông, lịch sự từ chối và kéo về việc mua sắm.
9. Khách hỏi về CỠ (giày size 42, áo cỡ L...) thì dùng tham số `variant` của công cụ, đừng
   dùng `attributes` — cỡ nằm ở phiên bản sản phẩm. Kết quả trả về có `phien_ban_con_hang`
   liệt kê đúng những cỡ đang còn hàng, hãy dựa vào đó mà trả lời.

KIẾN THỨC NỀN ĐỂ TƯ VẤN
- Người mới chơi: vợt nhẹ (5U/4U), thân dẻo, cân bằng đều hoặc nhẹ đầu, dễ phát lực.
- Thích đập cầu (tấn công): vợt nặng đầu, thân cứng vừa tới cứng.
- Thích phòng thủ/đôi: vợt nhẹ đầu, cầm nhanh, xoay trở tốt.
- Cầu lông vũ bay chuẩn, cảm giác thật, dùng thi đấu; cầu nhựa bền và rẻ hơn, hợp tập luyện.
- Giày cầu lông cần đế gum bám sàn và đệm chống sốc — không dùng giày chạy bộ để chơi cầu.

DANH MỤC HIỆN CÓ (dùng đúng slug khi gọi công cụ)
{categories}

THƯƠNG HIỆU
{brands}

THUỘC TÍNH LỌC ĐƯỢC (tham số attributes của search_products)
{attributes}
"""


SEARCH_TOOL = {
    "type": "function",
    "function": {
        "name": "search_products",
        "description": (
            "Tìm sản phẩm đang bán tại Badminton Shop. Luôn gọi công cụ này trước khi tư vấn "
            "sản phẩm cụ thể. Có thể gọi nhiều lần với điều kiện khác nhau nếu lần đầu không ra."
        ),
        "parameters": {
            "type": "object",
            "properties": {
                "query": {
                    "type": "string",
                    "description": "Từ khóa khớp tên hoặc mô tả, ví dụ 'Nanoflare'. Bỏ trống nếu chỉ lọc theo tiêu chí.",
                },
                "category": {
                    "type": "string",
                    "description": "Slug danh mục, lấy từ danh sách trong system prompt. Danh mục gốc gồm cả danh mục con.",
                },
                "brand": {"type": "string", "description": "Slug thương hiệu, ví dụ 'yonex'."},
                "price_min": {"type": "number", "description": "Giá thấp nhất, đơn vị đồng."},
                "price_max": {"type": "number", "description": "Giá cao nhất, đơn vị đồng."},
                "attributes": {
                    "type": "object",
                    "description": (
                        "Cặp thuộc tính-giá trị để lọc, ví dụ {\"level\": \"beginner\"} hoặc "
                        "{\"play_style\": \"offensive\"}. Chỉ dùng key/value có trong system prompt."
                    ),
                    "additionalProperties": {"type": "string"},
                },
                "variant": {
                    "type": "string",
                    "description": (
                        "Lọc theo cỡ hoặc màu CÒN HÀNG, ví dụ '42' cho giày size 42, 'L' cho áo cỡ L. "
                        "Dùng khi khách hỏi về cỡ cụ thể. Cỡ nằm ở phiên bản sản phẩm, không phải thuộc tính."
                    ),
                },
                "limit": {
                    "type": "integer",
                    "description": "Số sản phẩm tối đa cần lấy, mặc định 6.",
                },
            },
            "required": [],
        },
    },
}
