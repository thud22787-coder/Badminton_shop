# DATABASE.md

> Đọc [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) trước nếu chưa đọc. Nguồn sự thật duy nhất cho
> schema là các file Flyway tại `src/main/resources/db/migration/V1..V9`, KHÔNG phải file này —
> nếu tài liệu này và migration lệch nhau, migration luôn đúng, hãy cập nhật lại tài liệu.

## Nguyên tắc bắt buộc

- **`ddl-auto: validate`** — Hibernate không tự sinh/sửa schema, chỉ kiểm tra entity khớp DB.
- **Mọi thay đổi schema PHẢI qua migration mới** (`V10__ten_migration.sql`). **Không sửa file
  migration đã áp dụng** (V1–V9), kể cả để "sửa lỗi chính tả" — tạo migration mới.
- Charset `utf8mb4`, engine `InnoDB` cho mọi bảng.

## Entity List

| # | Entity (Java) | Bảng (MySQL) | Package | Có JPA entity? |
|---|---|---|---|---|
| 1 | `User` | `users` | `user.entity` | ✅ |
| 2 | `Address` | `addresses` | `user.entity` | ✅ |
| 3 | `Category` | `categories` | `catalog.entity` | ✅ |
| 4 | `Brand` | `brands` | `catalog.entity` | ✅ |
| 5 | `Product` | `products` | `catalog.entity` | ✅ |
| 6 | `ProductAttribute` | `product_attributes` | `catalog.entity` | ✅ |
| 7 | `ProductVariant` | `product_variants` | `catalog.entity` | ✅ |
| 8 | `ProductImage` | `product_images` | `catalog.entity` | ✅ |
| 9 | `Cart` | `carts` | `cart.entity` | ✅ |
| 10 | `CartItem` | `cart_items` | `cart.entity` | ✅ |
| 11 | `Order` | `orders` | `order.entity` | ✅ |
| 12 | `OrderItem` | `order_items` | `order.entity` | ✅ |
| 13 | `Payment` | `payments` | `payment.entity` | ✅ |
| — | *(chưa có)* | `chat_sessions` | — | ❌ Schema tồn tại (Flyway V6), **chưa có entity Java** — thuộc Phase 4 (AI) |
| — | *(chưa có)* | `chat_messages` | — | ❌ Schema tồn tại (Flyway V6), **chưa có entity Java** — thuộc Phase 4 (AI) |

`ShippingAddressSnapshot` (`order.entity`) KHÔNG phải bảng riêng — là POJO map vào cột JSON
`orders.shipping_address` qua `@JdbcTypeCode(SqlTypes.JSON)`.

**Enums:** `Role` (user), `ProductStatus` (catalog), `OrderStatus` (order),
`PaymentMethod`/`PaymentStatus` (payment) — map bằng `@Enumerated(EnumType.STRING)` khớp
`ENUM(...)` ở MySQL.

## ERD (Mermaid)

```mermaid
erDiagram
  users ||--o{ addresses : "có"
  users ||--o| carts : "sở hữu"
  users ||--o{ orders : "đặt"

  categories ||--o{ categories : "danh mục cha"
  categories ||--o{ products : "phân loại"
  brands ||--o{ products : "thương hiệu"

  products ||--o{ product_attributes : "thông số"
  products ||--o{ product_variants : "biến thể"
  products ||--o{ product_images : "hình ảnh"

  carts ||--o{ cart_items : "chứa"
  product_variants ||--o{ cart_items : "là"

  orders ||--o{ order_items : "gồm"
  orders ||--o{ payments : "có thể nhiều lần thử"
  product_variants ||--o{ order_items : "là"

  users {
    bigint id PK
    string email UK
    string password_hash
    string full_name
    string phone
    enum role "CUSTOMER|STAFF|ADMIN"
    boolean is_active
  }
  addresses {
    bigint id PK
    bigint user_id FK
    string recipient_name
    string phone
    string province
    string district
    string ward
    string street
    boolean is_default
  }
  categories {
    bigint id PK
    bigint parent_id FK "tự tham chiếu, NULL = gốc"
    string name
    string slug UK
    int sort_order
  }
  brands {
    bigint id PK
    string name
    string slug UK
    string logo_url
    text description
  }
  products {
    bigint id PK
    bigint brand_id FK
    bigint category_id FK
    string name
    string slug UK
    text description
    decimal base_price
    decimal sale_price "NULL = không giảm giá"
    enum status "ACTIVE|HIDDEN|OUT_OF_STOCK"
    decimal rating_avg
    int rating_count
  }
  product_attributes {
    bigint id PK
    bigint product_id FK
    string attr_key "weight|balance|flex|string_tension|play_style|level..."
    string attr_value
  }
  product_variants {
    bigint id PK
    bigint product_id FK
    string sku UK
    string variant_name
    decimal price_override "NULL = dùng giá product"
    int stock_quantity
  }
  product_images {
    bigint id PK
    bigint product_id FK
    string url
    int sort_order
    boolean is_primary
  }
  carts {
    bigint id PK
    bigint user_id FK UK "1 user = 1 cart"
  }
  cart_items {
    bigint id PK
    bigint cart_id FK
    bigint variant_id FK
    int quantity
  }
  orders {
    bigint id PK
    bigint user_id FK
    string order_code UK "BMT-yyyyMMdd-00001"
    enum status "PENDING|PAID|SHIPPING|DELIVERED|COMPLETED|CANCELLED|REFUNDED"
    decimal subtotal_amount
    decimal shipping_fee
    decimal total_amount
    json shipping_address "snapshot lúc đặt"
    string note
  }
  order_items {
    bigint id PK
    bigint order_id FK
    bigint variant_id FK
    string product_name "SNAPSHOT"
    string variant_name "SNAPSHOT"
    string sku "SNAPSHOT"
    decimal unit_price "SNAPSHOT giá lúc mua"
    int quantity
    decimal line_total
  }
  payments {
    bigint id PK
    bigint order_id FK "1-NHIỀU, không unique"
    enum method "COD|VNPAY|MOMO|BANK_TRANSFER"
    enum status "PENDING|SUCCESS|FAILED|REFUNDED"
    decimal amount
    string transaction_id "vnp_TxnRef, dùng để tra cứu lúc IPN"
    timestamp paid_at
  }
```

## Relationships — điểm cần lưu ý (không hiển nhiên từ tên cột)

| Quan hệ | Kiểu | Ghi chú |
|---|---|---|
| `users` → `carts` | 1–1 | `carts.user_id` UNIQUE — mỗi user đúng 1 giỏ hàng |
| `orders` → `payments` | 1–**nhiều** | **KHÔNG** unique `order_id` — quyết định có chủ đích để 1 đơn có nhiều payment attempt (VD: link VNPay cũ hết hạn → tạo attempt mới). Lấy payment "hiện hành" qua `Order.getLatestPayment()` (max theo `createdAt`), không phải join đơn giản. |
| `categories` → `categories` | tự tham chiếu | `parent_id` NULL = danh mục gốc. `CategoryService.listTree()` dựng cây trong bộ nhớ (không dùng recursive CTE). **Sản phẩm luôn gán vào danh mục lá**, không gán vào danh mục gốc — bộ lọc `?category=` khai triển gốc ra toàn bộ con cháu qua `CategoryService.collectCategoryIdsIncludingDescendants()` (ADR-020). |
| `order_items` → `product_variants` | N–1, `ON DELETE RESTRICT` | Không được xóa variant nếu đã có đơn hàng tham chiếu — bảo vệ lịch sử đơn |
| `cart_items` → `product_variants` | N–1, `ON DELETE CASCADE` | Xóa variant thì xóa luôn cart_items liên quan (chấp nhận được vì giỏ hàng không phải dữ liệu lịch sử) |
| `orders` → `users` | N–1, `ON DELETE RESTRICT` | Không được xóa user đã có đơn hàng |

## Important Fields — quy tắc nghiệp vụ gắn với field

- **`order_items.product_name` / `variant_name` / `sku` / `unit_price`** là **SNAPSHOT** tại thời
  điểm đặt hàng — KHÔNG BAO GIỜ join sang `products`/`product_variants` để lấy giá "hiện tại" cho
  đơn cũ. Giá sản phẩm đổi theo thời gian, đơn cũ phải giữ nguyên giá lúc mua.
- **`orders.shipping_address`** (JSON) cũng là snapshot — địa chỉ gốc của user (bảng `addresses`)
  có thể bị sửa/xóa sau đó, không ảnh hưởng đơn đã tạo.
- **`product_attributes`** dùng cấu trúc key-value (không phải cột cứng) để linh hoạt thêm thông
  số mới mà không cần migration — đây là nền tảng dữ liệu cho AI tư vấn (RAG) ở Phase 4. Giá trị
  `attr_key` hiện dùng trong seed data: `weight`, `balance`, `flex`, `string_tension`,
  `play_style`, `level`. Đây **không phải danh sách cố định/enum** — có thể thêm key mới, nhưng
  đổi tên key đã dùng cần cập nhật lại toàn bộ dữ liệu hiện có.
- **`product_variants.price_override`**: NULL nghĩa là dùng giá của `products`
  (`sale_price` nếu có, không thì `base_price`). Logic này tập trung ở
  `catalog.util.PriceCalculator.effectivePrice()` — **dùng lại hàm này ở mọi nơi cần giá hiệu
  lực**, không viết lại logic tương tự ở chỗ khác (đã thống nhất, xem DECISIONS.md).
- **`payments.transaction_id`** lưu `vnp_TxnRef` do hệ thống tự sinh (dạng
  `{orderCode}-{paymentId}`), KHÔNG phải mã giao dịch nội bộ của VNPay (`vnp_TransactionNo`) —
  hiện không có cột riêng lưu `vnp_TransactionNo`.
- **`orders.order_code`** sinh SAU khi insert (dùng `order.id` vừa có để build mã dạng
  `BMT-yyyyMMdd-00001`) — vì vậy insert đầu tiên dùng mã tạm (`TMP<nanoTime>`) rồi update lại
  trong cùng transaction. Xem `OrderService.checkout()`.
- **Tồn kho (`product_variants.stock_quantity`)** chỉ được sửa qua
  `ProductVariantRepository.findByIdForUpdate()` (khóa row `SELECT ... FOR UPDATE`) trong
  `OrderService.checkout()` (trừ) và `OrderService.cancel()` (hoàn). Không sửa trực tiếp qua
  `save()` thường ở bất kỳ luồng nào có thể chạy đồng thời.
- **Địa chỉ mặc định (`addresses.is_default`)**: khi tạo/sửa 1 địa chỉ thành `is_default=true`,
  service phải tự bỏ default của các địa chỉ khác cùng user (xem `UserService.clearExistingDefault`)
  — DB không có constraint đảm bảo "chỉ 1 default", tầng ứng dụng chịu trách nhiệm.

## Bảng đã tạo nhưng chưa dùng (chat_sessions, chat_messages)

Flyway V6 đã tạo `chat_sessions` (id, user_id nullable, channel, created_at) và `chat_messages`
(id, session_id, role, content, retrieved_product_ids JSON, token_usage, created_at) để chuẩn bị
cho Phase 4 (AI). **Hiện tại không có entity/repository/service Java nào thao tác 2 bảng này** —
đừng giả định có sẵn code liên quan khi bắt đầu Phase 4, phải viết từ đầu.
