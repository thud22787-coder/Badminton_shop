# CURRENT_STATE.md

> **File này PHẢI được cập nhật sau mỗi task lớn** (xong 1 module, fix 1 bug đáng kể, hoàn thành
> 1 phase). Đọc [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) trước nếu chưa đọc.
>
> Cập nhật lần cuối: **2026-08-16** — **Đã merge `dev` vào `main` và push lên GitHub**
> (commit merge `507c4c9`) — `main` từ chỗ chỉ có README stub giờ chứa toàn bộ dự án.
> Cùng ngày: **Giao diện làm lại theo hướng shop thể thao**, và **Chatbot đã chạy end-to-end** (AI Service Python +
> widget chat). Xem "Phase 4 hoàn tất" bên dưới. Đây là mốc lớn: trước đó `ai/` chỉ là gateway
> gọi vào khoảng không.
> Trước đó: **2026-08-09** — **Mở rộng ngành hàng + hoàn thiện giao diện bán hàng**
> (ADR-020): thêm giày, quả cầu, túi/balo, phụ kiện, trang phục (migration V9) và làm lại
> trang chủ / trang danh sách / layout khách hàng. Xem "Mở rộng ngành hàng" bên dưới.
> Trước đó cùng ngày: **Frontend (React) khởi tạo trong `frontend/`** — xem
> "Frontend — khởi tạo" bên dưới. Đủ trang khách hàng + admin để xem thử toàn bộ chức năng
> BACKEND đã có (trừ chatbot — chưa tích hợp AI Service thật ở frontend).
> Cùng ngày, trước đó: **Module `ai/`** (gateway chat, Phase 4) đã code xong phía backend — xem
> "Phase 4 — AI Chatbot Gateway". AI Service Python vẫn CHƯA tồn tại; gọi
> `POST /chat/sessions/{id}/messages` khi chưa có AI Service trả `503 SERVICE_UNAVAILABLE`
> (đã verify bằng service giả).
> Trước đó nữa cùng ngày: **HOÀN THÀNH PHASE 3** (`review/`, `media/`, `admin/`) + toàn bộ "Đợt 2"
> fix từ đợt review code + bộ test tự động đầu tiên của repo (20 test) — tất cả đã verify chạy
> thật qua Docker + curl. Trước đó nữa: chốt phạm vi Phase 3 (ADR-014, ADR-015) rồi review code
> Phase 1+2 và sửa 9 bug (xem "Fixes 2026-08-09").
> Lần trước: 2026-08-08 — hoàn thành Phase 2 (cart/order/payment) và tạo bộ tài liệu context.

## Git — trạng thái nhánh

| Nhánh | Trạng thái | Nội dung |
|---|---|---|
| `main` | ✅ **Đã merge `dev` (2026-08-16, commit merge `507c4c9`) và push lên `origin`** | Toàn bộ dự án: backend + frontend + AI service |
| `dev` | Đã push lên `origin`, là nhánh làm việc chính | Gộp phase-1..4 + mở rộng catalog + chatbot + giao diện |
| `phase-1-foundation` | Đã push lên `origin`, **chưa merge vào `main`** | Nền tảng: `common/`, `auth/`, `user/`, `catalog/`, Flyway V1–V8, `docs/API.md` |
| `phase-2-cart-order-payment` | Đã push lên `origin`, **chưa merge vào `main`** (dựa trên `phase-1-foundation`) | `cart/`, `order/`, `payment/` + refactor (`PriceCalculator`, `ImageResolver`, `PageResponse` chuyển sang `common.dto`) |
| `phase-3-review-media-admin` | Đã push lên `origin`, chưa merge (dựa trên `phase-2-cart-order-payment`) | `review/`, `media/`, `admin/` + fix từ đợt review code Phase 1+2 + bộ test đầu tiên |
| `phase-4-ai-gateway` | **Branch hiện tại**, chưa push, chưa merge (dựa trên `phase-3-review-media-admin`) | `ai/` — gateway chat AI (chat_sessions/chat_messages, forward sang AI Service, validate productId) |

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

### Phase 3 — Review, Media, Admin (2026-08-09, branch `phase-3-review-media-admin`)

Phạm vi chốt tại [PHASE3_SCOPE.md](PHASE3_SCOPE.md), hợp đồng API tại [API.md](API.md) § 7–9.
**Không cần migration mới** (V5/V6 đã dựng sẵn từ trước) — vẫn dừng ở V1–V8.

| Module | Nội dung |
|---|---|
| `review/` | CRUD đánh giá theo slug sản phẩm, mỗi user 1 đánh giá/sản phẩm, tự tính lại `rating_avg`/`rating_count` sau mọi thay đổi (tạo/sửa/xóa/kiểm duyệt) |
| `media/` | `StorageService` interface + `LocalDiskStorageService` (ADR-014), upload xác thực bằng **magic bytes**, giới hạn 5MB, tên file UUID, serve qua Spring ResourceHandler |
| `admin/` | Đơn hàng (lọc + state machine + hoàn kho), tồn kho (delta có khóa row), CRUD sản phẩm/variant/attribute/ảnh/brand/category, quản lý user, dashboard doanh thu + top sản phẩm, kiểm duyệt review |

Phân quyền tách đúng ADR-015 trong `SecurityConfig` (STAFF vận hành / ADMIN toàn quyền) — đã
verify: STAFF `POST /admin/products` → 403, `GET /admin/users` → 403, `GET /admin/orders` → 200.

**Đợt 2 fix (từ review code Phase 1+2), làm cùng Phase 3 — tất cả đã verify:**

1. `GlobalExceptionHandler` thêm 4 handler: `DataIntegrityViolationException` → 409,
   `HttpMessageNotReadableException` → 400, `MethodArgumentTypeMismatchException` → 400,
   `NoResourceFoundException` → 404. Trước đây 4 tình huống này đều rơi xuống 500.
2. **N+1 khi search sản phẩm**: thêm `hibernate.default_batch_fetch_size: 25`. Đo bằng
   `mysql.general_log`: 8 sản phẩm giờ tốn **4 query** (count + products + 1 query gộp brands +
   1 query gộp images) thay vì ~18.
3. Chặn sản phẩm `HIDDEN` khỏi giỏ hàng (`CartService`) và checkout (`OrderService`) — cần thiết
   ngay vì admin giờ đã ẩn được sản phẩm.
4. Địa chỉ mặc định: địa chỉ **đầu tiên** của user luôn thành mặc định dù gửi `isDefault=false`;
   xóa địa chỉ mặc định thì địa chỉ còn lại tự được chỉ định làm mặc định.

**Bug phát hiện khi chạy thật (không lộ lúc compile):**

- `Review.rating` để kiểu `int` mặc định làm `ddl-auto=validate` chặn app khởi động: V5 khai báo
  cột là `TINYINT` còn Hibernate mong `INTEGER`. Sửa bằng `@JdbcTypeCode(SqlTypes.TINYINT)` trên
  entity — **không** sửa migration V5 đã áp dụng.
- `MediaWebConfig` ban đầu trả 404 cho mọi ảnh: `Path.toUri()` chỉ thêm dấu `/` cuối khi thư mục
  ĐÃ tồn tại, mà `uploads/` chưa được tạo lúc khởi động. Sửa bằng cách tạo sẵn thư mục + tự thêm
  dấu `/` nếu thiếu.
- Entity con mới thêm (variant/ảnh) bị `id = null` trong response nếu map trước khi flush —
  đúng lớp lỗi `CartItem.id` đã gặp ở Phase 2. Đã thêm `flush()` trước khi build DTO.

### Bộ test tự động (2026-08-09) — 20 test, `mvn test` xanh

Trước hôm nay repo **không có test nào** (`src/test` không tồn tại). Đã thêm 4 class phủ đúng
những chỗ sai là mất tiền hoặc bán vượt kho:

| Class | Loại | Nội dung |
|---|---|---|
| `PriceCalculatorTest` | unit thuần | 3 nhánh giá (override > sale > base) + `priceOverride = 0` không được coi như chưa đặt giá |
| `VNPayServiceTest` | unit thuần | Round-trip ký ↔ verify, số tiền nhân 100, sửa số tiền sau khi ký bị từ chối, thiếu/sai chữ ký bị từ chối |
| `OrderServiceCheckoutTest` | tích hợp, MySQL thật | Trừ kho + snapshot giá + xóa giỏ, ngưỡng miễn phí ship, **rollback toàn bộ khi hết hàng giữa chừng**, giỏ rỗng, sản phẩm bị ẩn sau khi vào giỏ |
| `PaymentServiceIpnTest` | tích hợp, MySQL thật | IPN thành công, **gửi lại lần 2 không xử lý lại** (RspCode 02, không ghi đè `paidAt`), chữ ký sai → 97, sai số tiền → 04, thất bại → FAILED nhưng đơn vẫn PENDING, tiền về đơn đã hủy không lật đơn sang PAID |

**Hai điểm về cách viết test, đừng sửa ngược lại:**

- Hai class tích hợp **cố ý KHÔNG dùng `@Transactional`** ở tầng test. Nếu test tự mở transaction
  thì `checkout()`/`handleIpn()` sẽ join vào đó thay vì chạy transaction riêng, và rollback
  **không thực sự xảy ra ở DB** — test "rollback khi hết hàng giữa chừng" sẽ luôn xanh giả. Đã gặp
  đúng lỗi này khi viết: bản `@Transactional` đầu tiên báo tồn kho là 8 thay vì 10. Đổi lại, dữ
  liệu test phải tự dọn trong `@AfterEach` (đã verify DB dev sạch sau khi chạy).
- Vì không có transaction bao ngoài, test **không được chạm vào collection LAZY** (`cart.getItems()`)
  — `open-in-view` đang tắt đúng như production. Ghi dữ liệu qua repository của từng entity.

Test tích hợp cần **Docker MySQL đang chạy** (`docker compose up -d`). Cấu hình ở
`src/test/resources/application-test.yml` (profile `test`) — chỉ cấp giá trị cho các placeholder
mà `application.yml` yêu cầu (`JWT_SECRET`, `VNPAY_*`, `STORAGE_LOCAL_PATH`), không ghi đè cấu
trúc config chính.

### Phase 4 — AI Chatbot Gateway (2026-08-09, branch `phase-4-ai-gateway`)

Chỉ phần **gateway phía Spring Boot** — đúng phạm vi ADR-006 (AI Service Python là service
riêng, nằm ngoài repo này, **CHƯA tồn tại**). Gateway không gọi Claude API, không embedding,
không vector search.

| Việc | Nội dung |
|---|---|
| `ai/entity`, `ai/repository` | `ChatSession`, `ChatMessage` dùng thật bảng `chat_sessions`/`chat_messages` (Flyway V6, trước đây chỉ có schema) |
| `ai/client/AiServiceClient` | `RestClient` gọi `POST {base-url}/api/v1/rag/answer` — hợp đồng nội bộ, xem ADR-018. Mọi lỗi mạng/HTTP quy về `AppException(SERVICE_UNAVAILABLE)` |
| `ai/service/ChatService` | Tạo phiên (cho phép ẩn danh), gửi tin nhắn + lưu lịch sử, **validate `productId`** AI trả về đối chiếu DB thật (loại id không tồn tại/`HIDDEN`, giữ thứ tự AI xếp hạng) |
| `ai/controller/ChatController` | `POST /chat/sessions`, `POST /chat/sessions/{id}/messages` (🔓/🔐), `GET /chat/sessions/{id}/messages` (🔐, chỉ chủ phiên) |
| `ErrorCode.SERVICE_UNAVAILABLE` | Mã lỗi mới → HTTP 503, để client phân biệt "AI tạm thời không dùng được" với lỗi hệ thống thật |
| `SecurityConfig` | Rule `GET /chat/sessions/*/messages` → `authenticated()` đặt TRƯỚC rule `permitAll` tổng của `/chat/**` |

**Đã verify chạy thật** (Docker MySQL + AI Service giả bằng Python `http.server`):
- Tạo phiên ẩn danh (`user_id NULL`) và phiên có đăng nhập — cả hai đều 201.
- Gửi tin nhắn khi AI Service **chưa chạy** → 503 có thông báo rõ, fail nhanh (~0.1s), tin nhắn
  của user vẫn được lưu vào `chat_messages`.
- **Validate `productId`**: AI Service giả trả về 4 id (1 hợp lệ, 1 không tồn tại, 1 sản phẩm
  `HIDDEN`, 1 hợp lệ) → gateway chỉ lưu và trả về 2 id hợp lệ, log WARN cảnh báo số id bị loại.
- **Lịch sử tích lũy đúng**: dùng AI Service giả echo lại `history` nhận được — xác nhận 3 lượt
  liên tiếp có history 0 → 2 → 4 phần tử, đúng thứ tự cũ→mới, câu hỏi hiện tại không bị lặp vào
  history.
- **Phân quyền lịch sử** đủ 4 nhánh: chủ phiên đọc được (200), user khác bị 404 (không lộ tồn
  tại), không token bị 401, phiên ẩn danh không đọc lại được dù đã đăng nhập (404).

**Ngoài phạm vi Phase 4 lần này** (đã hỏi và chốt với người dùng trước khi code):
- AI Service Python (FastAPI + RAG + Claude API) — repo/service riêng, chưa dựng.
- Vector DB Qdrant — đã chốt lựa chọn (ADR-017) nhưng chưa triển khai, không ảnh hưởng gateway.
- Streaming SSE — API.md từng đề xuất, **không làm** ở đợt này (xem note cuối ADR-018).

### Frontend — khởi tạo (2026-08-09, trong `dev`, chưa tách branch riêng)

**ADR-019**: frontend đặt trong `frontend/` (monorepo), KHÔNG phải repo riêng như kế hoạch ban
đầu — người dùng quyết định trực tiếp. Stack: **Vite + React 19 + TypeScript + Tailwind CSS**,
gọi backend qua `axios` + `@tanstack/react-query`. `react-router-dom@7` (nâng từ v6 lúc cài đặt
vì v6 dính 2 CVE mức trung bình — xem log cài đặt, không phải quyết định kiến trúc).

**Hạ tầng:** `src/types/api.ts` (type khớp 1-1 mọi DTO backend), `src/api/*.ts` (1 file/domain,
theo đúng package-by-feature của backend), `AuthContext` (JWT trong localStorage, tự refresh
token qua interceptor khi access token hết hạn, đăng xuất khi refresh cũng hỏng), route guard
theo role (`ProtectedRoute`/`StaffRoute`/`AdminRoute`, khớp ma trận ADR-015).

**Trang khách hàng:** đăng ký/đăng nhập, trang chủ, danh sách sản phẩm (lọc thương hiệu/danh
mục/tìm kiếm/sắp xếp/phân trang qua URL params), chi tiết sản phẩm (chọn biến thể, thêm giỏ
hàng, xem/viết/xóa đánh giá), giỏ hàng, checkout (chọn địa chỉ + COD/VNPay), lịch sử đơn hàng +
chi tiết + hủy đơn, hồ sơ + sổ địa chỉ.

**Trang admin:** đơn hàng (lọc + đổi trạng thái theo đúng state machine backend + cảnh báo khi
chuyển REFUNDED không tự hoàn tiền VNPay), tồn kho (điều chỉnh delta), sản phẩm (CRUD + biến
thể + thuộc tính key-value + upload/quản lý ảnh), thương hiệu/danh mục, user (đổi role/khóa,
tự bảo vệ không cho tự khóa/tự hạ quyền mình ở UI), dashboard. Kiểm duyệt review làm ngay trên
trang chi tiết sản phẩm (backend không có API "danh sách mọi review" cho admin).

**Đã verify:** `tsc -b` sạch, `vite build` thành công (396KB, gzip 118KB), CORS preflight đúng
(`Access-Control-Allow-Origin: http://localhost:5173`), toàn bộ trang phức tạp qua Vite transform
không lỗi (200), luồng đăng ký/đăng nhập qua API thật thành công.

**Bug tìm và sửa khi verify (không lộ lúc build):** `mediaApi.upload()` set thủ công header
`Content-Type: multipart/form-data` — thiếu tham số `boundary` nên bị hỏng, phải để
axios/trình duyệt tự set khi thấy body là `FormData`. Verify bằng script Node dùng đúng thư viện
`form-data` (mô phỏng hành vi `FormData` trình duyệt) — trước khi sửa: lỗi ngầm không có trong
log rõ ràng; sau khi sửa: upload thành công, trả về `key`/`url` đúng.

**Giới hạn đã biết của lượt verify này:** môi trường không có công cụ trình duyệt/screenshot —
đã verify build, type-check, CORS, và một số luồng API qua curl/Node, nhưng **chưa click qua
giao diện thật trong trình duyệt**. Người dùng cần tự mở `http://localhost:5173` để xác nhận UI/UX.

### Mở rộng ngành hàng + hoàn thiện giao diện bán hàng (2026-08-09, trong `dev`)

Theo yêu cầu "hoàn thiện trang web như 1 trang web chính thức trước khi tích hợp chatbot".
Quyết định phạm vi ghi ở **ADR-020**.

**Dữ liệu — `V9__seed_accessories_catalog.sql`** (chỉ thêm dữ liệu, KHÔNG đổi schema):
- 5 ngành hàng gốc mới + 12 danh mục con: Giày cầu lông (nam/nữ), Quả cầu lông (lông vũ/nhựa),
  Túi & Balo (balo/túi vợt), Phụ kiện (cước/quấn cán/bảo hộ), Trang phục (áo/quần-váy/tất).
- 3 thương hiệu mới: Kumpoo, Kawasaki, LP Support (tổng 7 brand).
- 24 sản phẩm phụ kiện, mỗi sản phẩm có bộ `product_attributes` key-value riêng theo ngành hàng
  (giày: gender/sole/cushioning; cầu: material/speed/durability; cước: gauge/tension_range;
  túi: capacity/compartments...) — dữ liệu này là đầu vào cho RAG ở Phase 4.
- Tổng catalog: **40 sản phẩm ACTIVE**, 22 danh mục (6 gốc + 16 con).

**Sửa lỗi backend — bộ lọc danh mục (lỗi thật, đã verify):**
- `ProductSpecifications.hasCategorySlug()` so khớp slug **chính xác**, mà sản phẩm luôn nằm ở
  danh mục lá → lọc theo danh mục gốc luôn trả **0 sản phẩm**. Frontend lại chỉ đổ danh mục gốc
  vào ô chọn, nên bộ lọc danh mục trên giao diện **không bao giờ ra kết quả**.
- Thay bằng `hasCategoryIdIn()` + `CategoryService.collectCategoryIdsIncludingDescendants()`
  (duyệt cây bằng 1 lần đọc bảng, có chặn vòng lặp nếu dữ liệu có cycle).
- Verify sau khi sửa: `giay-cau-long`→7, `qua-cau-long`→6, `tui-balo`→4, `phu-kien`→8,
  `trang-phuc`→6, `vot-cau-long`→9 — cộng đúng 40; slug không tồn tại→0 (không trả toàn bộ).

**Frontend:**
- `ProductImage` mới: ảnh hỏng/thiếu hiện placeholder có thương hiệu thay vì icon "ảnh vỡ" của
  trình duyệt (dữ liệu demo V8 trỏ tới `cdn.example.com` không tồn tại). Dùng ở card, trang chi
  tiết, giỏ hàng.
- `useCategories` hook dùng chung (cache 5 phút) + `flattenCategories` — thay cho việc mỗi trang
  tự viết lại logic duyệt cây.
- HomePage làm lại: hero, 4 cam kết dịch vụ, lưới 6 ngành hàng, 3 dải sản phẩm (mới / vợt nổi
  bật / phụ kiện), khối điều hướng theo nhu cầu chơi.
- ProductListPage: ô chọn danh mục giờ hiện **cả cây** (thụt đầu dòng), thêm lọc khoảng giá,
  chip "đang lọc" bấm để bỏ, đếm số kết quả, empty state có nút xóa bộ lọc.
- ProductCard: badge `-x%` tính từ giá gốc/giá sale, overlay "Tạm hết hàng".
- CustomerLayout: menu ngành hàng thả xuống (desktop) + thanh chip cuộn ngang (mobile), footer
  đầy đủ 4 cột.
- Trang tĩnh mới: `/gioi-thieu`, `/chinh-sach`, `/lien-he` — để link footer không chết. Có ghi rõ
  là nội dung demo.
- Trang 404 chuyển vào trong `CustomerLayout` (trước đó render trần, mất header/footer).

**Verify đã chạy thật:** `mvn test` 20/20 xanh; `tsc -b` sạch; `vite build` thành công
(417KB/gzip 123KB); lọc danh mục kiểm chứng qua curl như trên; thêm giày + quả cầu vào giỏ qua
API thật (đúng giá sale, đúng biến thể size); dev server trả 200 cho mọi file mới/sửa.
**Giới hạn:** vẫn chưa click thử bằng trình duyệt thật (môi trường không có công cụ browser) —
người dùng cần tự mở `http://localhost:5173` để xác nhận bố cục và trải nghiệm.

### Phase 4 hoàn tất — Chatbot chạy thật (2026-08-16, trong `dev`)

Trước mốc này module `ai/` phía Spring Boot chỉ là gateway forward sang một service **chưa tồn
tại** — gọi API chat luôn trả 503. Giờ đã có đủ hai mảnh còn thiếu: AI Service và giao diện chat.

**Quyết định phạm vi (ADR-021, người dùng chọn trực tiếp):**
- LLM là **OpenAI `gpt-4o-mini`** (không phải Claude như ADR-006 dự tính) — vì đó là khóa API
  người dùng đang có.
- **Bỏ Qdrant/embedding** (thay thế ADR-017): truy hồi trực tiếp từ MySQL. Catalog ~40 sản phẩm
  nên lọc chính xác theo ngành hàng/giá/thuộc tính cho kết quả đúng hơn tìm tương đồng ngữ nghĩa.

**AI Service — `ai-service/` (Python 3.12, FastAPI):**
- `catalog.py` — truy hồi từ MySQL: lọc theo từ khóa, danh mục (gồm cả danh mục con), thương
  hiệu, khoảng giá, thuộc tính, và **biến thể (cỡ giày/áo) còn hàng**. Chỉ ĐỌC.
- `llm.py` — vòng lặp tool calling: model tự gọi `search_products`, ta chạy truy vấn thật rồi
  đưa kết quả ngược lại cho nó viết câu trả lời. Có sẵn chế độ mock khi thiếu API key.
- `prompts.py` — system prompt tiếng Việt, **nhét taxonomy thật vào prompt** (danh mục, thương
  hiệu, giá trị thuộc tính có trong DB) để model không bịa slug khi gọi công cụ.
- Dockerfile + đã thêm vào `docker-compose.yml`, chỉ bind `127.0.0.1:8000` vì là service nội bộ.

**Frontend:** `ChatWidget.tsx` + `useChat.ts` — bóng chat nổi ở mọi trang khách hàng, gợi ý câu
hỏi sẵn, thẻ sản phẩm bấm được dẫn sang trang chi tiết, hiện thông báo nhẹ nhàng khi gặp 503.
Phiên chat tạo **lười** ở tin nhắn đầu tiên, tránh đẻ phiên rỗng mỗi lần khách bấm mở rồi đóng.

**Bug thật đã phát hiện khi kiểm thử:** hỏi "có giày size 42 không" thì chatbot trả lời shop
chưa có, trong khi kho còn **3 mẫu**. Nguyên nhân: cỡ nằm ở `product_variants.variant_name`
chứ không phải `product_attributes`, mà tầng truy hồi ban đầu không đọc bảng variants. Đã thêm
tham số `variant` và kiểm chứng lại — giờ trả đúng 3 mẫu (id 31/32/33).

**Đã verify chạy thật (không phải chỉ build):**
- Truy hồi MySQL: 9/9 kiểm tra logic pass trên 40 sản phẩm thật (danh mục gốc ⊇ danh mục lá,
  slug sai → rỗng, khoảng giá đúng, lọc thuộc tính đúng, giá dùng `sale_price` khi có KM).
- Gọi LLM thật qua OpenAI: câu trả lời cho "người mới, ngân sách 1 triệu" giới thiệu Yonex
  Nanoflare 001 Ability — **mọi chi tiết khớp DB**: giá 890.000đ, 5U, even, all-round,
  18-22 lbs, beginner.
- Chống bịa: hỏi vợt tennis → từ chối đúng; hỏi thời tiết → lịch sự kéo về mua sắm.
- Ngữ cảnh hội thoại: "thế còn loại nào rẻ hơn không?" hiểu đúng, gợi ý vợt rẻ hơn lượt trước.
- End-to-end qua gateway: tạo phiên khách vãng lai → hỏi → gateway validate productId → trả
  sản phẩm đầy đủ; `chat_messages` lưu đúng `retrieved_product_ids` và `token_usage`.
- Đường lỗi: tắt AI Service → gateway trả **503 SERVICE_UNAVAILABLE** kèm thông báo tiếng Việt
  dễ hiểu, không phải 500.
- `docker compose build ai-service` thành công; `docker compose config` hợp lệ.
- Frontend: `tsc -b` sạch, `vite build` thành công.

**Chưa kiểm chứng:** chưa bấm thử widget bằng trình duyệt thật (môi trường không có công cụ
browser) — bố cục và trải nghiệm chat cần bạn tự xem tại `http://localhost:5173`.

## In Progress

- Không có task nào đang dang dở trong code tại thời điểm viết tài liệu này.
- Vừa hoàn thành: **Phase 4 — chatbot chạy end-to-end** — xem mục ngay trên.

## Not Started

- **Test cho tầng LLM của AI Service**: đã có 11 test cho retrieval (`ai-service/tests/`) nhưng
  chưa test vòng lặp tool calling trong `llm.py` — phần đó cần mock OpenAI client.
- **Lịch sử chat cho khách vãng lai**: phiên ẩn danh không đọc lại được lịch sử (thiết kế có chủ
  đích, xem ChatService) — đóng widget là mất hội thoại. Muốn giữ thì cần token phiên phía client.
- **Streaming câu trả lời (SSE)**: chatbot trả về một lần, khách chờ vài giây mới thấy chữ. ADR-018
  đã ghi rõ streaming cần ADR mới vì SSE không bọc được trong envelope `ApiResponse`.
- Dọn các nhánh `phase-*` trên `origin`: nội dung đã nằm hết trong `main`, giữ lại chỉ để lưu vết.
- Redis: có cấu hình connection nhưng chưa dùng cho bất kỳ mục đích gì (cache, session, giỏ hàng).
- Job tự động hủy đơn `PENDING` quá hạn chưa thanh toán.
- Test VNPay với tài khoản sandbox thật (hiện chỉ verify thuật toán ký độc lập bằng `openssl`,
  chưa gọi API thật của VNPay vì chưa có `VNPAY_TMN_CODE`/`VNPAY_HASH_SECRET` thật).

## Current Issues

Không có bug đã biết nào còn tồn đọng trong code tại thời điểm viết tài liệu này.

### Fixes 2026-08-09 (review toàn bộ Phase 1+2, tất cả đã verify chạy thật qua Docker + curl)

1. `AuthService.refresh()` không kiểm tra `user.isActive()` — user bị khóa vẫn refresh được
   access token mới vô thời hạn. Thêm check, verify: khóa user bằng SQL → refresh trả 401.
2. `CartService.getCart()` có `@Transactional(readOnly = true)` nhưng `getOrCreateCart()` bên
   trong có thể INSERT (tạo cart cho user chưa từng thêm gì) — MySQL từ chối ghi trong transaction
   readOnly. Bỏ `readOnly`. Verify: user mới đăng ký → `GET /cart` ngay → 200 (trước đây 500).
3. `PaymentService.handleIpn()`: khi VNPay xác nhận thanh toán thành công cho đơn KHÔNG ở trạng
   thái PENDING (VD: user đã hủy đơn), payment vẫn set SUCCESS nhưng không log gì — tiền "biến
   mất" không dấu vết. Thêm `log.error(...CẦN HOÀN TIỀN THỦ CÔNG...)`. Verify: checkout VNPAY →
   cancel đơn → gửi IPN hợp lệ giả lập → log xuất hiện đúng, order vẫn CANCELLED, payment SUCCESS
   (không tự ý lật order sang PAID).
4. `ProductService.getBySlug()` không lọc `status` — sản phẩm `HIDDEN` vẫn xem được qua URL trực
   tiếp. Thêm check trả 404 nếu HIDDEN (giữ nguyên hiển thị nếu OUT_OF_STOCK). Verify: set 1 sản
   phẩm HIDDEN bằng SQL → GET slug → 404; phục hồi lại ACTIVE sau test.
5. `PaymentController` chỉ có `@PostMapping("/ipn")` nhưng VNPay gọi IPN bằng **GET**. Đổi sang
   `@RequestMapping` nhận cả GET/POST. Verify: GET request trả RspCode JSON (trước đây 405).
6. `application.yml` mặc định `DB_PORT:3306` lệch với docker-compose/`.env.example` (3307) — chạy
   không nạp `.env` sẽ nối nhầm MySQL khác trên máy. Sửa mặc định thành 3307. Verify: chạy không
   set `DB_PORT` → Flyway connect đúng `localhost:3307`.
7. `JWT_SECRET` có giá trị mặc định lộ trong `application.yml`. Bỏ mặc định VÀ thêm
   `@Validated` + `@Size(min = 32)` trên `JwtProperties.secret` để fail-fast thật ở lúc khởi
   động — phát hiện trong lúc verify rằng chỉ bỏ default (`${JWT_SECRET}` không default) KHÔNG đủ:
   Spring không throw khi placeholder không resolve, mà bind nguyên văn chuỗi `"${JWT_SECRET}"`
   (13 ký tự, không rỗng) nên `@NotBlank` không bắt được, ứng dụng khởi động "khỏe mạnh" và chỉ
   500 ở request đầu tiên cần ký JWT. `@Size(min=32)` bắt được vì chuỗi thô đó không đủ dài, đồng
   thời đúng luôn yêu cầu độ dài khóa HS256 đã ghi trong code. Verify: thiếu `JWT_SECRET` →
   `APPLICATION FAILED TO START` ngay, chỉ đúng field `app.jwt.secret`.
8. `ProductController.search()` và `OrderController.list()` clamp `size` nhưng quên clamp `page`
   — `page=-1` ném `IllegalArgumentException` (500) từ `PageRequest.of`. Thêm
   `Math.max(page, 0)`. Verify: `?page=-1` ở cả 2 endpoint → 200.

Chưa sửa (đề xuất để cùng lúc với Phase 3, xem [PHASE3_SCOPE.md](PHASE3_SCOPE.md)): thiếu handler
cho `DataIntegrityViolationException`/`HttpMessageNotReadableException`/`NoResourceFoundException`
trong `GlobalExceptionHandler`; N+1 query khi search sản phẩm (brand/images lazy-load); chưa chặn
thêm sản phẩm `HIDDEN` vào giỏ/checkout; xóa/tạo địa chỉ có thể không còn địa chỉ mặc định nào.
Chưa có test tự động nào trong repo (`src/test` không tồn tại).

## Blockers

- **VNPay sandbox thật**: cần đăng ký tài khoản merchant tại https://sandbox.vnpayment.vn để lấy
  `VNPAY_TMN_CODE` + `VNPAY_HASH_SECRET` thật rồi mới test được luồng thanh toán thật (hiện dùng
  giá trị test cục bộ, không phải chờ ai — chỉ là việc chưa làm, không phải bị chặn bởi ai khác).
- Không có blocker nào phụ thuộc vào người/hệ thống bên ngoài tại thời điểm này.

## Next Tasks (đề xuất, chưa xác nhận với người dùng)

1. **Người dùng tự xem thử frontend** trong trình duyệt (`http://localhost:5173`, backend
   `docker compose up -d` + `mvn spring-boot:run`) — bước bắt buộc trước khi tích hợp chatbot,
   theo đúng yêu cầu ban đầu. Báo lại bug/UX cần sửa nếu có.
   Lưu ý khi chạy backend: phải nạp biến môi trường từ `.env` (`set -a; . ./.env; set +a`) —
   thiếu `JWT_SECRET` app sẽ fail-fast lúc khởi động (có chủ đích, xem Fixes 2026-08-09).
2. **Người dùng bấm thử widget chat** trong trình duyệt — cần chạy đồng thời 3 thứ: MySQL
   (`docker compose up -d`), backend (`mvn spring-boot:run` sau khi nạp `.env`), và AI Service
   (`docker compose up -d ai-service`, hoặc uvicorn trực tiếp). Thiếu AI Service thì chat trả 503.
3. **Test cho `llm.py`** — vòng lặp tool calling chưa có test (cần mock OpenAI client). Retrieval
   thì đã có 11 test chạy trên MySQL thật, gồm test hồi quy cho bug "giày size 42".
4. **Viết lại `README.md`** — hiện vẫn là stub từ commit đầu, trong khi `main` đã có toàn bộ dự
   án. Đây là thứ người khác (và nhà tuyển dụng) nhìn thấy đầu tiên trên GitHub: cần mô tả dự án,
   ảnh chụp màn hình, và hướng dẫn chạy cả 3 thành phần (MySQL, backend, AI service, frontend).
5. Mở rộng test: 4 class hiện có mới phủ phần đắt tiền nhất phía backend (giá, chữ ký, checkout,
   IPN). Chưa có test nào cho `admin/`, `review/`, `ai/`, hay bất kỳ phần frontend nào.
6. **Ảnh sản phẩm thật**: 9 sản phẩm seed từ V8 trỏ tới `cdn.example.com` (domain giả, chưa từng
   tồn tại) và 24 sản phẩm phụ kiện của V9 chưa có ảnh — tất cả đang hiện placeholder. Cần upload
   ảnh thật qua trang admin, hoặc thêm migration cập nhật URL nếu muốn ảnh có sẵn khi clone repo.
7. Phase 3.5 nếu cần: bảng lịch sử `stock_movements`, ẩn mềm review (`reviews.status`), ảnh cho
   review — cả ba đều cần migration V10 và đang nằm ngoài phạm vi đã chốt.

**Quan trọng:** Không tự ý chọn giữa các hướng trên — hỏi người dùng trước khi bắt đầu task lớn
tiếp theo nếu chưa được chỉ định rõ.
