# HANDOVER.md

> Dùng file này để bắt đầu 1 conversation mới về project này. Đọc file này TRƯỚC, nó dẫn tới các
> file chi tiết khác khi cần. Không cần đọc lại toàn bộ lịch sử chat cũ — file này + các file
> `docs/*.md` khác là đủ context.
>
> **Cập nhật lần cuối:** 2026-08-08, sau khi hoàn thành Phase 2 (cart/order/payment) và tạo bộ
> tài liệu context. Nếu file này cũ hơn commit mới nhất trên branch đang làm việc, ưu tiên
> [CURRENT_STATE.md](CURRENT_STATE.md) (cập nhật thường xuyên hơn) và tự kiểm tra code thật.

## Project Summary

Backend Spring Boot cho website thương mại điện tử bán vợt cầu lông (Badminton Shop). Repo này
CHỈ chứa backend — frontend React ở repo riêng (chưa bắt đầu). Kế hoạch dài hạn: tích hợp chatbot
AI tư vấn chọn vợt bằng kỹ thuật RAG (chưa xây dựng, xem ARCHITECTURE.md).

Đọc thứ tự khi cần hiểu sâu hơn: [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) →
[ARCHITECTURE.md](ARCHITECTURE.md) → [DATABASE.md](DATABASE.md) → [API.md](API.md).

## Current Architecture (tóm tắt — chi tiết ở ARCHITECTURE.md)

- Spring Boot 3.3.5 + Java 21, package-by-feature (`auth/`, `user/`, `catalog/`, `cart/`,
  `order/`, `payment/`, mỗi package tự chứa `entity/repository/dto/mapper/service/controller/`).
- MySQL 8.4 qua Flyway (`ddl-auto=validate` — Hibernate KHÔNG tự sinh schema).
- JWT stateless auth (không session, không blacklist token).
- Mọi response bọc `ApiResponse<T>`; lỗi ném `AppException`, xử lý tập trung ở
  `GlobalExceptionHandler`.
- Redis: cấu hình sẵn, **chưa dùng trong code nào**.
- VNPay: tích hợp code hoàn chỉnh, **chưa test với tài khoản sandbox thật**.
- AI/RAG: **chưa code gì** — chỉ có thiết kế dự kiến trong ARCHITECTURE.md và schema DB rỗng
  (`chat_sessions`, `chat_messages` từ Flyway V6, không có entity Java).

## Completed Work

**Phase 1** (branch `phase-1-foundation`, đã push, chưa merge `main`): nền tảng `common/`,
`auth/`, `user/`, `catalog/` — xem [CURRENT_STATE.md § Completed](CURRENT_STATE.md#completed)
để biết đầy đủ danh sách.

**Phase 2** (branch `phase-2-cart-order-payment`, dựa trên Phase 1, đã push, chưa merge `main`):
`cart/`, `order/`, `payment/` (VNPay) — checkout có khóa row tồn kho, snapshot dữ liệu, IPN
idempotent. Chi tiết đầy đủ ở CURRENT_STATE.md.

Cả 2 phase đã **test thủ công end-to-end trên MySQL/Redis thật** (không chỉ compile) — phát hiện
và fix 3 bug thật trong quá trình test (xem DECISIONS.md/CURRENT_STATE.md nếu cần biết chi tiết
từng bug).

## Files Changed (theo commit)

```
72d0623 Initial commit                                        — README.md stub
d697975 Phase 1: nền tảng backend (auth, user, catalog)        — 78 file
e707509 Phase 2: giỏ hàng, đặt hàng, thanh toán VNPay           — 45 file
```

Chạy `git log --stat` hoặc `git diff <commit>..<commit>` để xem chi tiết nếu cần — không liệt kê
lại từng file ở đây vì dễ lỗi thời, git history là nguồn sự thật.

## Current Problems

Không có bug đã biết nào còn tồn đọng tại thời điểm bàn giao. Xem
[CURRENT_STATE.md § Current Issues](CURRENT_STATE.md#current-issues) để xác nhận vẫn đúng (file
đó cập nhật thường xuyên hơn file này).

## Important Decisions (đầy đủ ở DECISIONS.md — KHÔNG được tự ý đổi các decision `Accepted`)

Những quyết định dễ vi phạm nhất nếu không biết trước:

- **Schema chỉ đổi qua Flyway migration mới**, không sửa `V1`–`V8` đã áp dụng (ADR-003).
- **`payments` là 1-NHIỀU với `orders`** (không unique `order_id`) — cố ý, không phải thiếu sót
  (ADR-008).
- **Tồn kho chỉ sửa qua `findByIdForUpdate` (khóa row)**, không đọc-rồi-ghi thường (ADR-009).
- **`order_items`/`orders.shipping_address` là snapshot** — không join ngược lấy giá/địa chỉ
  "hiện tại" cho đơn cũ.
- **IPN là nguồn xác thực duy nhất** cập nhật trạng thái thanh toán, `return` URL chỉ hiển thị
  (ADR-011).
- **AI Service phải tách riêng khỏi Spring Boot**, dùng hybrid retrieval (ADR-006, ADR-007) —
  chưa code, nhưng thiết kế đã chốt.

## Next Task

Xem [CURRENT_STATE.md § Next Tasks](CURRENT_STATE.md#next-tasks-đề-xuất-chưa-xác-nhận-với-người-dùng).
Tóm tắt: chưa xác định giữa (a) merge 2 branch vào `main`, (b) bắt đầu Phase 3 (review/media/
admin), (c) bắt đầu Phase 4 (AI/RAG) — **phải hỏi người dùng trước khi tự chọn hướng đi tiếp**,
trừ khi họ đã nói rõ trong tin nhắn mở đầu conversation mới.

## Rules conversation mới phải tuân thủ

Toàn bộ quy tắc chi tiết nằm ở [CLAUDE.md](../CLAUDE.md) (root repo) — file đó là instruction
chính thức cho AI, đọc trước khi code bất cứ gì. Tóm tắt các điểm dễ quên nhất:

1. Đọc `docs/PROJECT_CONTEXT.md`, `docs/ARCHITECTURE.md`, `docs/CURRENT_STATE.md` trước khi bắt
   đầu code — không giả định kiến trúc/schema từ trí nhớ hoặc suy luận.
2. Không tự ý đổi kiến trúc hoặc schema DB đã thống nhất (xem DECISIONS.md) — cần ADR mới nếu
   thực sự phải đổi.
3. Kiểm tra code hiện có trước khi thêm — không tạo lại chức năng đã tồn tại (VD: đã có
   `PriceCalculator`, đừng viết lại logic tính giá hiệu lực ở nơi khác).
4. Ưu tiên sửa tối thiểu, không rewrite toàn bộ file/module trừ khi được yêu cầu rõ ràng.
5. Sau khi xong 1 task lớn: cập nhật `docs/CURRENT_STATE.md`; nếu có quyết định kiến trúc mới:
   thêm ADR vào `docs/DECISIONS.md`.
6. Nếu thiếu thông tin quan trọng để implement đúng (VD: chưa biết dùng vector DB nào cho RAG) —
   hỏi trước, không tự đoán rồi code.
7. Khi conversation dài, đề xuất cập nhật `docs/HANDOVER.md` rồi mở conversation mới thay vì tiếp
   tục trong 1 conversation quá dài.
