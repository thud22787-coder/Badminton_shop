"""
Vòng lặp hội thoại với OpenAI (gpt-4o-mini) dùng tool calling.

Model tự quyết định gọi `search_products` với điều kiện nào, ta thực thi truy vấn thật trên
MySQL rồi đưa kết quả ngược lại cho model viết câu trả lời. Nhờ vậy model không bao giờ tự bịa
sản phẩm — mọi thứ nó nói đều bắt nguồn từ dữ liệu vừa lấy ra khỏi DB.
"""
import json
import logging
from typing import Any, Dict, List, Optional, Tuple

from .catalog import search_products
from .config import Settings
from .prompts import SEARCH_TOOL, build_system_prompt

log = logging.getLogger(__name__)

# Java gửi role dạng "USER"/"ASSISTANT"; OpenAI cần "user"/"assistant".
_ROLE_MAP = {"USER": "user", "ASSISTANT": "assistant"}


def _to_openai_messages(system_prompt: str, history, message: str) -> List[Dict[str, Any]]:
    messages: List[Dict[str, Any]] = [{"role": "system", "content": system_prompt}]
    for turn in history:
        role = _ROLE_MAP.get(turn.role.upper())
        # Bỏ qua role lạ thay vì để OpenAI trả 400 làm hỏng cả câu trả lời.
        if role and turn.content:
            messages.append({"role": role, "content": turn.content})
    messages.append({"role": "user", "content": message})
    return messages


def _compact_for_model(product: Dict[str, Any]) -> Dict[str, Any]:
    """Rút gọn bản ghi trước khi đưa vào prompt — bớt token, giữ đủ thứ để tư vấn."""
    return {
        "id": product["id"],
        "ten": product["name"],
        "thuong_hieu": product["brand_name"],
        "danh_muc": product["category_name"],
        "gia": int(product["price"]),
        "gia_goc": int(product["base_price"]) if product["sale_price"] else None,
        "danh_gia": product["rating_avg"],
        "con_hang": product["stock"] > 0,
        # Cỡ/màu còn hàng — để model trả lời được "có size 42 không".
        "phien_ban_con_hang": product.get("variants", []),
        "thong_so": product["attributes"],
        "mo_ta": product.get("description"),
    }


def answer_with_tools(
    settings: Settings, message: str, history
) -> Tuple[str, List[int], Optional[int]]:
    """
    Trả về (câu trả lời, danh sách productId, số token đã dùng).

    productId là các sản phẩm ĐÃ TRUY HỒI được trong phiên trả lời này, xếp theo thứ hạng
    truy vấn. Gateway sẽ đối chiếu lại với DB lần nữa trước khi trả cho client (ADR-006).
    """
    from openai import OpenAI  # import trong hàm để chế độ mock không cần cài SDK

    client = OpenAI(api_key=settings.openai_api_key)

    # Nạp taxonomy mỗi lượt để admin thêm danh mục/thương hiệu là model biết ngay,
    # không phải khởi động lại service.
    from .catalog import load_taxonomy

    system_prompt = build_system_prompt(load_taxonomy(settings))
    messages = _to_openai_messages(system_prompt, history, message)

    retrieved: List[Dict[str, Any]] = []
    total_tokens = 0

    for _ in range(settings.max_tool_rounds):
        response = client.chat.completions.create(
            model=settings.openai_model,
            messages=messages,
            tools=[SEARCH_TOOL],
            temperature=0.3,
        )
        if response.usage:
            total_tokens += response.usage.total_tokens

        choice = response.choices[0].message
        if not choice.tool_calls:
            answer = (choice.content or "").strip()
            product_ids = [p["id"] for p in retrieved][: settings.max_products]
            return answer, product_ids, total_tokens or None

        messages.append(choice.model_dump(exclude_none=True))

        for tool_call in choice.tool_calls:
            try:
                args = json.loads(tool_call.function.arguments or "{}")
            except json.JSONDecodeError:
                log.warning("Tham số tool không phải JSON hợp lệ: %s", tool_call.function.arguments)
                args = {}

            results = search_products(
                settings,
                query=args.get("query"),
                category=args.get("category"),
                brand=args.get("brand"),
                price_min=args.get("price_min"),
                price_max=args.get("price_max"),
                attributes=args.get("attributes"),
                variant=args.get("variant"),
                limit=args.get("limit", 6),
            )

            # Giữ thứ tự truy hồi, không thêm trùng khi model tìm nhiều lần.
            seen = {p["id"] for p in retrieved}
            retrieved.extend(p for p in results if p["id"] not in seen)

            messages.append(
                {
                    "role": "tool",
                    "tool_call_id": tool_call.id,
                    "content": json.dumps(
                        [_compact_for_model(p) for p in results], ensure_ascii=False
                    ),
                }
            )

    # Hết số vòng cho phép mà model vẫn đòi tìm tiếp — chốt bằng một lượt không có tool
    # để luôn trả về câu trả lời cho khách, thay vì báo lỗi.
    final = client.chat.completions.create(
        model=settings.openai_model,
        messages=messages,
        temperature=0.3,
    )
    if final.usage:
        total_tokens += final.usage.total_tokens

    answer = (final.choices[0].message.content or "").strip()
    return answer, [p["id"] for p in retrieved][: settings.max_products], total_tokens or None


def answer_mock(settings: Settings, message: str, history) -> Tuple[str, List[int], Optional[int]]:
    """
    Trả lời không cần LLM — dùng khi chưa cấu hình OPENAI_API_KEY.

    Vẫn chạy truy hồi thật để kiểm chứng được toàn bộ đường đi gateway -> MySQL -> phản hồi;
    chỉ phần diễn đạt là mẫu cứng. KHÔNG dùng cho môi trường thật.
    """
    products = search_products(settings, query=message.strip() or None, limit=settings.max_products)
    if not products:
        products = search_products(settings, limit=settings.max_products)

    if not products:
        return ("Xin lỗi, hiện shop chưa tìm được sản phẩm phù hợp với yêu cầu của bạn.", [], None)

    lines = [
        f"- {p['name']} ({p['brand_name']}) — {int(p['price']):,}đ".replace(",", ".")
        for p in products
    ]
    answer = (
        "[CHẾ ĐỘ THỬ NGHIỆM — chưa cấu hình OPENAI_API_KEY nên đây không phải câu trả lời của AI]\n"
        f"Một vài sản phẩm liên quan tới \"{message.strip()}\":\n" + "\n".join(lines)
    )
    return answer, [p["id"] for p in products], None


def generate_answer(
    settings: Settings, message: str, history
) -> Tuple[str, List[int], Optional[int]]:
    if settings.mock_llm:
        return answer_mock(settings, message, history)
    return answer_with_tools(settings, message, history)
