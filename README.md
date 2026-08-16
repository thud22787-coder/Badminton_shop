# Badminton Shop — Backend

Website ecommerce bán vợt cầu lông. Stack: **React (frontend, repo riêng) + Spring Boot 3 + MySQL 8 + Redis**, chuẩn bị tích hợp **AI chatbot (RAG)** ở giai đoạn 2.

## Yêu cầu môi trường
- JDK 21
- Maven 3.9+ (hoặc dùng `./mvnw` nếu đã sinh wrapper)
- Docker + Docker Compose (cho MySQL/Redis dev)

## Bắt đầu nhanh

```bash
# 1. Tạo file môi trường
cp .env.example .env          # rồi sửa mật khẩu / JWT_SECRET
                               # Lưu ý: DB_PORT mặc định 3307 (không phải 3306)
                               # để tránh đụng MySQL cài sẵn trên máy, nếu có.

# 2. Bật MySQL + Redis + Adminer
docker compose up -d

# 3. Chạy ứng dụng — PHẢI nạp biến môi trường từ .env trước khi chạy,
#    "mvn spring-boot:run" không tự đọc file .env.
set -a && source .env && set +a   # macOS/Linux/Git Bash
mvn spring-boot:run

# 4. Kiểm tra
#   http://localhost:8080/api/v1/ping        -> {"success":true,"data":{"status":"ok"}, ...}
#   http://localhost:8080/swagger-ui.html    -> API docs
#   http://localhost:8081                     -> Adminer (xem DB; server=mysql, user=root)
```

Đã test thủ công end-to-end trên môi trường thật (Docker MySQL 8.4 + Redis): Flyway chạy đủ 8 migration, toàn bộ luồng auth (register/login/refresh/401), address CRUD (kể cả logic tự-bỏ-default), và catalog (list/filter/sort/detail) đều trả đúng kết quả. Encoding tiếng Việt (UTF-8) đã xác minh đúng end-to-end từ request → MySQL → response. Phase 2 (cart/order/payment) đã test thêm: checkout trừ kho có khóa row (`SELECT ... FOR UPDATE`), rollback đúng khi hết hàng giữa chừng, và round-trip chữ ký HMAC-SHA512 VNPay verify khớp với tính toán độc lập bằng openssl.

## Cấu trúc thư mục
```
src/main/java/com/badminton/shop/
├── BadmintonShopApplication.java
├── common/
│   ├── config/             # SecurityConfig (JWT + CORS + phân quyền theo docs/API.md)
│   ├── dto/                # ApiResponse (envelope), ErrorBody
│   ├── exception/          # AppException, ErrorCode, GlobalExceptionHandler
│   ├── security/           # JwtService, JwtAuthenticationFilter, UserPrincipal, ...
│   └── web/                # PingController
├── auth/                   # ✅ register/login/refresh/logout
│   ├── dto/ service/ controller/
├── user/                   # ✅ profile, addresses (CRUD)
│   ├── entity/ repository/ dto/ service/ controller/
├── catalog/                # ✅ products (filter/sort/paginate), brands, categories (cây)
│   ├── entity/ repository/ dto/ mapper/ service/ controller/ util/ (PriceCalculator, ImageResolver)
├── cart/                   # ✅ giỏ hàng (add/update/remove/clear), check tồn kho
│   ├── entity/ repository/ dto/ service/ controller/
├── order/                  # ✅ checkout, list, detail, cancel — trừ/hoàn kho có lock
│   ├── entity/ repository/ dto/ mapper/ service/ controller/
├── payment/                # ✅ VNPay: build URL + verify chữ ký HMAC-SHA512, IPN, return
│   ├── entity/ repository/ config/ service/ controller/ dto/
├── review/  media/  admin/ # (Phase 3 — chưa code)
└── ai/                     # (Phase 4 — gateway gọi AI Service, chưa code)

src/main/resources/
├── application.yml         # + app.vnpay.*, app.frontend.base-url (Phase 2)
└── db/migration/           # Flyway V1..V8 (xem db/migration/README.md)

docs/API.md                 # đặc tả API đầy đủ
```

## Tài liệu
- **[docs/API.md](docs/API.md)** — đặc tả request/response từng endpoint
- **[db/migration/README.md](src/main/resources/db/migration/README.md)** — schema & quy ước Flyway
- ERD trực quan: artifact đã tạo trong phiên làm việc

## Quy ước code (đọc trước khi viết feature)
- Tổ chức **package-by-feature** (mỗi module: `entity → repository → dto → mapper → service → controller`).
- Mọi response bọc trong `ApiResponse<T>`; lỗi nghiệp vụ ném `AppException` (đừng trả lỗi thủ công).
- `ddl-auto: validate` — schema do Flyway quản; sửa DB = tạo migration `V9__...` mới, **không sửa file cũ**.
- DTO validate bằng `@Valid` + annotation; đừng nhận entity trực tiếp từ request.
- Bí mật (mật khẩu, JWT secret, API key) chỉ qua biến môi trường; `.env` không commit.
- Service method nào trả về entity có quan hệ `LAZY` cần map sang DTO thì **phải** đánh dấu
  `@Transactional(readOnly = true)` — nếu không sẽ dính `LazyInitializationException` (đã gặp
  và fix ở `ProductService`, xem comment trong file đó).
- Lấy user đang đăng nhập trong controller bằng `@AuthenticationPrincipal UserPrincipal principal`.

## Checklist Phase 1 (nền tảng) — ĐÃ XONG
- [x] JWT: `JwtService` + `JwtAuthenticationFilter`, phân quyền theo docs/API.md trong `SecurityConfig`
      (🔓 public / 🔐 authenticated / 👑 ADMIN,STAFF), `RestAuthEntryPoint`/`RestAccessDeniedHandler`
      trả đúng envelope cho lỗi 401/403.
- [x] Module `auth`: register / login / refresh / logout (`/api/v1/auth/**`)
- [x] Entities + repositories cho `users`, `addresses`; module `user`: profile + address CRUD
      (`/api/v1/users/me/**`)
- [x] Module `catalog`: entities + API đọc — `GET /products` (filter q/brand/category/attr/
      priceMin/priceMax, sort, phân trang), `GET /products/{slug}`, `GET /brands`,
      `GET /categories` (dạng cây)
- [x] Mapper entity ↔ DTO (`ProductMapper`, viết tay thay vì MapStruct cho phần logic cần custom
      như `primaryImage` — MapStruct vẫn có sẵn trong `pom.xml` cho các phần mapping đơn giản sau này)
- [x] Seed 8 vợt mẫu (`V8__seed_sample_products.sql`) — đủ để test filter theo `product_attributes`

## Checklist Phase 2 (cart, order, payment) — ĐÃ XONG
- [x] Module `cart`: `GET/POST/PUT/DELETE /api/v1/cart`, `/cart/items/{id}` — kiểm tra tồn kho
      khi thêm/sửa số lượng (422 BUSINESS_RULE nếu vượt kho), tự cộng dồn khi thêm variant đã có.
- [x] Module `order`: `POST /orders` (checkout), `GET /orders`, `GET /orders/{orderCode}`,
      `POST /orders/{orderCode}/cancel`. Checkout khóa row tồn kho bằng
      `SELECT ... FOR UPDATE` (`ProductVariantRepository.findByIdForUpdate`, `@Lock(PESSIMISTIC_WRITE)`)
      để tránh 2 request cùng lúc bán vượt kho; toàn bộ nằm trong 1 `@Transactional` nên hết hàng
      giữa chừng sẽ rollback sạch (đã test: giỏ hàng không bị xóa, không tạo đơn rác).
      Mã đơn dạng `BMT-yyyyMMdd-00001` sinh từ ID sau khi insert. Miễn phí ship từ 2 triệu
      (`OrderService.FREE_SHIP_THRESHOLD`/`FLAT_SHIPPING_FEE` — hằng số đơn giản cho MVP).
      Hủy đơn chỉ cho phép khi `PENDING`, hoàn kho đúng số lượng đã trừ.
- [x] Module `payment`: tích hợp VNPay chuẩn (`VNPayService`) — build URL thanh toán
      (HMAC-SHA512, tham số theo tài liệu VNPay), verify chữ ký cho cả `/return` và `/ipn`.
      `/ipn` là nguồn xác thực DUY NHẤT cập nhật `orders.status`/`payments.status`
      (idempotent — IPN gửi trùng trả `RspCode 02` thay vì xử lý lại); `/return` chỉ hiển thị
      kết quả, KHÔNG ghi DB. `payments` là quan hệ 1-nhiều với `orders` (mỗi lần bấm
      "thanh toán lại" tạo 1 payment attempt mới với `vnp_TxnRef` riêng).
      Đã verify: tự dựng chữ ký bằng `openssl dgst -sha512 -hmac` khớp 100% với Java.

## Việc còn lại / TODO đã biết
- `AuthController.logout()` hiện chỉ trả 204 (JWT stateless, client tự xóa token). Muốn thu hồi
  token tức thời thì cần thêm Redis blacklist theo `jti` — chưa cần cho Phase 1.
- Sort `salePrice`/`basePrice` là sort theo cột thô (NULL đứng đầu khi ASC theo chuẩn SQL), chưa
  dùng "giá hiệu lực" (`COALESCE(sale_price, base_price)`) cho sort — lọc theo khoảng giá thì đã
  dùng giá hiệu lực đúng (`ProductSpecifications`). Cân nhắc thống nhất khi có nhiều dữ liệu thật hơn.
- VNPay chưa test được với sandbox thật (chưa có tài khoản merchant) — mới verify thuật toán ký
  đúng chuẩn bằng cách tự tính lại chữ ký độc lập. Khi có TMN code + hash secret thật, điền vào
  `.env` (`VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET`) và test lại luồng thật trên sandbox VNPay.
- Chưa có cơ chế tự động hủy đơn PENDING quá hạn chưa thanh toán (VD: sau 15 phút) — cần
  scheduled job nếu muốn hoàn kho tự động thay vì để user tự bấm hủy.
- Phase 3: `review`, `media` (upload ảnh), `admin` (CRUD sản phẩm, cập nhật trạng thái đơn).
- Phase 4: module `ai` — gateway gọi AI Service (RAG), theo thiết kế đã chốt ở phần trò chuyện trước.
