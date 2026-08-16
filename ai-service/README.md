# AI Service — Badminton Shop

Dịch vụ tư vấn cầu lông cho chatbot. FastAPI + OpenAI `gpt-4o-mini`, truy hồi sản phẩm trực
tiếp từ MySQL bằng tool calling (xem **ADR-021**).

Đây là service **nội bộ**: chỉ gateway Spring Boot gọi vào, không public ra internet. Vì vậy ở
đây không có xác thực người dùng — quyền truy cập phiên chat do gateway kiểm soát (ADR-006).

## Cách hoạt động

```
Khách hỏi
   │
   ▼
Spring Boot gateway  ── lưu chat_messages, lấy N lượt gần nhất làm ngữ cảnh
   │  POST /api/v1/rag/answer  {sessionId, message, history}
   ▼
AI Service
   │  1. Nạp taxonomy (danh mục/thương hiệu/thuộc tính có thật) vào system prompt
   │  2. gpt-4o-mini tự gọi tool search_products(...) với điều kiện nó suy ra
   │  3. Chạy truy vấn THẬT trên MySQL, đưa kết quả ngược lại cho model
   │  4. Model viết câu trả lời tiếng Việt dựa trên đúng dữ liệu đó
   ▼
{answer, productIds, tokenUsage}
   │
   ▼
Gateway đối chiếu lại productIds với DB (loại sản phẩm ẩn/không tồn tại) rồi trả cho client
```

Model **không thể bịa sản phẩm**: mọi thứ nó nói đều bắt nguồn từ kết quả truy vấn, và gateway
còn kiểm tra lại lần nữa trước khi hiển thị.

## Chạy

### Bằng Docker (khuyến nghị)

```bash
# Từ thư mục gốc repo. OPENAI_API_KEY phải có sẵn trong môi trường hoặc .env của repo.
docker compose up -d ai-service
curl http://localhost:8000/health
```

### Chạy trực tiếp (dev)

```bash
cd ai-service
pip install -r requirements.txt
cp .env.example .env      # rồi điền OPENAI_API_KEY
python -m uvicorn app.main:app --reload --port 8000
```

## Biến môi trường

| Biến | Mặc định | Ghi chú |
|---|---|---|
| `OPENAI_API_KEY` | *(bắt buộc)* | Thiếu thì service tự chạy **chế độ mock** |
| `OPENAI_MODEL` | `gpt-4o-mini` | |
| `MOCK_LLM` | `false` | Ép chạy mock kể cả khi có key |
| `DB_HOST` / `DB_PORT` | `localhost` / `3307` | Trong compose là `mysql` / `3306` |
| `DB_NAME` / `DB_USER` / `DB_PASSWORD` | `badminton_shop` / `root` / `secret` | Chỉ cần quyền ĐỌC |
| `MAX_PRODUCTS` | `4` | Số sản phẩm đính kèm 1 câu trả lời |
| `MAX_TOOL_ROUNDS` | `3` | Chặn vòng lặp tool calling |

**Chế độ mock**: không có `OPENAI_API_KEY` thì service vẫn chạy và vẫn truy hồi thật từ MySQL,
chỉ phần diễn đạt là mẫu cứng có gắn nhãn rõ ràng. Mục đích là để người khác clone repo vẫn dựng
được và xem toàn bộ luồng hoạt động. **Không dùng cho môi trường thật.**

## Endpoint

- `GET /health` — trạng thái, model đang dùng, có đang mock không.
- `POST /api/v1/rag/answer` — endpoint duy nhất gateway gọi. Hợp đồng phải khớp
  `com.badminton.shop.ai.client.dto.AiAnswerRequest/AiAnswerResponse` (ADR-018).

## Test

```bash
cd ai-service
pip install -r requirements-dev.txt
python -m pytest tests/ -v
```

Test chạy trên **MySQL thật** (dev), không mock — vì thứ dễ sai là chính câu SQL và cách dữ liệu
được gán vào bảng. Tự bỏ qua nếu không kết nối được DB. Hiện có 11 test cho tầng truy hồi, gồm
test hồi quy cho bug "giày size 42" (xem mục dưới). `llm.py` chưa có test.

## Lưu ý khi sửa

- Service này chỉ **ĐỌC** MySQL. Mọi thao tác ghi thuộc về Spring Boot.
- Cỡ giày/áo nằm ở `product_variants.variant_name`, **không** ở `product_attributes` — dùng
  tham số `variant` của `search_products`. Nhầm chỗ này sẽ khiến chatbot báo hết hàng oan.
- Lọc theo danh mục gốc phải gồm cả danh mục con (sản phẩm luôn gán vào danh mục lá) — đã xử lý
  trong `_category_ids_including_descendants`, cùng bản chất với ADR-020 ở backend.
- Taxonomy được nạp lại mỗi lượt hỏi, nên admin thêm danh mục/thương hiệu là model biết ngay,
  không cần khởi động lại service.
