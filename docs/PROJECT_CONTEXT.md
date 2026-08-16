# PROJECT_CONTEXT.md

> Tài liệu nền — đọc đầu tiên trước khi làm bất kỳ việc gì trên project này.

## Project Overview

**Badminton Shop** là website thương mại điện tử bán **đồ cầu lông nói chung**: vợt, giày, quả
cầu, túi & balo, phụ kiện (cước, quấn cán, bảo hộ) và trang phục — xem ADR-020 (2026-08-09, mở
rộng từ phạm vi ban đầu "chỉ bán vợt"). Backend là Spring Boot
REST API; frontend là **React (Vite + TypeScript + Tailwind CSS) trong thư mục con `frontend/`
của cùng repo này** — xem ADR-019 (2026-08-09, thay cho kế hoạch "repo riêng" ban đầu).
Chatbot AI tư vấn (RAG) **đã hoàn thành 2026-08-16** — chạy ở service riêng `ai-service/`
(Python/FastAPI + OpenAI), xem ADR-021.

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
- **Nhân viên (STAFF)** và **Quản trị viên (ADMIN)**: quản lý sản phẩm, đơn hàng, tồn kho —
  trang quản trị đã có ở cả backend lẫn frontend.

## Main Features

Đã hoàn thành (xem chi tiết trạng thái tại [CURRENT_STATE.md](CURRENT_STATE.md)):

- Đăng ký / đăng nhập / JWT (access + refresh token)
- Quản lý hồ sơ cá nhân + sổ địa chỉ giao hàng
- Duyệt/lọc/tìm kiếm sản phẩm theo thương hiệu, danh mục, khoảng giá, thuộc tính kỹ thuật vợt
  (trọng lượng, điểm cân bằng, độ cứng đũa, lối chơi, trình độ...)
- Giỏ hàng: thêm/sửa/xóa, kiểm tra tồn kho
- Đặt hàng (checkout): snapshot giá + địa chỉ, trừ kho có khóa row, sinh mã đơn
- Thanh toán VNPay: build URL, verify chữ ký, webhook IPN cập nhật trạng thái

- Đánh giá sản phẩm (reviews), upload ảnh (media), trang quản trị (admin) — Phase 3
- **Chatbot AI tư vấn** — Phase 4, chạy end-to-end với dữ liệu thật

Chưa bắt đầu: xem mục "Not Started" trong [CURRENT_STATE.md](CURRENT_STATE.md).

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
| Frontend | React + Vite + TypeScript + Tailwind, trong `frontend/` (ADR-019) | React 19 |
| AI Service | Python + FastAPI, trong `ai-service/` (ADR-006, ADR-021) | Python 3.12 |
| LLM | OpenAI `gpt-4o-mini` — truy hồi trực tiếp từ MySQL, không vector DB (ADR-021) | — |

## Important Constraints

- **Schema do Flyway quản lý tuyệt đối.** `spring.jpa.hibernate.ddl-auto=validate` — Hibernate
  KHÔNG được tự sinh/sửa schema. Mọi thay đổi DB phải qua migration file mới (`V10__...`), không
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

## AI Chatbot (ĐÃ HOÀN THÀNH — 2026-08-16)

Mục tiêu: chatbot tư vấn chọn đồ cầu lông dựa trên nhu cầu người dùng (trình độ, lối chơi, ngân
sách, cỡ giày...). **Đã hoàn thành 2026-08-16** — kiến trúc thực tế theo **ADR-021**:

1. Truy hồi sản phẩm **trực tiếp từ MySQL bằng tool calling**: model được cấp công cụ
   `search_products` và tự quyết định lọc theo danh mục / thương hiệu / khoảng giá / thuộc tính /
   cỡ còn hàng. **Không có vector search, không embedding** — catalog ~40 sản phẩm nên lọc chính
   xác cho kết quả đúng hơn (ADR-017 chọn Qdrant đã bị thay thế).
2. Sinh câu trả lời tiếng Việt bằng **OpenAI `gpt-4o-mini`**, chỉ dựa trên dữ liệu vừa truy hồi.
   `productId` trả về được gateway **đối chiếu lại với DB** trước khi hiển thị, nên model không
   thể đưa ra sản phẩm không tồn tại hoặc đã ẩn.
3. AI service là **service riêng biệt** (Python/FastAPI, thư mục `ai-service/` trong repo này),
   giao tiếp với Spring Boot qua HTTP nội bộ — Spring Boot đóng vai trò gateway, không tự chạy
   model và không giữ API key của LLM.

Chi tiết kiến trúc: xem [ARCHITECTURE.md § AI Chatbot Architecture](ARCHITECTURE.md) và
`ai-service/README.md`.

## Xem tiếp

- [ARCHITECTURE.md](ARCHITECTURE.md) — kiến trúc hệ thống chi tiết
- [DATABASE.md](DATABASE.md) — schema, ERD, quy tắc dữ liệu
- [API.md](API.md) — quy ước REST API
- [DECISIONS.md](DECISIONS.md) — lịch sử quyết định kiến trúc (ADR)
- [CURRENT_STATE.md](CURRENT_STATE.md) — trạng thái công việc hiện tại
- [PHASE3_SCOPE.md](PHASE3_SCOPE.md) — phạm vi đã chốt cho Phase 3 (review · media · admin)
- [HANDOVER.md](HANDOVER.md) — tóm tắt để chuyển sang conversation mới
