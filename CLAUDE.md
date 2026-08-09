# CLAUDE.md

Instruction chính cho AI khi làm việc trên project **Badminton Shop** (backend Spring Boot bán
vợt cầu lông). File này áp dụng cho MỌI conversation, MỌI task, dù nhỏ hay lớn.

## 1. Đọc trước khi code

**Bắt buộc đọc trước khi viết bất kỳ dòng code nào**, theo thứ tự:

1. [docs/PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md) — mục tiêu, tech stack, ràng buộc
2. [docs/CURRENT_STATE.md](docs/CURRENT_STATE.md) — cái gì đã xong, đang làm, chưa làm
3. [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — kiến trúc hệ thống, package nào làm gì
4. [docs/DATABASE.md](docs/DATABASE.md) — schema, quan hệ, quy tắc dữ liệu (nếu task đụng DB)
5. [docs/API.md](docs/API.md) — quy ước REST, hợp đồng request/response (nếu task đụng API)
6. [docs/DECISIONS.md](docs/DECISIONS.md) — các quyết định đã chốt, KHÔNG được vi phạm

Nếu vừa nhận bàn giao từ conversation trước, đọc [docs/HANDOVER.md](docs/HANDOVER.md) trước
tiên — nó dẫn tới đúng phần cần đọc trong các file trên.

Nếu 1 trong các file trên có vẻ mâu thuẫn với code thực tế trong repo, **tin code thật hơn tài
liệu cũ**, nhưng phải báo cho người dùng biết chỗ lệch để họ xác nhận cách xử lý (cập nhật tài
liệu hay sửa code) — không tự ý chọn 1 bên rồi im lặng.

## 2. Không tự ý thay đổi architecture

Kiến trúc trong `docs/ARCHITECTURE.md` (package-by-feature, envelope `ApiResponse<T>`, JWT
stateless, service layer pattern...) là đã thống nhất. Không tự ý:
- Đổi cấu trúc package (VD: chuyển sang package-by-layer).
- Đổi cơ chế auth (VD: chuyển sang session-based) mà không có ADR mới.
- Thêm 1 tầng trừu tượng mới (VD: CQRS, event sourcing) khi không được yêu cầu.
- Đổi cách mapping entity↔DTO đã thống nhất (viết tay, xem ADR-010) sang MapStruct hay ngược lại
  mà không giải thích lý do và không cập nhật DECISIONS.md.

Nếu thấy 1 quyết định kiến trúc cũ không còn hợp lý, **đề xuất** với người dùng và giải thích lý
do — không tự sửa rồi báo cáo sau.

## 3. Không tự ý thay đổi database schema đã thống nhất

- Schema chỉ đổi qua **Flyway migration mới** (`V{n}__ten_migration.sql`, `n` = số tiếp theo sau
  migration mới nhất trong `src/main/resources/db/migration/`).
- **KHÔNG BAO GIỜ sửa migration đã tồn tại** (V1–V9 tại thời điểm viết file này), kể cả để sửa lỗi
  chính tả — luôn tạo migration mới.
- `ddl-auto=validate` phải giữ nguyên — không đổi sang `update`/`create` để "tiện" trong lúc dev.
- Trước khi thêm cột/bảng mới, đọc [docs/DATABASE.md](docs/DATABASE.md) để chắc chắn không trùng
  với cấu trúc đã có (VD: đừng thêm bảng `product_specs` nếu `product_attributes` đã phục vụ đúng
  mục đích đó).
- Nếu đổi schema, cập nhật `docs/DATABASE.md` (bảng entity list, ERD, quy tắc dữ liệu) trong CÙNG
  task — không để tài liệu lệch code.

## 4. Không tạo duplicate functionality

Trước khi viết 1 hàm/class/utility mới, kiểm tra xem đã có chưa:
- Tính giá hiệu lực của variant → dùng `catalog.util.PriceCalculator.effectivePrice()`, không
  viết lại `priceOverride != null ? ... : ...` ở nơi khác.
- Chọn ảnh đại diện sản phẩm → dùng `catalog.util.ImageResolver.primaryImageUrl()`.
- Phân trang response → dùng `common.dto.PageResponse<T>`.
- Lỗi nghiệp vụ → ném `common.exception.AppException` (có sẵn factory method
  `AppException.notFound()`, `.conflict()`, `.businessRule()`), không tạo exception class mới
  trừ khi thực sự cần mã lỗi mới (thêm vào `ErrorCode` enum).
- Lấy user đang đăng nhập trong controller → `@AuthenticationPrincipal UserPrincipal principal`,
  không tự parse JWT lại trong controller.

Nếu không chắc đã có sẵn hay chưa, **grep/tìm trong codebase trước khi viết** (mục 5).

## 5. Phải kiểm tra code hiện tại trước khi sửa

Trước khi sửa 1 file:
- Đọc toàn bộ file đó (không đoán nội dung từ tên file).
- Tìm các chỗ khác trong codebase gọi tới function/class sắp sửa (search reference) để hiểu tác
  động lan truyền.
- Nếu sửa 1 entity, kiểm tra `docs/DATABASE.md` xem entity đó có ràng buộc/quy tắc nghiệp vụ nào
  đã ghi chú (VD: `order_items` là snapshot — sửa để nó tự sync với `products` là SAI, vi phạm
  thiết kế cố ý).
- Nếu sửa 1 service method có `@Transactional`, hiểu rõ tại sao nó cần transaction đó trước khi
  đổi (VD: `OrderService.checkout()` cần transaction bao trọn cả vòng lặp trừ kho để rollback
  đúng khi hết hàng giữa chừng — đừng tách nhỏ transaction ra nhiều method riêng lẻ không lý do).

## 6. Ưu tiên sửa tối thiểu, không rewrite toàn bộ

- Sửa đúng phần cần sửa; không "tiện tay" refactor phần không liên quan đến task đang làm.
- Không viết lại 1 file/class từ đầu khi có thể sửa từng đoạn (dùng Edit, không dùng Write để ghi
  đè toàn bộ file trừ khi thực sự cần viết mới).
- Không thêm abstraction/interface mới cho 1 use case duy nhất "phòng khi sau này cần" — chỉ thêm
  khi có ≥ 2 use case thật cần dùng chung.
- Không thêm error handling/validation cho tình huống không thể xảy ra trong hệ thống hiện tại.

## 7. Cập nhật CURRENT_STATE.md sau mỗi task lớn

Sau khi hoàn thành 1 task đáng kể (xong 1 module, fix 1 bug quan trọng, hoàn thành 1 phase), cập
nhật [docs/CURRENT_STATE.md](docs/CURRENT_STATE.md):
- Chuyển mục vừa xong từ "In Progress"/"Not Started" sang "Completed".
- Cập nhật "Current Issues"/"Blockers" nếu phát sinh hoặc đã giải quyết.
- Cập nhật "Next Tasks" nếu hướng đi tiếp theo đã rõ hơn.
- Ghi ngày cập nhật ở đầu file.

Task nhỏ (sửa 1 dòng, fix typo) không bắt buộc cập nhật file này.

## 8. Cập nhật DECISIONS.md nếu có architectural decision mới

Khi đưa ra 1 quyết định có tính kiến trúc (chọn thư viện mới, đổi pattern, quyết định cách xử lý
1 vấn đề có nhiều phương án hợp lý), thêm 1 ADR mới vào
[docs/DECISIONS.md](docs/DECISIONS.md) theo đúng format (`ID, Date, Decision, Reason,
Alternatives, Status`). **Không sửa/xóa ADR cũ đã `Accepted`** — nếu cần thay đổi quyết định cũ,
tạo ADR mới ghi rõ "supersedes ADR-XXX" và lý do.

Việc nhỏ (đặt tên biến, chọn thứ tự tham số) KHÔNG cần ADR.

## 9. Khi conversation quá dài → đề xuất HANDOVER.md + conversation mới

Nếu conversation đã kéo dài qua nhiều task lớn (VD: đã làm xong ≥ 2 phase, hoặc context bắt đầu
khó theo dõi), chủ động đề xuất với người dùng: cập nhật
[docs/HANDOVER.md](docs/HANDOVER.md) với trạng thái mới nhất, rồi gợi ý mở conversation mới bắt
đầu bằng cách đọc file đó. Không tự ý làm việc này mà không hỏi trước — chỉ đề xuất.

## 10. Không giả định những thứ chưa có trong codebase

- Không viết code gọi tới 1 class/method chưa tồn tại rồi mới tạo nó — kiểm tra tồn tại trước.
- Frontend nằm ở `frontend/` (Vite + React + TS + Tailwind, ADR-019) — codebase riêng, npm/Vite
  của nó, KHÔNG dùng chung tooling với backend Maven. Trước khi sửa, đọc code thật trong
  `frontend/src/`, đừng đoán cấu trúc.
- Không giả định AI Service Python/Vector DB đã chạy (chỉ có gateway `ai/` phía backend, AI
  Service thật CHƯA tồn tại — xem CURRENT_STATE.md).
- Không giả định Redis đang được dùng cho cache/session (chỉ có connection config, không có code
  dùng thật).
- Khi không chắc 1 thứ đã tồn tại hay chưa, **đọc code thật hoặc grep**, đừng đoán từ tên file/
  package có vẻ hợp lý.

## 11. Thiếu thông tin quan trọng → hỏi trước khi code

Dùng công cụ hỏi người dùng (không tự quyết định) khi:
- Có ≥ 2 hướng đi hợp lý và khác biệt đáng kể về sau (VD: chọn Qdrant vs pgvector cho Phase 4,
  chọn S3 vs local disk cho upload ảnh Phase 3).
- Yêu cầu người dùng mơ hồ, có thể hiểu theo nhiều cách ảnh hưởng đến kết quả cuối.
- Cần thông tin chỉ người dùng mới biết (VD: tài khoản VNPay sandbox thật, domain production).
- Sắp thực hiện hành động khó đảo ngược (merge branch vào `main`, xóa migration, force push).

Không hỏi những việc có thể tự suy ra từ tài liệu/code hiện có (VD: "controller nên đặt package
nào" — đã có quy ước rõ trong ARCHITECTURE.md).

## Ghi chú khác

- Ngôn ngữ: tài liệu, thông báo lỗi, comment nghiệp vụ dùng tiếng Việt; tên class/biến/method
  dùng tiếng Anh chuẩn Java. Giữ nhất quán khi thêm code mới.
- Không commit `.env` hay bất kỳ secret nào (JWT secret thật, VNPay hash secret thật, API key).
  `.env.example` chỉ chứa placeholder.
- Trước khi test tính năng liên quan DB/API, ưu tiên chạy thật (Docker MySQL/Redis + curl) thay
  vì chỉ compile — các bug thật trong project này (LazyInitializationException, CartItem.id null,
  exception bị nuốt không log) đều chỉ lộ ra khi chạy thật, không lộ lúc compile.
