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
| `category` | `vot-tan-cong` | lọc theo slug danh mục |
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

### 🔓 GET /products/{productId}/reviews
Query: `?page=0&size=10&sort=createdAt,desc`. Response `200` phân trang:
```json
{ "content": [
  { "id": 40, "rating": 5, "comment": "Vợt nhẹ, đập rất đã.",
    "user": { "fullName": "Nguyễn An" }, "createdAt": "2026-07-20T09:00:00Z" }
] }
```

### 🔐 POST /products/{productId}/reviews
Request: `{ "rating": 5, "comment": "Rất tốt" }`
Response `201` review vừa tạo. Server cập nhật `ratingAvg`/`ratingCount`.
Lỗi `409 CONFLICT` nếu user đã đánh giá; `422` nếu chưa từng mua (nếu áp dụng rule verified-purchase).

---

## 8. Media (upload ảnh) 👑

### 👑 POST /admin/media/upload
`multipart/form-data`, field `file`. Response `201`:
`{ "url": "https://cdn/.../abc.jpg", "key": "products/abc.jpg" }`

---

## 9. Admin 👑

### 👑 POST /admin/products
Request:
```json
{ "name": "Victor Thruster K", "brandId": 2, "categoryId": 5,
  "description": "...", "basePrice": 2500000, "salePrice": null, "status": "ACTIVE",
  "attributes": [ { "key": "weight", "value": "3U" }, { "key": "balance", "value": "head-heavy" } ],
  "variants": [ { "sku": "TK-BLK-G5", "variantName": "Đen / G5", "stockQuantity": 20 } ],
  "images": [ { "url": "https://cdn/.../tk.jpg", "isPrimary": true, "sortOrder": 0 } ] }
```
Response `201` sản phẩm đầy đủ.

### 👑 PUT /admin/products/{id} · DELETE /admin/products/{id}
Cập nhật `200` / xóa mềm (đặt `status=HIDDEN`) `204`.

### 👑 PUT /admin/products/{id}/variants/{variantId}/stock
Request: `{ "stockQuantity": 15 }` → Response `200`.

### 👑 CRUD /admin/brands · /admin/categories
Chuẩn REST (POST/PUT/DELETE), body giống phần catalog.

### 👑 GET /admin/orders
Query: `?status=&from=&to=&q=<orderCode|email>&page=&size=`. Response phân trang.

### 👑 PUT /admin/orders/{orderCode}/status
Request: `{ "status": "SHIPPING" }` — tuân theo state machine hợp lệ.
Response `200`. Lỗi `422` nếu chuyển trạng thái không hợp lệ.

### 👑 GET /admin/dashboard
Response `200`:
```json
{ "success": true, "data": {
  "revenueToday": 12500000, "revenueMonth": 340000000,
  "ordersPending": 8, "ordersToday": 23,
  "lowStockVariants": [ { "sku": "NF800-RED-G4", "stock": 0 } ],
  "topProducts": [ { "productId": 101, "name": "Yonex Nanoflare 800", "sold": 56 } ]
} }
```

---

## 10. AI Chatbot (giai đoạn 2)

> Spring Boot là **gateway**: nhận request, gọi AI Service (FastAPI) nội bộ, lưu `chat_messages`, trả về client. Client có thể dùng SSE/WebSocket để stream.

### 🔓/🔐 POST /chat/sessions
Tạo phiên chat (có thể ẩn danh). Response `201`: `{ "sessionId": 8891 }`

### 🔓/🔐 POST /chat/sessions/{sessionId}/messages
Request: `{ "content": "Tôi mới chơi, thích đập cầu, ngân sách 1.5 triệu" }`
Response `200`:
```json
{ "success": true, "data": {
  "role": "ASSISTANT",
  "content": "Với người mới thích tấn công và ngân sách 1.5 triệu, mình gợi ý...",
  "recommendedProducts": [
    { "id": 210, "name": "Victor Brave Sword 12", "slug": "victor-brave-sword-12",
      "salePrice": 1450000, "primaryImage": "https://cdn/.../bs12.jpg", "ratingAvg": 4.6 }
  ]
} }
```
> `recommendedProducts` lấy từ `retrieved_product_ids` mà RAG trả về → frontend render card sản phẩm.

### 🔐 GET /chat/sessions/{sessionId}/messages
Lịch sử hội thoại (phân trang, `sort=createdAt,asc`).

### Streaming (khuyến nghị)
`GET /chat/sessions/{sessionId}/stream?message=...` với `Accept: text/event-stream` (SSE):
```
event: token   data: {"delta": "Với "}
event: token   data: {"delta": "người mới "}
event: products data: {"products": [ ... ]}
event: done    data: {}
```

---

## Phụ lục — State machine đơn hàng

```
PENDING ──(thanh toán thành công)──► PAID ──► SHIPPING ──► DELIVERED ──► COMPLETED
   │                                   │
   ├──(hủy)──► CANCELLED               └──(hoàn tiền)──► REFUNDED
   └──(hết hạn thanh toán)──► CANCELLED
```
Backend chỉ chấp nhận chuyển trạng thái theo các mũi tên hợp lệ; sai → `422 BUSINESS_RULE`.
