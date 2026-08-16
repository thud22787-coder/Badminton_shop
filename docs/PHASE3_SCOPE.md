# PHASE3_SCOPE.md — Phạm vi Phase 3 (review · media · admin)

> Chốt ngày **2026-08-09**, trước khi viết dòng code Phase 3 đầu tiên. Đọc
> [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) và [CURRENT_STATE.md](CURRENT_STATE.md) trước.
> Quyết định kiến trúc đi kèm: **ADR-014 (storage)** và **ADR-015 (phân quyền admin)** trong
> [DECISIONS.md](DECISIONS.md).
>
> **TRẠNG THÁI 2026-08-09: ĐÃ CÀI ĐẶT XONG toàn bộ phạm vi dưới đây.** Hợp đồng API thực tế nằm
> ở [API.md](API.md) § 7–9 (đã cập nhật khớp code). Các điểm lệch so với bản kế hoạch ban đầu
> được ghi trong mục "Sai khác khi cài đặt" ở cuối file.
>
> File này là **hợp đồng phạm vi**: việc nằm ngoài danh sách dưới đây là Phase 3.5/4, không tự ý
> làm thêm. Khi code xong từng phần, cập nhật [CURRENT_STATE.md](CURRENT_STATE.md), và cập nhật
> [API.md](API.md) CÙNG LÚC với code (API.md là nguồn sự thật cho hợp đồng API).

## Thứ tự thực hiện

Ba module có phụ thuộc thật, làm theo đúng thứ tự này:

1. **`review/`** — độc lập, schema đã sẵn (V5), không phụ thuộc gì. Làm trước để có dữ liệu thật
   cho phần kiểm duyệt review trong admin.
2. **`media/`** — không phụ thuộc `review/`, nhưng `admin/` cần nó để gán ảnh khi tạo sản phẩm.
3. **`admin/`** — làm cuối vì cần `media/` (upload ảnh sản phẩm) và `review/` (ẩn review vi phạm).

Trong `admin/`, thứ tự nội bộ: quản lý đơn hàng → tồn kho → CRUD sản phẩm → user → dashboard
(dashboard cuối vì chỉ là read-only aggregate, không chặn việc gì).

---

## 1. Module `review/`

Bảng `reviews` đã có từ V5: `product_id`, `user_id`, `rating` (1–5, CHECK), `comment`,
`created_at`, unique `(product_id, user_id)` → **mỗi user chỉ đánh giá 1 sản phẩm 1 lần**.

| Endpoint | Quyền | Ghi chú |
|---|---|---|
| `GET /api/v1/products/{slug}/reviews` | 🔓 | Phân trang bằng `PageResponse<T>`; SecurityConfig đã permitAll sẵn cho path này |
| `POST /api/v1/products/{slug}/reviews` | 🔐 | Trùng `(product,user)` → `CONFLICT` |
| `PUT /api/v1/reviews/{id}` | 🔐 chủ sở hữu | Sửa review của chính mình |
| `DELETE /api/v1/reviews/{id}` | 🔐 chủ sở hữu | Xóa review của chính mình |
| `DELETE /api/v1/admin/reviews/{id}` | 👑 STAFF+ADMIN | Kiểm duyệt: xóa review vi phạm |

**Trong phạm vi:**
- Cập nhật `products.rating_avg` + `rating_count` ở tầng service trong cùng `@Transactional` với
  thao tác ghi review (không dùng trigger DB — giữ logic ở 1 chỗ, dễ test).
- Tính lại rating khi sửa/xóa review, không chỉ khi tạo.

**Ngoài phạm vi (không làm ở Phase 3):**
- Ảnh đính kèm review (`reviews` không có bảng ảnh, sẽ cần migration mới).
- Verified purchase badge / bắt buộc đã mua mới được đánh giá — schema hiện không có cột nào ghi
  nhận việc này, thêm vào là đổi schema + đổi luồng. Nếu muốn, đó là ADR mới.
- Ẩn mềm review (soft-hide): `reviews` **không có cột `status`/`is_hidden`**. Kiểm duyệt ở Phase 3
  là **xóa cứng**. Muốn ẩn mềm → cần migration V9 thêm cột, quyết định riêng.

---

## 2. Module `media/`

Storage: **local disk sau interface `StorageService`** — xem ADR-014.

```
media/
├── service/
│   ├── StorageService.java          # interface: store / delete / resolveUrl
│   └── LocalDiskStorageService.java # impl duy nhất Phase 3
├── controller/MediaController.java
└── dto/UploadResponse.java
```

| Endpoint | Quyền | Ghi chú |
|---|---|---|
| `POST /api/v1/admin/media/upload` | 👑 ADMIN | `multipart/form-data`, trả `{ key, url }` |
| `DELETE /api/v1/admin/media/{key}` | 👑 ADMIN | Xóa file khỏi disk |
| `GET /api/v1/media/{key}` | 🔓 | Serve file |

**Quy tắc bắt buộc khi code:**
- Cấu hình: `app.storage.local-path` (mặc định `./uploads`), `app.storage.max-file-size`.
  Thư mục `uploads/` phải vào `.gitignore`, và mount volume trong `docker-compose.yml`.
- Tên file lưu = UUID + phần mở rộng gốc. **Không bao giờ dùng tên file client gửi lên** để đặt
  tên trên disk (path traversal `../../`), và phải chặn `..` trong `key` khi serve/xóa.
- Chỉ chấp nhận `image/jpeg`, `image/png`, `image/webp` — kiểm tra bằng **magic bytes**, không tin
  `Content-Type` header hay đuôi file.
- Giới hạn kích thước (đề xuất 5MB) qua `spring.servlet.multipart.max-file-size` + validate lại
  trong service để trả `VALIDATION_ERROR` đúng envelope thay vì lỗi 500 của Tomcat.
- Upload chỉ trả về `key`/`url`; việc gắn ảnh vào sản phẩm là API riêng của `admin/` (ghi vào
  `product_images`) — 2 việc tách bạch, không upload-và-gán-một-lần.

**Ngoài phạm vi:** resize/thumbnail, CDN, watermark, upload ảnh cho review, dọn file mồ côi tự
động (file đã upload nhưng chưa gắn vào sản phẩm nào).

---

## 3. Module `admin/`

Toàn bộ nằm dưới `/api/v1/admin/**`. Cả 5 nhóm dưới đây đều **trong phạm vi Phase 3**.

### 3.1 Quản lý đơn hàng (STAFF + ADMIN)

| Endpoint | Ghi chú |
|---|---|
| `GET /api/v1/admin/orders` | Lọc theo `status`, khoảng ngày, `orderCode`, email khách; phân trang |
| `GET /api/v1/admin/orders/{orderCode}` | Chi tiết đầy đủ: items, payments, snapshot địa chỉ |
| `PATCH /api/v1/admin/orders/{orderCode}/status` | Chuyển trạng thái |

State machine đã định nghĩa trong `OrderStatus`: `PENDING → PAID → SHIPPING → DELIVERED →
COMPLETED`; `PENDING → CANCELLED`; `PAID → REFUNDED`. **Service phải validate chuyển trạng thái
hợp lệ** (nhảy `PENDING → DELIVERED` là `BUSINESS_RULE`), không tin client gửi status gì cũng ghi.

Hủy đơn từ admin: **bắt buộc hoàn kho qua `ProductVariantRepository.findByIdForUpdate`**, dùng lại
logic đã có trong `OrderService.cancel()` thay vì viết lại vòng lặp hoàn kho mới.

Chuyển `PAID → REFUNDED` ở Phase 3 chỉ đổi trạng thái trong DB, **không gọi API hoàn tiền VNPay**
(chưa test được sandbox thật — xem Blockers trong CURRENT_STATE.md). Phải ghi rõ điều này trong
API.md để không ai hiểu nhầm là tiền đã về tài khoản khách.

### 3.2 Quản lý tồn kho (STAFF + ADMIN)

| Endpoint | Ghi chú |
|---|---|
| `GET /api/v1/admin/inventory` | Danh sách variant + tồn kho, lọc `lowStock=true` (ngưỡng cấu hình) |
| `PATCH /api/v1/admin/inventory/{variantId}` | Nhập hàng / điều chỉnh kiểm kê |

Mọi thao tác ghi tồn kho **phải khóa row** (`findByIdForUpdate`) — kể cả điều chỉnh thủ công, vì
có thể trùng lúc khách đang checkout. Body dùng `delta` (+50 / −3) chứ không set giá trị tuyệt
đối, để hai admin thao tác đồng thời không ghi đè nhau.

**Ngoài phạm vi:** bảng lịch sử `stock_movements` (ai điều chỉnh, khi nào, lý do) — cần migration
mới, để Phase 3.5.

### 3.3 CRUD sản phẩm (chỉ ADMIN)

| Nhóm | Endpoint |
|---|---|
| Product | `POST/PUT/DELETE /api/v1/admin/products[/{id}]`, `GET` danh sách kèm cả sản phẩm `HIDDEN` |
| Variant | `POST/PUT/DELETE /api/v1/admin/products/{id}/variants[/{variantId}]` |
| Attribute | `PUT /api/v1/admin/products/{id}/attributes` (ghi đè cả bộ key-value) |
| Image | `POST/DELETE /api/v1/admin/products/{id}/images[/{imageId}]`, `PATCH .../primary` |
| Brand | `POST/PUT/DELETE /api/v1/admin/brands[/{id}]` |
| Category | `POST/PUT/DELETE /api/v1/admin/categories[/{id}]` |

Ràng buộc:
- **Xóa mềm sản phẩm**: đặt `status = HIDDEN`, KHÔNG `DELETE` row. `order_items` tham chiếu
  `product_variants` với `ON DELETE RESTRICT` — xóa cứng sẽ vỡ đơn hàng cũ. Trả `CONFLICT` kèm
  thông báo tiếng Việt rõ ràng nếu ai cố xóa cứng.
- Brand/Category có sản phẩm → `ON DELETE RESTRICT`, service phải trả `CONFLICT` với message dễ
  hiểu thay vì để bung `DataIntegrityViolationException` thành 500.
- Trùng `slug` / `sku` → `CONFLICT` (đã có unique key trong DB, nhưng phải check trước để trả lỗi
  đẹp).
- `product_attributes` giữ nguyên cấu trúc key-value — **không được** thay bằng cột cứng
  (ràng buộc nền tảng cho AI Phase 4, xem PROJECT_CONTEXT.md).

### 3.4 Quản lý user (chỉ ADMIN)

| Endpoint | Ghi chú |
|---|---|
| `GET /api/v1/admin/users` | Danh sách + tìm theo email/tên, phân trang |
| `GET /api/v1/admin/users/{id}` | Chi tiết + số đơn đã đặt |
| `PATCH /api/v1/admin/users/{id}/role` | Đổi role CUSTOMER/STAFF/ADMIN |
| `PATCH /api/v1/admin/users/{id}/status` | Khóa / mở khóa (`users.is_active`, đã có sẵn từ V1) |

**Ba điểm phải xử lý đúng:**
- ADMIN không được tự hạ role hoặc tự khóa chính mình → `BUSINESS_RULE`.
- Khóa tài khoản chỉ chặn **lần đăng nhập sau** (`DaoAuthenticationProvider` kiểm
  `UserPrincipal.isEnabled()`). Access token đã cấp vẫn sống tới khi hết hạn (mặc định 1h) vì
  **chưa có cơ chế thu hồi token** — xem ARCHITECTURE.md § Authentication. Đây là hạn chế đã biết,
  phải ghi vào API.md, không được mô tả tính năng này là "khóa tức thì".
- ~~`auth/controller/AuthController` có endpoint đổi role dùng để test~~ — **SAI, đã kiểm tra lại
  code: không tồn tại endpoint nào như vậy.** `AuthController` chỉ có register/login/refresh/logout.
  Ghi chú này đến từ báo cáo khảo sát ban đầu và đã bị bác bỏ bằng grep trên code thật.

### 3.5 Dashboard (chỉ ADMIN)

| Endpoint | Nội dung |
|---|---|
| `GET /api/v1/admin/dashboard/summary` | Doanh thu + số đơn theo khoảng ngày, đếm đơn theo từng `OrderStatus`, số sản phẩm sắp hết hàng |
| `GET /api/v1/admin/dashboard/top-products` | Top N sản phẩm bán chạy theo khoảng ngày |

Doanh thu tính từ **`order_items` (snapshot giá lúc mua)**, tuyệt đối không join sang `products`
lấy giá hiện tại. Chỉ tính đơn có trạng thái `PAID/SHIPPING/DELIVERED/COMPLETED`; loại
`PENDING/CANCELLED/REFUNDED`. Dùng aggregate query trong repository (`@Query` JPQL/native), không
load hết đơn về rồi cộng trong Java.

**Ngoài phạm vi:** biểu đồ theo thời gian, export Excel/CSV, so sánh kỳ trước.

---

## Ma trận phân quyền (ADR-015)

`SecurityConfig` hiện chỉ có 1 dòng gộp `.requestMatchers("/api/v1/admin/**")
.hasAnyRole("ADMIN","STAFF")`. Phải tách thành (thứ tự quan trọng — rule cụ thể đặt TRƯỚC rule
tổng):

| Path | Method | STAFF | ADMIN |
|---|---|:--:|:--:|
| `/api/v1/admin/orders/**` | mọi | ✅ | ✅ |
| `/api/v1/admin/inventory/**` | mọi | ✅ | ✅ |
| `/api/v1/admin/reviews/**` | DELETE | ✅ | ✅ |
| `/api/v1/admin/products/**`, `/brands/**`, `/categories/**` | GET | ✅ | ✅ |
| `/api/v1/admin/products/**`, `/brands/**`, `/categories/**` | POST/PUT/PATCH/DELETE | ❌ | ✅ |
| `/api/v1/admin/media/**` | mọi | ❌ | ✅ |
| `/api/v1/admin/users/**` | mọi | ❌ | ✅ |
| `/api/v1/admin/dashboard/**` | mọi | ❌ | ✅ |

Khai báo tập trung tại `common/config/SecurityConfig`, **không** rải `@PreAuthorize` trong
controller (ARCHITECTURE.md § Authentication).

---

## Migration DB cần thiết

**Phase 3 như mô tả trên KHÔNG cần migration mới** — `reviews` (V5), `users.is_active` (V1),
`product_images` (V2), `product_attributes` (V2) đều đã có đủ cột.

Chỉ cần migration V9 nếu sau này quyết định thêm: ẩn mềm review (`reviews.status`), lịch sử tồn
kho (`stock_movements`), hoặc ảnh cho review. Cả ba đều đang **ngoài phạm vi**.

---

## Chuẩn bị dữ liệu / tài sản trước khi code

| Việc | Bắt buộc? | Ghi chú |
|---|---|---|
| Tài khoản ADMIN thật để test | ✅ Bắt buộc | Seed V7/V8 chỉ có brand/category/sản phẩm mẫu, **không có user admin**. Cách làm: đăng ký user thường rồi `UPDATE users SET role='ADMIN'` trong DB dev — **không** seed admin bằng migration (sẽ commit password hash vào repo). |
| Tài khoản STAFF để test phân quyền | ✅ Bắt buộc | Cùng cách trên; cần để verify STAFF bị chặn ở `/admin/products` (403 `FORBIDDEN`). |
| Ảnh vợt thật | ⬜ Không bắt buộc | Test upload chỉ cần vài file JPG/PNG bất kỳ + 1 file không phải ảnh (đổi đuôi thành `.jpg`) để verify chặn magic bytes, + 1 file >5MB để verify giới hạn kích thước. Ảnh thật chỉ cần khi có frontend. |
| Đơn hàng mẫu ở nhiều trạng thái | ⬜ Nên có | Tạo bằng cách checkout thật qua API (COD) rồi đổi status, để dashboard và bộ lọc đơn có dữ liệu ý nghĩa. Không cần seed migration. |
| Review mẫu | ⬜ Không bắt buộc | Tạo qua API sau khi làm xong module `review/`. |
| Credential ngoài (AWS/CDN) | ❌ Không cần | Đã chốt local disk — ADR-014. |
| VNPay sandbox thật | ❌ Không chặn Phase 3 | Vẫn là blocker của Phase 2, nhưng admin dùng COD test được toàn bộ luồng đơn hàng. |

Cấu hình mới cần thêm vào `.env.example` (placeholder, không giá trị thật):
`STORAGE_LOCAL_PATH`, `STORAGE_MAX_FILE_SIZE`, `INVENTORY_LOW_STOCK_THRESHOLD`.

---

## Ngoài phạm vi Phase 3 (nhắc lại để khỏi trôi scope)

Khuyến mãi/mã giảm giá · phí ship động qua admin (ADR-013 note) · email thông báo đơn hàng · job
tự hủy đơn PENDING quá hạn · thu hồi JWT (Redis blacklist) · export báo cáo · audit log · wishlist
· so sánh sản phẩm · frontend admin (repo này chỉ có backend API).


---

## Sai khác khi cài đặt (2026-08-09)

Ghi lại để tài liệu không lệch code. Mọi sai khác đều nhỏ và có lý do kỹ thuật:

1. **`DELETE /admin/media/{key}` → `DELETE /admin/media?key=...`** — `key` có dạng
   `products/<uuid>.png`, chứa dấu `/` nên path variable bị cắt. Truyền qua query param.
2. **`GET /api/v1/media/{key}` do Spring ResourceHandler phục vụ**, không viết controller đọc file
   thủ công — Spring lo sẵn Content-Type, cache header và chặn path traversal.
3. **`ProductImageResponse` được thêm field `id`** (thay đổi cộng thêm, không phá contract cũ) —
   admin cần id để xóa ảnh / đặt ảnh đại diện.
4. **API.md § 7–9 được viết lại** cho khớp code: đường dẫn theo đúng file này
   (`PATCH /admin/orders/{orderCode}/status`, `/admin/inventory`, `/admin/dashboard/summary`)
   thay vì bản nháp cũ trong API.md (`PUT .../status`, `.../variants/{id}/stock`, `/admin/dashboard`).
5. **Review dùng `{slug}` chứ không phải `{productId}`** — thống nhất với `GET /products/{slug}`.
6. **Hoàn kho khi REFUNDED** (không chỉ CANCELLED) — quyết định mới, xem **ADR-016**.
7. **Không cần migration mới** — đúng như dự đoán. Nhưng entity `Review.rating` phải khai báo
   `@JdbcTypeCode(SqlTypes.TINYINT)` vì V5 dùng `TINYINT`; để `int` mặc định thì
   `ddl-auto=validate` chặn app khởi động (lỗi này chỉ lộ khi chạy thật, không lộ lúc compile).
