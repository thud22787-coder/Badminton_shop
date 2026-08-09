# PROJECT_CONTEXT.md

> Tài liệu nền — đọc đầu tiên trước khi làm bất kỳ việc gì trên project này.

## Project Overview

**Badminton Shop** là website thương mại điện tử bán **đồ cầu lông nói chung**: vợt, giày, quả
cầu, túi & balo, phụ kiện (cước, quấn cán, bảo hộ) và trang phục — xem ADR-020 (2026-08-09, mở
rộng từ phạm vi ban đầu "chỉ bán vợt"). Backend là Spring Boot
REST API; frontend là **React (Vite + TypeScript + Tailwind CSS) trong thư mục con `frontend/`
của cùng repo này** — xem ADR-019 (2026-08-09, thay cho kế hoạch "repo riêng" ban đầu).
Giai đoạn sau sẽ tích hợp chatbot AI tư vấn chọn vợt dựa trên kỹ thuật RAG (Retrieval-Augmented
Generation).

Repo `Badminton_shop` chứa **cả backend (`src/`, Maven) lẫn frontend (`frontend/`, npm)** —
hai codebase độc lập, build pipeline riêng, nhưng chung 1 repo Git (monorepo).

## Business Goals

- Bán đồ cầu lông trực tuyến: duyệt sản phẩm theo ngành hàng, lọc theo thông số kỹ thuật và
  khoảng giá, đặt hàng, thanh toán.
- Bán kèm phụ kiện theo vợt (cước, quấn cán, quả cầu, túi) để tăng giá trị mỗi đơn hàng — lý do
  chính của việc mở rộng ngành hàng ở ADR-020.
- Sau khi vận hành ổn định, dùng AI chatbot để tư vấn chọn vợt phù hợp — giảm tỷ lệ khách rời đi
  vì không biết chọn vợt nào, tăng chuyển đổi bằng gợi ý cá nhân hóa theo nhu cầu (trình độ, lối
  chơi, ngân sách).

## Target Users

- **Khách hàng (CUSTOMER)**: người chơi cầu lông ở mọi trình độ (mới bắt đầu → nâng cao), tìm mua
  vợt phù hợp với lối chơi (tấn công / phòng thủ / toàn diện) và ngân sách.
- **Nhân viên (STAFF)** và **Quản trị viên (ADMIN)**: quản lý sản phẩm, đơn hàng, tồn kho (module
  admin thuộc Phase 3, chưa code tại thời điểm viết tài liệu).

## Main Features

Đã hoàn thành (xem chi tiết trạng thái tại [CURRENT_STATE.md](CURRENT_STATE.md)):

- Đăng ký / đăng nhập / JWT (access + refresh token)
- Quản lý hồ sơ cá nhân + sổ địa chỉ giao hàng
- Duyệt/lọc/tìm kiếm sản phẩm theo thương hiệu, danh mục, khoảng giá, thuộc tính kỹ thuật vợt
  (trọng lượng, điểm cân bằng, độ cứng đũa, lối chơi, trình độ...)
- Giỏ hàng: thêm/sửa/xóa, kiểm tra tồn kho
- Đặt hàng (checkout): snapshot giá + địa chỉ, trừ kho có khóa row, sinh mã đơn
- Thanh toán VNPay: build URL, verify chữ ký, webhook IPN cập nhật trạng thái

Chưa bắt đầu: đánh giá sản phẩm (reviews), upload ảnh (media), trang quản trị (admin), chatbot AI.

## Tech Stack

| Layer | Công nghệ | Phiên bản |
|---|---|---|
| Backend framework | Spring Boot | 3.3.5 |
| Ngôn ngữ | Java | 21 |
| Database | MySQL | 8.4 (dev qua Docker) |
| Cache/session | Redis | 7 (đã cấu hình, **chưa dùng thực tế trong code** — dependency có sẵn cho tương lai) |
| Migration | Flyway | theo Spring Boot 3.3.5 BOM |
| Auth | Spring Security + JWT (jjwt 0.12.6) | — |
| Build tool | Maven | — |
| API docs | springdoc-openapi (Swagger UI) | 2.6.0 |
| Mapping entity↔DTO | Viết tay (plain static methods); MapStruct có trong `pom.xml` nhưng **chưa dùng thực tế** | 1.6.3 |
| Payment gateway | VNPay (sandbox) | — |
| Containerization (dev) | Docker Compose (MySQL + Redis + Adminer) | — |
| Frontend | React (repo riêng, **chưa bắt đầu**) | — |
| AI / RAG | Chưa code — xem [ARCHITECTURE.md § AI chatbot architecture](ARCHITECTURE.md) cho thiết kế dự kiến | — |

## Important Constraints

- **Schema do Flyway quản lý tuyệt đối.** `spring.jpa.hibernate.ddl-auto=validate` — Hibernate
  KHÔNG được tự sinh/sửa schema. Mọi thay đổi DB phải qua migration file mới (`V9__...`), không
  sửa migration cũ đã áp dụng. Xem [DATABASE.md](DATABASE.md).
- **Envelope response thống nhất** cho mọi API: `ApiResponse<T>` — xem [API.md](API.md). Không
  trả response thô ngoài envelope này.
- **Snapshot dữ liệu tại thời điểm giao dịch**: `order_items` lưu tên/giá/SKU tại lúc mua,
  `orders.shipping_address` lưu snapshot địa chỉ — vì giá và thông tin địa chỉ có thể đổi sau
  khi đơn đã tạo. Không bao giờ join ngược để lấy giá "hiện tại" cho đơn cũ.
  quan trọng.
- **Tồn kho phải khóa row khi trừ/hoàn** (`SELECT ... FOR UPDATE` qua
  `ProductVariantRepository.findByIdForUpdate`) để tránh bán vượt kho khi có nhiều request đồng
  thời. Không được trừ kho bằng cách đọc-rồi-ghi không khóa.
- **`product_attributes` (key-value) là nền tảng cho AI tư vấn sau này** — không được đơn giản
  hóa/xóa cấu trúc này dù hiện tại chỉ dùng để lọc sản phẩm thông thường.
- **Không lưu bí mật trong code.** JWT secret, mật khẩu DB, API key... chỉ qua biến môi trường
  (`.env`, không commit). Xem `.env.example`.
- Dự án dùng tiếng Việt cho tài liệu, thông báo lỗi, và một phần comment code; tên biến/class vẫn
  tiếng Anh theo chuẩn Java. UTF-8 phải đúng end-to-end (đã verify: request → MySQL → response).

## AI Chatbot Goals (giai đoạn sau — chưa code)

Mục tiêu: chatbot tư vấn chọn vợt cầu lông dựa trên nhu cầu người dùng (trình độ, lối chơi, ngân
sách, cảm giác vợt mong muốn), dùng kiến trúc RAG:

1. Truy hồi (retrieval) sản phẩm phù hợp từ catalog dựa trên **hybrid search**: lọc cứng theo
   filter (giá, tồn kho, thương hiệu — query trực tiếp MySQL qua backend hiện có) kết hợp tìm
   kiếm ngữ nghĩa (vector search trên `product_attributes` + mô tả sản phẩm).
2. Sinh câu trả lời tư vấn bằng LLM (Claude API), có structured output để trả về danh sách
   `productId` hợp lệ (không bịa sản phẩm không tồn tại).
3. AI service là **service riêng biệt** (Python, ngoài phạm vi repo backend này), giao tiếp với
   Spring Boot qua HTTP nội bộ — Spring Boot đóng vai trò gateway, không tự chạy model.

Chi tiết kiến trúc dự kiến: xem [ARCHITECTURE.md](ARCHITECTURE.md).

## Xem tiếp

- [ARCHITECTURE.md](ARCHITECTURE.md) — kiến trúc hệ thống chi tiết
- [DATABASE.md](DATABASE.md) — schema, ERD, quy tắc dữ liệu
- [API.md](API.md) — quy ước REST API
- [DECISIONS.md](DECISIONS.md) — lịch sử quyết định kiến trúc (ADR)
- [CURRENT_STATE.md](CURRENT_STATE.md) — trạng thái công việc hiện tại
- [PHASE3_SCOPE.md](PHASE3_SCOPE.md) — phạm vi đã chốt cho Phase 3 (review · media · admin)
- [HANDOVER.md](HANDOVER.md) — tóm tắt để chuyển sang conversation mới
