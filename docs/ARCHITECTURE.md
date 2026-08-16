# ARCHITECTURE.md

> Đọc [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) trước nếu chưa đọc.

## System Architecture

```mermaid
flowchart LR
    subgraph Client
        FE[React SPA<br/>repo riêng — chưa bắt đầu]
    end

    subgraph Backend["Spring Boot Backend (repo này)"]
        API[REST API<br/>/api/v1/**]
        SEC[Spring Security<br/>JWT Filter]
        SVC[Service layer]
        REPO[Spring Data JPA<br/>Repositories]
    end

    DB[(MySQL 8.4)]
    REDIS[(Redis 7<br/>đã cấu hình, CHƯA dùng trong code)]
    VNPAY[VNPay Gateway<br/>sandbox]
    AISVC[AI Service<br/>Python — CHƯA XÂY DỰNG]

    FE -->|HTTPS JSON| API
    API --> SEC --> SVC --> REPO --> DB
    SVC -.->|cấu hình sẵn, chưa dùng| REDIS
    SVC <-->|build URL / IPN webhook| VNPAY
    API -.->|dự kiến Phase 4| AISVC
```

**Trạng thái thực tế của từng thành phần** (quan trọng — đừng giả định thứ chưa tồn tại):

| Thành phần | Trạng thái |
|---|---|
| Spring Boot REST API | ✅ Đang chạy, Phase 1+2 hoàn thành |
| MySQL + Flyway | ✅ Schema V1–V8 đã áp dụng |
| Redis | ⚠️ Dependency + connection config có trong `pom.xml`/`application.yml`, **không có code nào dùng Redis** (không cache, không lưu session/cart ở Redis — giỏ hàng lưu thẳng MySQL) |
| VNPay | ✅ Code hoàn chỉnh (build URL, verify chữ ký), **chưa test với tài khoản sandbox thật** — chỉ verify thuật toán bằng cách tự tính chữ ký độc lập |
| React frontend | ❌ Chưa bắt đầu, không có trong repo này |
| AI Service (RAG) | ❌ Chưa bắt đầu — mục "AI chatbot architecture" bên dưới là **thiết kế dự kiến**, không phải hiện trạng |

## Frontend Architecture

Chưa tồn tại trong repo này. Theo kế hoạch ban đầu: React SPA (Vite), gọi REST API qua
`/api/v1/**`, xác thực bằng JWT lưu phía client (localStorage hoặc memory + refresh flow),
CORS đã cấu hình sẵn ở backend (`app.cors.allowed-origins`, mặc định `http://localhost:5173`).

## Backend Architecture

**Package-by-feature**, không phải package-by-layer. Mỗi module nghiệp vụ là 1 package con của
`com.badminton.shop`, tự chứa `entity/ repository/ dto/ mapper/ service/ controller/`:

```
com.badminton.shop
├── common/          # nền tảng dùng chung — KHÔNG chứa logic nghiệp vụ
│   ├── config/      # SecurityConfig
│   ├── dto/         # ApiResponse, ErrorBody, PageResponse (dùng chung nhiều module)
│   ├── exception/   # AppException, ErrorCode, GlobalExceptionHandler
│   ├── security/    # JwtService, JwtAuthenticationFilter, UserPrincipal, ...
│   └── web/         # PingController (health check)
├── auth/            # register/login/refresh/logout — KHÔNG có entity riêng, dùng User của module user
├── user/            # entity User, Address; profile + address CRUD
├── catalog/         # entity Category/Brand/Product/ProductAttribute/ProductVariant/ProductImage
│                     # + util/ (PriceCalculator, ImageResolver) dùng chung cho cart/order
├── cart/            # entity Cart, CartItem
├── order/           # entity Order, OrderItem, OrderStatus, ShippingAddressSnapshot
├── payment/         # entity Payment; VNPayService (thuật toán), PaymentService (nghiệp vụ)
├── review/          # ❌ chưa code (Phase 3)
├── media/           # ❌ chưa code (Phase 3)
├── admin/           # ❌ chưa code (Phase 3)
└── ai/              # ✅ gateway đã code (Phase 4) — AI Service Python vẫn CHƯA có
```

**Luồng 1 request điển hình:**
`Controller` → validate `@Valid` DTO → `Service` (`@Transactional`) → `Repository` (Spring Data
JPA) → `Entity` → map sang response DTO (static method `XxxResponse.from(entity)` hoặc
`XxxMapper` component cho logic phức tạp hơn) → bọc trong `ApiResponse<T>`.

**Quy ước đã thống nhất** (không tự ý đổi — xem [DECISIONS.md](DECISIONS.md)):
- Response luôn qua `ApiResponse<T>` (`common.dto.ApiResponse`).
- Lỗi nghiệp vụ ném `AppException` (có `ErrorCode`), không trả lỗi thủ công trong controller.
- `GlobalExceptionHandler` là nơi DUY NHẤT convert exception → HTTP response.
- Lấy user đang đăng nhập trong controller: `@AuthenticationPrincipal UserPrincipal principal`.
- Entity có quan hệ `LAZY` cần map sang DTO trong cùng transaction → service method phải có
  `@Transactional(readOnly = true)`, nếu không sẽ `LazyInitializationException` (đã xảy ra thật ở
  `ProductService`, xem lịch sử — bug đã fix).
- Mapping entity↔DTO: viết tay bằng static factory method (`Response.from(entity)`) hoặc
  `@Component` mapper (`ProductMapper`, `OrderMapper`) khi logic phức tạp (VD: chọn ảnh đại
  diện, tính giá hiệu lực). **MapStruct có trong `pom.xml` nhưng chưa được dùng ở đâu cả** — nếu
  dùng MapStruct cho module mới, đó là thay đổi cách làm cần ghi vào DECISIONS.md trước.

## Database Architecture

Xem chi tiết đầy đủ tại [DATABASE.md](DATABASE.md). Tóm tắt: MySQL 8.4, quản lý qua Flyway
(`src/main/resources/db/migration/V1..V8`), `ddl-auto=validate` (Hibernate chỉ kiểm tra khớp,
không tự sinh schema).

## Authentication

**JWT stateless**, không dùng session. Chi tiết:

- `common/security/JwtService`: sinh/verify access token (`accessTokenExpiration`, mặc định
  3600s) và refresh token (`refreshTokenExpiration`, mặc định 2,592,000s = 30 ngày). Thuật toán
  HMAC (HS384 theo header JWT thực tế sinh ra), secret từ `app.jwt.secret` (biến môi trường
  `JWT_SECRET`, tối thiểu 32 bytes).
- `common/security/JwtAuthenticationFilter`: đọc header `Authorization: Bearer <token>`, verify,
  nạp `UserPrincipal` vào `SecurityContextHolder`. Đặt trước `UsernamePasswordAuthenticationFilter`.
- `common/security/UserPrincipal`: implements `UserDetails`, bọc entity `User`, map `role` thành
  `ROLE_<CUSTOMER|STAFF|ADMIN>`.
- `common/config/SecurityConfig`: định nghĩa phân quyền theo path — 🔓 public / 🔐 authenticated /
  👑 ADMIN,STAFF. Quy tắc phân quyền đầy đủ nằm trong file này, KHÔNG lặp lại rải rác nơi khác.
- **Không có cơ chế thu hồi token (blacklist) tại thời điểm viết tài liệu.** `POST /auth/logout`
  chỉ trả `204`, client tự xóa token phía mình. Nếu cần thu hồi tức thời (VD: user đổi mật khẩu,
  bị khóa tài khoản) → cần thêm Redis blacklist theo `jti`, đây là việc CHƯA làm, không phải đã
  làm rồi bị lỗi.

## AI Chatbot Architecture

> **Trạng thái 2026-08-16:** ĐÃ CHẠY ĐẦY ĐỦ. Gateway `ai/` (Spring Boot) + AI Service Python
> (`ai-service/`) + widget chat ở frontend đều đã hoạt động end-to-end với dữ liệu thật.
> **ADR-021 đã thay đổi kiến trúc RAG so với mô tả gốc bên dưới:** dùng **OpenAI `gpt-4o-mini`**
> (không phải Claude) và **truy hồi trực tiếp từ MySQL bằng tool calling** — KHÔNG có vector DB,
> KHÔNG embedding. ADR-017 (Qdrant) đã bị thay thế.
> Không chạy AI Service thì API chat vẫn trả `503 SERVICE_UNAVAILABLE` kèm thông báo tiếng Việt.

Nguyên tắc: AI Service là **service riêng biệt** (dự kiến Python/FastAPI), KHÔNG nhét logic AI
vào Spring Boot monolith. Spring Boot đóng vai trò **gateway**: nhận request từ frontend, forward
sang AI Service qua HTTP nội bộ, lưu lịch sử hội thoại vào MySQL, trả kết quả về.

```mermaid
flowchart LR
    FE[Frontend] -->|POST /api/v1/chat/sessions/.../messages| GW[Spring Boot<br/>ai/ module - gateway]
    GW -->|HTTP nội bộ| AI[AI Service<br/>Python/FastAPI]
    AI -->|tool calling: search_products| SQL[(MySQL catalog<br/>chỉ ĐỌC)]
    AI -->|sinh câu trả lời| LLM[OpenAI gpt-4o-mini]
    GW -->|lưu hội thoại| MYSQL[(MySQL<br/>chat_sessions, chat_messages)]
```

Lưu ý quan trọng đã thống nhất trước:
- Spring Boot KHÔNG tự chạy model/embedding — chỉ forward request và validate kết quả trả về
  (VD: kiểm tra `productId` AI trả về có thực sự tồn tại và còn bán trước khi hiển thị cho user).
- API key của LLM chỉ đặt ở AI Service, KHÔNG BAO GIỜ đặt ở backend Spring Boot hay frontend.

## RAG Architecture (đã xây dựng — ADR-021)

Kiến trúc **thực tế** khác với bản dự kiến ban đầu (hybrid vector search): không có vector DB,
không có embedding. Lý do đầy đủ ở ADR-021; tóm tắt: catalog ~40 sản phẩm, câu hỏi của khách hầu
hết quy về ràng buộc rõ ràng đã nằm sẵn trong cột và `product_attributes`, nên lọc chính xác cho
kết quả đúng hơn tìm tương đồng ngữ nghĩa mà không phải nuôi thêm hạ tầng.

1. **Grounding taxonomy**: mỗi lượt hỏi, AI Service nạp danh mục / thương hiệu / giá trị thuộc
   tính **có thật trong DB** vào system prompt. Không có bước này model sẽ bịa slug và mọi lần
   tìm đều ra rỗng.
2. **Truy hồi bằng tool calling**: model được cấp công cụ `search_products(query, category,
   brand, price_min, price_max, attributes, variant, limit)` và tự quyết định gọi với điều kiện
   nào. AI Service chạy truy vấn THẬT trên MySQL rồi đưa kết quả ngược lại cho model.
   - Lọc theo danh mục gốc gồm cả danh mục con (sản phẩm luôn gán vào danh mục lá — xem ADR-020).
   - `variant` lọc theo cỡ/màu **còn hàng** (`product_variants.variant_name`) — cỡ KHÔNG nằm ở
     `product_attributes`, nhầm chỗ này sẽ báo hết hàng oan.
3. **Sinh câu trả lời**: model viết bằng tiếng Việt, chỉ dựa trên kết quả vừa truy hồi. System
   prompt cấm tuyệt đối bịa tên/giá/thông số.
4. **Validate hai lớp**: AI Service trả `productIds` từ kết quả truy hồi, rồi gateway Spring Boot
   **đối chiếu lại với DB lần nữa** (loại id không tồn tại hoặc sản phẩm đã ẩn) trước khi trả cho
   client. Model không có đường nào đưa sản phẩm không bán ra tới người dùng.

Không cần pipeline đồng bộ dữ liệu: truy vấn thẳng bảng nguồn nên sửa sản phẩm ở trang admin là
chatbot thấy ngay.

Bảng `chat_sessions`, `chat_messages` (Flyway V6) đã có entity/repository/service Java sử dụng
thật từ 2026-08-09 (module `ai/`).

### Hợp đồng nội bộ gateway ↔ AI Service (ADR-018)

Gateway gọi **`POST {app.ai-service.base-url}/api/v1/rag/answer`** — endpoint nội bộ, KHÔNG
public ra internet, không dùng envelope `ApiResponse` (đây là hợp đồng service-to-service):

```jsonc
// Request  (gateway -> AI Service)
{ "sessionId": 4,
  "message": "Tôi mới chơi, thích đập cầu, ngân sách 3 triệu",
  "history": [ { "role": "USER", "content": "..." },
               { "role": "ASSISTANT", "content": "..." } ] }   // cũ -> mới, tối đa 20 lượt

// Response (AI Service -> gateway)
{ "answer": "...", "productIds": [12, 34], "tokenUsage": 350 }
```

Quy tắc gateway BẮT BUỘC giữ (đã cài đặt trong `ai/service/ChatService`):

- **Không tin `productIds`**: đối chiếu DB, loại id không tồn tại và sản phẩm `HIDDEN`, giữ
  nguyên thứ tự xếp hạng của AI. Chỉ id đã lọc mới được lưu vào `chat_messages.retrieved_product_ids`
  và trả cho client — model không thể "bịa" ra sản phẩm không bán.
- **Mọi lỗi gọi AI Service** (timeout, connection refused, body sai) → `503 SERVICE_UNAVAILABLE`,
  có log đầy đủ. Không để bung thành 500.
- Timeout đọc mặc định 60s (`app.ai-service.read-timeout-ms`) vì AI Service còn retrieval + LLM.

## Data Flow

**Checkout (đã code, đã test)** — luồng quan trọng nhất về mặt tính đúng đắn dữ liệu:

```mermaid
sequenceDiagram
    participant C as Client
    participant OC as OrderController
    participant OS as OrderService
    participant PV as ProductVariantRepository
    participant DB as MySQL

    C->>OC: POST /orders {addressId, paymentMethod}
    OC->>OS: checkout(userId, request, clientIp)
    OS->>DB: load Cart theo userId (lỗi nếu trống)
    OS->>DB: load Address theo id+userId (404 nếu không sở hữu)
    OS->>DB: insert Order (tạm, để lấy ID)
    loop mỗi CartItem
        OS->>PV: findByIdForUpdate(variantId)  Note: SELECT ... FOR UPDATE
        PV-->>OS: variant đã khóa row
        OS->>OS: kiểm tra stock đủ (422 nếu không)
        OS->>DB: trừ stock, tạo OrderItem (snapshot giá/tên/SKU)
    end
    OS->>DB: insert Payment (PENDING)
    alt paymentMethod == VNPAY
        OS->>OS: build vnp_TxnRef + paymentUrl (VNPayService)
    end
    OS->>DB: xóa Cart items
    OS-->>OC: OrderDetailResponse (+ paymentUrl nếu VNPAY)
    OC-->>C: 201 Created
```

Toàn bộ nằm trong **1 transaction**: nếu bất kỳ variant nào hết hàng giữa chừng, toàn bộ rollback
(đã test: giỏ hàng không bị xóa, không có order/payment rác trong DB khi lỗi).

**VNPay IPN (webhook) — nguồn xác thực DUY NHẤT cập nhật trạng thái thanh toán:**

```mermaid
sequenceDiagram
    participant VNP as VNPay
    participant PC as PaymentController
    participant PS as PaymentService
    participant DB as MySQL

    VNP->>PC: POST /payments/vnpay/ipn (params + vnp_SecureHash)
    PC->>PS: handleIpn(params)
    PS->>PS: verifySignature (HMAC-SHA512) — sai -> RspCode 97
    PS->>DB: tìm Payment theo transactionId (vnp_TxnRef) — không thấy -> RspCode 01
    PS->>PS: so khớp vnp_Amount với payment.amount — sai -> RspCode 04
    PS->>PS: payment.status != PENDING -> đã xử lý -> RspCode 02 (idempotent)
    PS->>DB: cập nhật Payment.status, Order.status (PENDING->PAID nếu thành công)
    PS-->>PC: {RspCode: "00", Message: "Confirm Success"}
```

`GET /payments/vnpay/return` (redirect trình duyệt người dùng) chỉ verify chữ ký để **hiển thị**
kết quả, KHÔNG ghi DB — vì người dùng có thể đóng trình duyệt trước khi redirect, IPN mới là
nguồn đáng tin cậy.

## Integration Points

| Điểm tích hợp | Trạng thái | Ghi chú |
|---|---|---|
| Frontend ↔ Backend | Dự kiến | REST JSON qua `/api/v1/**`, CORS đã cấu hình |
| Backend ↔ MySQL | ✅ Hoạt động | Qua Spring Data JPA + Flyway |
| Backend ↔ Redis | ⚠️ Cấu hình sẵn, chưa có code dùng | `spring.data.redis.*` |
| Backend ↔ VNPay | ✅ Code hoàn chỉnh, chưa test sandbox thật | `payment/service/VNPayService`, `PaymentController` |
| Backend ↔ AI Service | ❌ Chưa xây dựng | Xem mục AI chatbot architecture |
| Backend ↔ Vector DB | ❌ Chưa chọn công nghệ, chưa xây dựng | Thuộc phạm vi AI Service, không phải Spring Boot |

## Những thành phần có thể mở rộng trong tương lai

- **Cache giỏ hàng bằng Redis**: hiện `cart`/`cart_items` đọc/ghi thẳng MySQL mỗi request. Nếu
  cần giảm tải, có thể cache giỏ hàng ở Redis — nhưng phải đồng bộ cẩn thận với tồn kho lúc
  checkout (tồn kho luôn là nguồn sự thật ở MySQL, không cache).
- **Payment method mới** (MoMo, chuyển khoản): schema `payments.method` đã là ENUM có sẵn
  `MOMO`, `BANK_TRANSFER` (chưa implement service) — thêm bằng cách tạo `XxxPaymentService`
  tương tự `VNPayService`, không sửa `VNPayService` hiện có.
- **Multi-payment-attempt**: `payments` đã thiết kế quan hệ 1-nhiều với `orders` (không unique
  `order_id`) để hỗ trợ nhiều lần thử thanh toán cho cùng 1 đơn — đã tận dụng trong
  `POST /payments/vnpay/create`.
- **Job tự động hủy đơn PENDING quá hạn**: chưa có scheduled job hoàn kho tự động — cần thêm nếu
  muốn tránh giữ tồn kho vô thời hạn cho đơn không thanh toán.
- **Sort theo giá hiệu lực**: hiện sort `salePrice`/`basePrice` theo cột thô (NULL đứng đầu khi
  ASC); có thể chuyển sang sort theo `COALESCE(sale_price, base_price)` giống cách lọc khoảng giá
  đã làm trong `ProductSpecifications`.
- **Redis blacklist cho JWT** (`jti`) nếu cần thu hồi token tức thời.
- ~~**Vector DB (Qdrant — ADR-017)** và **AI Service Python**: chưa dựng.~~ **ĐÃ XONG 2026-08-16**
  (không dùng vector DB — ADR-021). Module `ai/` phía Spring
  Boot đã xong và sẽ hoạt động ngay khi AI Service lên, không cần sửa gateway.
