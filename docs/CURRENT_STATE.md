# CURRENT_STATE.md

> **File này PHẢI được cập nhật sau mỗi task lớn** (xong 1 module, fix 1 bug đáng kể, hoàn thành
> 1 phase). Đọc [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) trước nếu chưa đọc.
>
> Cập nhật lần cuối: **2026-08-08** — sau khi hoàn thành Phase 2 (cart/order/payment) và tạo bộ
> tài liệu context này.

## Git — trạng thái nhánh

| Nhánh | Trạng thái | Nội dung |
|---|---|---|
| `main` | Chưa merge gì — vẫn là commit ban đầu (chỉ có `README.md` stub) | — |
| `phase-1-foundation` | Đã push lên `origin`, **chưa merge vào `main`** | Nền tảng: `common/`, `auth/`, `user/`, `catalog/`, Flyway V1–V8, `docs/API.md` |
| `phase-2-cart-order-payment` | Đã push lên `origin`, **branch hiện tại**, **chưa merge vào `main`** (dựa trên `phase-1-foundation`) | `cart/`, `order/`, `payment/` + refactor (`PriceCalculator`, `ImageResolver`, `PageResponse` chuyển sang `common.dto`) |

**Chưa có Pull Request nào được tạo trên GitHub** — cả 2 nhánh chỉ mới push, GitHub gợi ý link tạo
PR nhưng chưa dùng.

## Completed

### Phase 1 — Nền tảng (branch `phase-1-foundation`)
- [x] `common/`: `ApiResponse`/`ErrorBody`/`PageResponse` (envelope), `AppException`/`ErrorCode`/
      `GlobalExceptionHandler`, `SecurityConfig` (JWT + CORS + phân quyền theo path)
- [x] JWT: `JwtService`, `JwtAuthenticationFilter`, `UserPrincipal`, `CustomUserDetailsService`,
      `RestAuthEntryPoint`/`RestAccessDeniedHandler`
- [x] Module `auth`: register / login / refresh / logout
- [x] Module `user`: profile (get/update), address CRUD (kể cả logic tự-bỏ-default)
- [x] Module `catalog`: entity đầy đủ (Category/Brand/Product/ProductAttribute/ProductVariant/
      ProductImage), API đọc (`GET /products` filter+sort+phân trang, `GET /products/{slug}`,
      `GET /brands`, `GET /categories` dạng cây)
- [x] Flyway V1–V8 (schema đầy đủ + seed thương hiệu/danh mục + 8 sản phẩm mẫu)
- [x] Test thủ công end-to-end trên Docker MySQL/Redis thật — toàn bộ luồng auth, address CRUD,
      catalog filter/sort/detail, encoding UTF-8 tiếng Việt

### Phase 2 — Cart, Order, Payment (branch `phase-2-cart-order-payment`)
- [x] Module `cart`: add/update/remove/clear, kiểm tra tồn kho (422 nếu vượt kho)
- [x] Module `order`: checkout (khóa row tồn kho, snapshot giá/địa chỉ, sinh mã đơn), list,
      detail, cancel + hoàn kho
- [x] Module `payment`: `VNPayService` (build URL + verify chữ ký HMAC-SHA512),
      `PaymentService`/`PaymentController` (create/return/ipn), IPN idempotent
- [x] Refactor: `PriceCalculator`, `ImageResolver` (catalog/util) dùng chung giữa catalog/cart/
      order; `PageResponse` chuyển từ `catalog.dto` sang `common.dto`
- [x] Test thủ công end-to-end: checkout COD/VNPAY, rollback khi hết hàng giữa chừng, IPN
      idempotency, chữ ký sai bị từ chối, tự verify HMAC-SHA512 bằng `openssl` khớp code Java
- [x] Bug đã fix trong lúc test: `CartItem.id` trả `null` khi vừa thêm mới (dựa cascade thay vì
      save trực tiếp)

## In Progress

- Không có task nào đang dang dở trong code tại thời điểm viết tài liệu này.
- Vừa hoàn thành: bộ tài liệu context (`docs/PROJECT_CONTEXT.md`, `ARCHITECTURE.md`,
  `DATABASE.md`, cập nhật `API.md`, `DECISIONS.md`, `CURRENT_STATE.md`, `HANDOVER.md`,
  `CLAUDE.md` ở root).

## Not Started

- **Phase 3**: `review` (đánh giá sản phẩm), `media` (upload ảnh), `admin` (CRUD sản phẩm, quản
  lý đơn hàng, dashboard) — schema DB đã có (`reviews` table từ Flyway V5), chưa có code Java.
- **Phase 4**: module `ai` (gateway gọi AI Service), AI Service (Python, RAG) — schema
  `chat_sessions`/`chat_messages` đã có (Flyway V6), chưa có code Java lẫn AI Service.
- **Frontend React**: chưa bắt đầu, không nằm trong repo này.
- Merge 2 nhánh hiện tại vào `main` (chưa được yêu cầu/xác nhận).
- Redis: có cấu hình connection nhưng chưa dùng cho bất kỳ mục đích gì (cache, session, giỏ hàng).
- Job tự động hủy đơn `PENDING` quá hạn chưa thanh toán.
- Test VNPay với tài khoản sandbox thật (hiện chỉ verify thuật toán ký độc lập bằng `openssl`,
  chưa gọi API thật của VNPay vì chưa có `VNPAY_TMN_CODE`/`VNPAY_HASH_SECRET` thật).

## Current Issues

Không có bug đã biết nào còn tồn đọng trong code tại thời điểm viết tài liệu này. Bug phát hiện
trong lúc test (`GlobalExceptionHandler` không log exception, `LazyInitializationException` ở
`ProductService`, `CartItem.id` null) đều đã fix và verify lại.

## Blockers

- **VNPay sandbox thật**: cần đăng ký tài khoản merchant tại https://sandbox.vnpayment.vn để lấy
  `VNPAY_TMN_CODE` + `VNPAY_HASH_SECRET` thật rồi mới test được luồng thanh toán thật (hiện dùng
  giá trị test cục bộ, không phải chờ ai — chỉ là việc chưa làm, không phải bị chặn bởi ai khác).
- Không có blocker nào phụ thuộc vào người/hệ thống bên ngoài tại thời điểm này.

## Next Tasks (đề xuất, chưa xác nhận với người dùng)

1. Merge `phase-1-foundation` + `phase-2-cart-order-payment` vào `main` (cần xác nhận trước khi
   làm — đây là hành động ảnh hưởng lịch sử git chung).
2. Bắt đầu Phase 3: `review` module trước (đơn giản nhất, schema đã sẵn `reviews` table), sau đó
   `media` (upload ảnh — cần chọn nơi lưu trữ: local disk / S3 / MinIO, hiện CHƯA quyết định),
   cuối cùng `admin` (phụ thuộc `review`+`media` đã xong để có CRUD đầy đủ).
3. Hoặc: bắt đầu Phase 4 (AI/RAG) nếu ưu tiên nghiệp vụ đổi hướng — cần quyết định trước khi code
   (chọn vector DB, embedding model — xem ARCHITECTURE.md § RAG architecture, còn nhiều lựa chọn
   CHƯA chốt).

**Quan trọng:** Không tự ý chọn giữa (2) và (3) — hỏi người dùng trước khi bắt đầu task lớn tiếp
theo nếu chưa được chỉ định rõ.
