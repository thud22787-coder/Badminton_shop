# API Specification — Badminton Shop

> Xem [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) và [ARCHITECTURE.md](ARCHITECTURE.md) nếu chưa đọc.
> File này là **nguồn sự thật cho hợp đồng API** (request/response, mã lỗi) — khi sửa endpoint,
> cập nhật file này CÙNG LÚC với code, không để lệch.

Base URL: `/api/v1` · Định dạng: JSON · Auth: Bearer JWT

## Quy ước chung

### Response envelope
Mọi response bọc trong cấu trúc thống nhất:
```json
{ "success": true, "data": { }, "error": null, "timestamp": "2026-08-08T10:00:00Z" }
```
Khi lỗi:
```json
{
  "success": false,
  "data": null,
  "error": { "code": "VALIDATION_ERROR", "message": "Email không hợp lệ",
             "details": [{ "field": "email", "message": "phải đúng định dạng" }] },
  "timestamp": "2026-08-08T10:00:00Z"
}
```

### Mã lỗi & HTTP status
| HTTP | error.code | Ý nghĩa |
|------|-----------|---------|
| 400 | `VALIDATION_ERROR` | Dữ liệu đầu vào sai |
| 401 | `UNAUTHENTICATED` | Thiếu / sai token |
| 403 | `FORBIDDEN` | Không đủ quyền |
| 404 | `NOT_FOUND` | Không tìm thấy tài nguyên |
| 409 | `CONFLICT` | Trùng (email, slug, SKU…) |
| 422 | `BUSINESS_RULE` | Vi phạm nghiệp vụ (hết hàng…) |
| 500 | `INTERNAL_ERROR` | Lỗi hệ thống |

### Phân trang (query params)
`?page=0&size=20&sort=createdAt,desc` — trả về:
```json
{ "content": [ ], "page": 0, "size": 20, "totalElements": 137, "totalPages": 7 }
```

### Xác thực
Header: `Authorization: Bearer <accessToken>`
- 🔓 = public · 🔐 = cần đăng nhập · 👑 = cần role ADMIN/STAFF
- Chi tiết cơ chế JWT (sinh/verify token, filter, phân quyền theo path): xem
  [ARCHITECTURE.md § Authentication](ARCHITECTURE.md#authentication). File này chỉ nói về
  hợp đồng API (client gửi header gì), không lặp lại chi tiết implementation.

### Endpoint structure
Route theo dạng `/api/v1/{resource}` hoặc `/api/v1/{resource}/{id}`, số nhiều cho collection
(`/products`, `/orders`). Sub-resource lồng khi thuộc sở hữu rõ ràng của resource cha
(`/users/me/addresses`, `/orders/{orderCode}/cancel`, `/products/{slug}/reviews`). Định danh
trong path dùng `slug` cho tài nguyên public cần SEO-friendly URL (`/products/{slug}`), dùng
`id` số hoặc `orderCode` cho tài nguyên cần tra cứu chính xác không đoán được
(`/orders/{orderCode}` — cố ý dùng mã đơn thay vì ID số để không lộ thứ tự/số lượng đơn hàng
qua URL).

Controller tương ứng nằm trong `{module}/controller/` của package cùng tên — VD:
`GET /api/v1/products` → `catalog/controller/ProductController`. Xem
[ARCHITECTURE.md § Backend Architecture](ARCHITECTURE.md#backend-architecture) cho cấu trúc
package đầy đủ.

### API versioning
Version nằm trong path (`/api/v1`), chưa có version thứ 2. Khi cần breaking change cho 1
endpoint đã public, tạo `/api/v2/{resource}` cho riêng endpoint đó thay vì đổi cả hệ thống —
chưa có tiền lệ thực tế nào phải làm việc này, đây là quy ước dự phòng, không phải đã áp dụng.

---

## 1. Auth

### 🔓 POST /auth/register
Request:
```json
{ "email": "an@example.com", "password": "Secret123!", "fullName": "Nguyễn An", "phone": "0901234567" }
```
Response `201`:
```json
{ "success": true, "data": {
  "user": { "id": 12, "email": "an@example.com", "fullName": "Nguyễn An", "role": "CUSTOMER" },
  "accessToken": "eyJhbGciOi...", "refreshToken": "eyJhbGciOi...", "expiresIn": 3600
} }
```
Lỗi: `409 CONFLICT` nếu email tồn tại.

### 🔓 POST /auth/login
Request: `{ "email": "an@example.com", "password": "Secret123!" }`
Response `200`: giống register (user + tokens). Lỗi: `401 UNAUTHENTICATED`.

### 🔓 POST /auth/refresh
Request: `{ "refreshToken": "eyJhbGciOi..." }`
Response `200`: `{ "accessToken": "...", "refreshToken": "...", "expiresIn": 3600 }`

### 🔐 POST /auth/logout
Vô hiệu refresh token hiện tại. Response `204` (no content).

---

## 2. User & Addresses

### 🔐 GET /users/me
Response `200`:
```json
{ "success": true, "data": {
  "id": 12, "email": "an@example.com", "fullName": "Nguyễn An",
  "phone": "0901234567", "role": "CUSTOMER", "createdAt": "2026-01-05T08:00:00Z"
} }
```

### 🔐 PUT /users/me
Request: `{ "fullName": "Nguyễn Văn An", "phone": "0907654321" }` → Response `200` user đã cập nhật.

### 🔐 GET /users/me/addresses
Response `200`: mảng địa chỉ.
```json
{ "success": true, "data": [
  { "id": 3, "recipientName": "Nguyễn An", "phone": "0901234567",
    "province": "Hà Nội", "district": "Cầu Giấy", "ward": "Dịch Vọng",
    "street": "12 Trần Thái Tông", "isDefault": true }
] }
```

### 🔐 POST /users/me/addresses
Request:
```json
{ "recipientName": "Nguyễn An", "phone": "0901234567", "province": "Hà Nội",
  "district": "Cầu Giấy", "ward": "Dịch Vọng", "street": "12 Trần Thái Tông", "isDefault": true }
```
Response `201`: địa chỉ vừa tạo.

### 🔐 PUT /users/me/addresses/{id} · DELETE /users/me/addresses/{id}
Cập nhật `200` / xóa `204`. Lỗi `404` nếu không thuộc user.

---

## 3. Catalog (Products, Brands, Categories)

### 🔓 GET /products
Query params:
| param | ví dụ | mô tả |
|-------|-------|-------|
| `q` | `nanoflare` | tìm theo tên/mô tả (fulltext) |
| `brand` | `yonex` | lọc theo slug thương hiệu |
| `category` | `vot-tan-cong` | lọc theo slug danh mục, **gồm cả danh mục con cháu** — `?category=giay-cau-long` trả cả giày nam lẫn giày nữ (ADR-020). Slug không tồn tại → 0 kết quả (không phải bỏ qua bộ lọc). |
| `attr` | `weight:4U,balance:head-heavy` | lọc theo thuộc tính |
| `priceMin` `priceMax` | `500000` `2000000` | khoảng giá |
| `sort` | `salePrice,asc` \| `ratingAvg,desc` | sắp xếp |
| `page` `size` | `0` `20` | phân trang |

Response `200` (phân trang):
```json
{ "success": true, "data": {
  "content": [
    { "id": 101, "name": "Yonex Nanoflare 800", "slug": "yonex-nanoflare-800",
      "brand": { "id": 1, "name": "Yonex", "slug": "yonex" },
      "basePrice": 3200000, "salePrice": 2890000,
      "ratingAvg": 4.7, "ratingCount": 34,
      "primaryImage": "https://cdn/.../nf800.jpg",
      "status": "ACTIVE" }
  ],
  "page": 0, "size": 20, "totalElements": 48, "totalPages": 3
} }
```

### 🔓 GET /products/{slug}
Response `200` (chi tiết đầy đủ):
```json
{ "success": true, "data": {
  "id": 101, "name": "Yonex Nanoflare 800", "slug": "yonex-nanoflare-800",
  "description": "Vợt tấn công tốc độ cao...",
  "brand": { "id": 1, "name": "Yonex", "slug": "yonex" },
  "category": { "id": 5, "name": "Vợt tấn công", "slug": "vot-tan-cong" },
  "basePrice": 3200000, "salePrice": 2890000,
  "ratingAvg": 4.7, "ratingCount": 34, "status": "ACTIVE",
  "attributes": [
    { "key": "weight", "value": "4U" },
    { "key": "balance", "value": "head-heavy" },
    { "key": "flex", "value": "stiff" },
    { "key": "string_tension", "value": "24-28 lbs" },
    { "key": "play_style", "value": "offensive" },
    { "key": "level", "value": "intermediate" }
  ],
  "variants": [
    { "id": 5001, "sku": "NF800-BLU-G5", "variantName": "Xanh / G5",
      "price": 2890000, "stockQuantity": 12 },
    { "id": 5002, "sku": "NF800-RED-G4", "variantName": "Đỏ / G4",
      "price": 2890000, "stockQuantity": 0 }
  ],
  "images": [
    { "url": "https://cdn/.../nf800-1.jpg", "isPrimary": true, "sortOrder": 0 },
    { "url": "https://cdn/.../nf800-2.jpg", "isPrimary": false, "sortOrder": 1 }
  ]
} }
```
Lỗi `404` nếu slug không tồn tại.

### 🔓 GET /brands · GET /categories
Response `200`: danh sách. `categories` trả cây (có `children`):
```json
{ "success": true, "data": [
  { "id": 1, "name": "Vợt cầu lông", "slug": "vot-cau-long",
    "children": [ { "id": 5, "name": "Vợt tấn công", "slug": "vot-tan-cong", "children": [] } ] }
] }
```

---

## 4. Cart

### 🔐 GET /cart
Response `200`:
```json
{ "success": true, "data": {
  "id": 77, "items": [
    { "id": 900, "variantId": 5001, "productName": "Yonex Nanoflare 800",
      "variantName": "Xanh / G5", "unitPrice": 2890000, "quantity": 2,
      "lineTotal": 5780000, "image": "https://cdn/.../nf800.jpg", "stockQuantity": 12 }
  ],
  "subtotal": 5780000, "itemCount": 1
} }
```

### 🔐 POST /cart/items
Request: `{ "variantId": 5001, "quantity": 1 }`
Response `200`: giỏ hàng đầy đủ (như GET /cart). Nếu variant đã có → cộng dồn quantity.
Lỗi `422 BUSINESS_RULE` nếu vượt tồn kho.

### 🔐 PUT /cart/items/{itemId}
Request: `{ "quantity": 3 }` → Response `200` giỏ hàng. `quantity: 0` = xóa item.

### 🔐 DELETE /cart/items/{itemId}
Response `200` giỏ hàng sau khi xóa.

### 🔐 DELETE /cart
Xóa toàn bộ giỏ. Response `204`.

---

## 5. Orders & Checkout

### 🔐 POST /orders  (checkout)
Request:
```json
{ "addressId": 3, "paymentMethod": "VNPAY", "note": "Giao giờ hành chính" }
```
> Server đọc giỏ hàng hiện tại, kiểm tra tồn kho, khóa & trừ kho, tạo đơn với snapshot.

Response `201`:
```json
{ "success": true, "data": {
  "id": 555, "orderCode": "BMT-20260808-0555", "status": "PENDING",
  "subtotalAmount": 5780000, "shippingFee": 30000, "totalAmount": 5810000,
  "items": [
    { "productName": "Yonex Nanoflare 800", "variantName": "Xanh / G5",
      "sku": "NF800-BLU-G5", "unitPrice": 2890000, "quantity": 2, "lineTotal": 5780000 }
  ],
  "shippingAddress": { "recipientName": "Nguyễn An", "phone": "0901234567",
    "province": "Hà Nội", "district": "Cầu Giấy", "ward": "Dịch Vọng", "street": "12 Trần Thái Tông" },
  "payment": { "method": "VNPAY", "status": "PENDING",
    "paymentUrl": "https://sandbox.vnpayment.vn/...redirect" },
  "createdAt": "2026-08-08T10:15:00Z"
} }
```
Lỗi `422 BUSINESS_RULE` nếu giỏ trống hoặc hết hàng.

### 🔐 GET /orders
Query: `?status=COMPLETED&page=0&size=10`. Response `200`: phân trang, mỗi phần tử là bản tóm tắt đơn.

### 🔐 GET /orders/{orderCode}
Response `200`: chi tiết đơn (như POST /orders). Lỗi `404` / `403` nếu không thuộc user.

### 🔐 POST /orders/{orderCode}/cancel
Chỉ cho phép khi status ∈ {PENDING}. Hoàn kho. Response `200` đơn với status `CANCELLED`.
Lỗi `422` nếu đơn đã thanh toán/đang giao.

---

## 6. Payments

### 🔐 POST /payments/vnpay/create
Tạo lại URL thanh toán cho đơn PENDING (nếu URL cũ hết hạn).
Request: `{ "orderCode": "BMT-20260808-0555" }`
Response `200`: `{ "paymentUrl": "https://sandbox.vnpayment.vn/..." }`

### 🔓 GET /payments/vnpay/return
Trang redirect người dùng quay về sau thanh toán (verify chữ ký, hiển thị kết quả).
Query: các tham số VNPay (`vnp_ResponseCode`, `vnp_TxnRef`, `vnp_SecureHash`…).
Response `302` redirect về frontend `/checkout/result?status=success`.

### 🔓 POST /payments/vnpay/ipn  (webhook — server-to-server)
Không cần JWT; **bắt buộc verify `vnp_SecureHash`**. Cập nhật `payments.status` + `orders.status`.
Response `200`: `{ "RspCode": "00", "Message": "Confirm Success" }` (định dạng VNPay yêu cầu).

---

## 7. Reviews

> Đã cài đặt (Phase 3). Định danh sản phẩm dùng **slug**, không phải id — thống nhất với
> `GET /products/{slug}` ở § 3.

### 🔓 GET /products/{slug}/reviews
Query: `?page=0&size=10`. Sắp xếp cố định `createdAt desc`. Response `200` phân trang:
```json
{ "content": [
  { "id": 40, "userId": 7, "userFullName": "Nguyễn An", "rating": 5,
    "comment": "Vợt nhẹ, đập rất đã.", "createdAt": "2026-07-20T09:00:00Z" }
], "page": 0, "size": 10, "totalElements": 1, "totalPages": 1 }
```
`404` nếu sản phẩm không tồn tại hoặc đã bị ẩn (`status = HIDDEN`).

### 🔐 POST /products/{slug}/reviews
Request: `{ "rating": 5, "comment": "Rất tốt" }` — `rating` bắt buộc 1..5, `comment` tối đa 2000 ký tự.
Response `201` review vừa tạo. Server tính lại `ratingAvg`/`ratingCount` của sản phẩm trong cùng
transaction.
- `409 CONFLICT` nếu user đã đánh giá sản phẩm này rồi (mỗi user 1 đánh giá / 1 sản phẩm).
- `400 VALIDATION_ERROR` nếu rating ngoài 1..5.

**Không áp dụng rule verified-purchase**: schema hiện không lưu thông tin "đã mua hay chưa", nên
ai đăng nhập cũng đánh giá được. Muốn đổi phải có ADR mới + migration.

### 🔐 PUT /reviews/{id} · DELETE /reviews/{id}
Chỉ chủ sở hữu review. Sửa `200` / xóa `204`. Cả hai đều tính lại rating của sản phẩm.
`404` nếu review không tồn tại hoặc không thuộc về user đang đăng nhập.

---

## 8. Media (upload ảnh)

> Đã cài đặt (Phase 3). Lưu trên local disk sau interface `StorageService` — xem **ADR-014**.

### 👑 POST /admin/media/upload  (chỉ ADMIN)
`multipart/form-data`, field `file`. Response `201`:
```json
{ "key": "products/0de62baf-fc44-4279-bb70-f964b631e6e0.png",
  "url": "/api/v1/media/products/0de62baf-fc44-4279-bb70-f964b631e6e0.png" }
```
Quy tắc kiểm tra (đều trả `400 VALIDATION_ERROR` nếu vi phạm):
- Chỉ nhận JPEG/PNG/WEBP, xác định bằng **magic bytes** — đổi đuôi file không qua mặt được.
- Tối đa 5MB (`app.storage.max-file-size`).
- Tên file trên disk là UUID do server sinh, không dùng tên client gửi lên.

Upload chỉ trả `key`/`url`; **gắn ảnh vào sản phẩm là bước riêng** (`POST /admin/products/{id}/images`).

### 👑 DELETE /admin/media?key=...  (chỉ ADMIN)
`key` truyền qua query param vì chứa dấu `/` (path variable sẽ bị cắt). Response `204`.

### 🔓 GET /api/v1/media/{key}
Trả file ảnh (do Spring ResourceHandler phục vụ). `404` nếu không tồn tại.

---

## 9. Admin

> Đã cài đặt (Phase 3). Phân quyền: **STAFF vận hành, ADMIN toàn quyền** — xem **ADR-015** và
> ma trận đầy đủ trong [PHASE3_SCOPE.md](PHASE3_SCOPE.md). Quy tắc khai báo tập trung ở
> `common/config/SecurityConfig`, không rải `@PreAuthorize`.

### 9.1 Orders — 👑 STAFF + ADMIN

#### GET /admin/orders
Query: `?status=&orderCode=&email=&from=&to=&page=0&size=20` (`from`/`to` dạng ISO-8601).
Response phân trang `AdminOrderSummaryResponse`:
```json
{ "id": 6, "orderCode": "BMT-20260809-00006", "status": "COMPLETED",
  "customerEmail": "an@example.com", "customerName": "Nguyễn An",
  "totalAmount": 4500000.00, "itemCount": 1, "createdAt": "2026-08-09T05:29:00Z" }
```

#### GET /admin/orders/{orderCode}
Chi tiết đầy đủ: thông tin khách, items (snapshot), snapshot địa chỉ, **danh sách mọi payment
attempt** (1 đơn có thể nhiều lần thử thanh toán — ADR-008).

#### PATCH /admin/orders/{orderCode}/status
Request: `{ "status": "SHIPPING" }`. Chỉ chấp nhận chuyển trạng thái đúng state machine
(xem Phụ lục cuối file) → sai thì `422 BUSINESS_RULE`.

Chuyển sang **CANCELLED hoặc REFUNDED sẽ HOÀN KHO** (có khóa row `SELECT ... FOR UPDATE`) —
xem ADR-016.

⚠️ `PAID → REFUNDED` **chỉ đổi trạng thái trong DB, KHÔNG gọi API hoàn tiền của VNPay**. Tiền
phải được hoàn thủ công qua cổng VNPay. Đừng hiểu nhầm là tiền đã về tài khoản khách.

### 9.2 Inventory — 👑 STAFF + ADMIN

#### GET /admin/inventory
Query: `?q=<sku|tên sản phẩm>&lowStock=true&page=&size=`. `lowStock` lọc theo ngưỡng
`app.inventory.low-stock-threshold` (mặc định 5).
```json
{ "variantId": 12, "sku": "TESTP3-BLU-G5", "variantName": "Xanh / G5",
  "productId": 9, "productName": "Test Racket P3", "stockQuantity": 12, "lowStock": false }
```

#### PATCH /admin/inventory/{variantId}
Request: `{ "delta": 50, "reason": "Nhập hàng" }` — dùng **delta** (cộng/trừ), không set giá trị
tuyệt đối, để 2 admin thao tác đồng thời không ghi đè nhau. Luôn khóa row khi ghi.
- `422 BUSINESS_RULE` nếu `delta = 0` hoặc kết quả âm.
- `reason` hiện **chỉ ghi vào log**, chưa lưu DB (bảng `stock_movements` ngoài phạm vi Phase 3).

### 9.3 Products, Brands, Categories — 👑 GET: STAFF + ADMIN · ghi: chỉ ADMIN

#### GET /admin/products
Query: `?q=&status=&page=&size=`. Khác bản public: **hiện cả sản phẩm `HIDDEN`**, kèm
`variantCount` và `totalStock`.

#### GET /admin/products/{id}
Trả `ProductDetailResponse` giống endpoint public (kèm attributes/variants/images có `id`).

#### POST /admin/products · PUT /admin/products/{id}
```json
{ "name": "Victor Thruster K", "slug": "victor-thruster-k", "description": "...",
  "brandId": 2, "categoryId": 5, "basePrice": 2500000, "salePrice": null, "status": "ACTIVE" }
```
`201` / `200`. `409 CONFLICT` nếu trùng slug.
Variants/attributes/images tạo bằng các endpoint con bên dưới, **không nhét chung vào body này**.

#### DELETE /admin/products/{id}
**Xóa MỀM**: đặt `status = HIDDEN`, không xóa row — `order_items` tham chiếu `product_variants`
với `ON DELETE RESTRICT`, xóa cứng sẽ làm vỡ đơn hàng cũ. Response `204`.
`409` nếu sản phẩm đã ở trạng thái HIDDEN.

Sau khi ẩn: biến mất khỏi `GET /products` và `GET /products/{slug}` (404), và **không thêm vào giỏ
hay checkout được nữa**.

#### POST/PUT/DELETE /admin/products/{id}/variants[/{variantId}]
Body: `{ "sku": "TK-BLK-G5", "variantName": "Đen / G5", "priceOverride": null, "stockQuantity": 20 }`.
- `409` nếu trùng SKU.
- Xóa: `409` nếu biến thể **đã nằm trong đơn hàng nào đó**.

#### PUT /admin/products/{id}/attributes
Ghi đè **toàn bộ** bộ key-value: `{ "attributes": { "weight": "4U", "balance": "head-heavy" } }`.
Cấu trúc key-value là nền tảng cho AI tư vấn Phase 4 — không thay bằng cột cứng.

#### POST /admin/products/{id}/images · DELETE .../images/{imageId} · PATCH .../images/{imageId}/primary
Body khi thêm: `{ "url": "/api/v1/media/products/abc.png", "sortOrder": 0, "isPrimary": true }`.
Đặt ảnh đại diện sẽ **tự bỏ cờ primary của các ảnh khác** (DB không có ràng buộc này).

#### CRUD /admin/brands · /admin/categories
- Brand: `{ "name": "Victor", "slug": "victor", "logoUrl": null, "description": null }`
- Category: `{ "name": "Vợt cầu lông", "slug": "vot-cau-long", "parentId": null, "sortOrder": 0 }`
- `409` khi trùng slug, hoặc khi xóa brand/category **đang có sản phẩm** (hoặc danh mục con).
- `422` khi đặt danh mục làm cha của chính nó / tạo vòng lặp trong cây.
- Đọc danh sách vẫn dùng endpoint public `GET /brands`, `GET /categories`.

### 9.4 Users — 👑 chỉ ADMIN

| Endpoint | Ghi chú |
|---|---|
| `GET /admin/users?q=&page=&size=` | Tìm theo email hoặc họ tên. Không bao giờ trả `passwordHash`. |
| `GET /admin/users/{id}` | Kèm `orderCount` (danh sách thì `orderCount = null` để tránh N+1). |
| `PATCH /admin/users/{id}/role` | `{ "role": "STAFF" }` |
| `PATCH /admin/users/{id}/status` | `{ "active": false }` — khóa/mở khóa tài khoản |

`422 BUSINESS_RULE` nếu ADMIN tự đổi role hoặc tự khóa chính mình.

⚠️ **Khóa tài khoản KHÔNG phải khóa tức thì.** Hệ thống dùng JWT stateless, chưa có cơ chế thu hồi
token. Khóa chặn được lần **đăng nhập** sau và việc **làm mới token** (`POST /auth/refresh` → 401),
nhưng access token đã cấp vẫn dùng được tới khi hết hạn (mặc định 1 giờ).

### 9.5 Reviews (kiểm duyệt) — 👑 STAFF + ADMIN

#### DELETE /admin/reviews/{id}
Xóa review vi phạm của bất kỳ ai, `204`, và tính lại rating sản phẩm.
Phase 3 chỉ có **xóa cứng** — bảng `reviews` không có cột `status`/`is_hidden` nên chưa ẩn mềm được.

### 9.6 Dashboard — 👑 chỉ ADMIN

#### GET /admin/dashboard/summary
Query: `?from=&to=` (ISO-8601). Không truyền thì mặc định **30 ngày gần nhất**.
```json
{ "from": "2026-07-10T05:29:56Z", "to": "2026-08-09T05:29:56Z",
  "revenue": 7390000.00, "paidOrderCount": 2,
  "orderCountByStatus": { "PENDING": 1, "PAID": 1, "SHIPPING": 0, "DELIVERED": 0,
                          "COMPLETED": 1, "CANCELLED": 3, "REFUNDED": 0 },
  "lowStockVariantCount": 1 }
```

#### GET /admin/dashboard/top-products
Query: `?from=&to=&limit=10` (tối đa 50).
```json
[ { "productId": 9, "productName": "Test Racket P3", "quantitySold": 3, "revenue": 4500000.00 } ]
```

**Cách tính doanh thu**: cộng từ `order_items`/`orders` với **giá snapshot lúc mua**, không join
sang `products` lấy giá hiện tại. Chỉ tính đơn `PAID/SHIPPING/DELIVERED/COMPLETED`; loại
`PENDING/CANCELLED/REFUNDED`.

---

## 10. AI Chatbot

> **Đã cài đặt (Phase 4) phần gateway.** Spring Boot chỉ nhận request, lưu `chat_sessions`/
> `chat_messages`, gọi AI Service (Python/FastAPI) qua HTTP nội bộ, kiểm chứng `productId` trả về,
> rồi trả kết quả — **không gọi Claude API, không embedding, không vector search** (ADR-006).
>
> ⚠️ **AI Service Python CHƯA tồn tại.** Ba endpoint dưới đây chạy được ngay, nhưng gửi tin nhắn
> khi chưa có AI Service sẽ trả `503 SERVICE_UNAVAILABLE` — xem cuối mục.

### 🔓/🔐 POST /chat/sessions
Tạo phiên chat. Body **tùy chọn**; không truyền thì `channel = WEB`.

Request (tùy chọn): `{ "channel": "WEB" }` — `WEB` hoặc `MOBILE`.

Response `201`:
```json
{ "sessionId": 4, "channel": "WEB", "createdAt": "2026-08-09T06:03:47Z" }
```
Có token thì phiên gắn với user; không token thì `chat_sessions.user_id = NULL` (khách vãng lai).

### 🔓/🔐 POST /chat/sessions/{sessionId}/messages
Request: `{ "content": "Tôi mới chơi, thích đập cầu, ngân sách 3 triệu" }` — bắt buộc, tối đa
2000 ký tự.

Response `200`:
```json
{ "role": "ASSISTANT",
  "content": "Với người mới thích tấn công và ngân sách 3 triệu, mình gợi ý...",
  "recommendedProducts": [
    { "id": 12, "name": "Victor Brave Sword 12", "slug": "victor-brave-sword-12",
      "brand": { "id": 3, "name": "Victor", "slug": "victor" },
      "basePrice": 1600000.00, "salePrice": 1450000.00,
      "ratingAvg": 4.60, "ratingCount": 18,
      "primaryImage": "/api/v1/media/products/bs12.png", "status": "ACTIVE" } ] }
```

`recommendedProducts` dùng đúng `ProductSummaryResponse` như `GET /products`, nên frontend render
lại được card sản phẩm y hệt trang danh sách.

**Gateway KHÔNG tin danh sách `productId` do AI trả về** (ADR-018): id không tồn tại hoặc sản phẩm
`HIDDEN` bị loại bỏ, thứ tự xếp hạng của AI được giữ nguyên, và chỉ id đã lọc mới lưu vào
`chat_messages.retrieved_product_ids`. Số id bị loại được ghi vào log ở mức WARN.

Lỗi: `404` nếu phiên không tồn tại (hoặc là phiên của user khác), `400` nếu `content` rỗng/quá dài,
`503` nếu AI Service không phản hồi.

### 🔐 GET /chat/sessions/{sessionId}/messages
Lịch sử hội thoại, phân trang, thứ tự **cũ → mới** (`?page=0&size=50`, tối đa 100).

```json
{ "content": [
    { "id": 3, "role": "USER", "content": "Tôi mới chơi...",
      "retrievedProductIds": null, "createdAt": "2026-08-09T06:05:20Z" },
    { "id": 4, "role": "ASSISTANT", "content": "Với người mới...",
      "retrievedProductIds": [12, 34], "createdAt": "2026-08-09T06:05:25Z" }
  ], "page": 0, "size": 50, "totalElements": 2, "totalPages": 1 }
```

**Quy tắc truy cập** (khác với 2 endpoint trên):
- Bắt buộc đăng nhập → `401` nếu không có token.
- Chỉ chủ phiên đọc được → `404` (không phải 403) nếu là phiên của người khác, để không lộ sự tồn
  tại của phiên đó.
- **Phiên của khách vãng lai (`user_id = NULL`) không đọc lại được** → `404`, kể cả khi đã đăng
  nhập: không có chủ sở hữu để đối chiếu quyền.

⚠️ **Hạn chế đã biết của chat ẩn danh:** `sessionId` là số tuần tự nên đoán được, và phiên ẩn danh
không có chủ sở hữu — người khác *gửi thêm tin nhắn* vào phiên ẩn danh của bạn được (chỉ *đọc* mới
bị chặn). Chấp nhận ở giai đoạn này vì nội dung là tư vấn mua vợt, không nhạy cảm. Muốn chặn hẳn thì
cần token phiên ẩn danh — đó là thay đổi thiết kế, cần ADR mới.

### Khi AI Service chưa chạy
```json
{ "success": false, "data": null,
  "error": { "code": "SERVICE_UNAVAILABLE",
             "message": "Trợ lý AI hiện không phản hồi, vui lòng thử lại sau" },
  "timestamp": "2026-08-09T06:03:58Z" }
```
HTTP `503`. Mọi lỗi gọi AI Service (timeout, connection refused, body sai định dạng) đều quy về mã
này — client phân biệt được "trợ lý tạm thời hỏng" với lỗi hệ thống thật (`500 INTERNAL_ERROR`).
Tin nhắn của người dùng **vẫn đã được lưu** vào `chat_messages` trước khi gọi AI Service.

### Streaming (CHƯA làm)
Bản nháp trước của tài liệu này đề xuất `GET /chat/sessions/{id}/stream` bằng SSE. **Không cài đặt ở
Phase 4** — trả một lần cho đơn giản và giữ đúng envelope `ApiResponse` (SSE không bọc được trong
envelope). Xem note ở cuối ADR-018.

---

## Phụ lục — State machine đơn hàng

```
PENDING ──(thanh toán thành công)──► PAID ──► SHIPPING ──► DELIVERED ──► COMPLETED
   │                                   │
   ├──(hủy)──► CANCELLED               └──(hoàn tiền)──► REFUNDED
   └──(hết hạn thanh toán)──► CANCELLED
```
Backend chỉ chấp nhận chuyển trạng thái theo các mũi tên hợp lệ; sai → `422 BUSINESS_RULE`.
