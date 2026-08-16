# Flyway Migrations — Badminton Shop

Thứ tự chạy tự động theo số phiên bản khi Spring Boot khởi động.

| File | Nội dung |
|------|----------|
| `V1__core_users.sql`      | `users`, `addresses` |
| `V2__catalog.sql`         | `categories`, `brands`, `products`, `product_attributes`, `product_variants`, `product_images` |
| `V3__cart.sql`            | `carts`, `cart_items` |
| `V4__orders_payments.sql` | `orders`, `order_items`, `payments` |
| `V5__reviews.sql`         | `reviews` |
| `V6__ai_chat.sql`         | `chat_sessions`, `chat_messages` (giai đoạn 2) |
| `V7__seed_reference_data.sql` | Seed thương hiệu & danh mục |
| `V8__seed_sample_products.sql` | Seed 8 sản phẩm mẫu (attributes/variants/images) để test API |

## Quy ước
- **Không bao giờ sửa file migration đã chạy** trên môi trường chung. Thay đổi = tạo file `V8__...` mới.
- Tên: `V<số>__<mô_tả_snake_case>.sql` (hai dấu gạch dưới).
- Charset `utf8mb4`, engine `InnoDB` cho mọi bảng.

## Cấu hình `application.yml`

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/badminton_shop?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh
    username: root
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate      # Flyway quản lý schema, Hibernate chỉ validate
    open-in-view: false
  flyway:
    enabled: true
    baseline-on-migrate: true
    locations: classpath:db/migration
```

## Dependency (Maven)
```xml
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-mysql</artifactId>
</dependency>
```

> Tạo DB trước khi chạy app: `CREATE DATABASE badminton_shop CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`
