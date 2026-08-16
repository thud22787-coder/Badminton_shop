# DECISIONS.md — Architecture Decision Records (ADR)

> Đọc [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) trước nếu chưa đọc.
>
> **QUY TẮC BẮT BUỘC:** Không được tự ý thay đổi một decision có `Status: Accepted`. Nếu có lý do
> chính đáng để thay đổi, phải tạo decision MỚI (ID tiếp theo) với `Status: Proposed`, ghi rõ
> decision cũ nào bị supersede và tại sao — không sửa/xóa decision cũ. Sau khi được đồng ý, đổi
> decision mới thành `Accepted` và cập nhật decision cũ thành `Superseded by ADR-XXX`.

---

### ADR-001
- **Date:** 2026-08-08
- **Decision:** Tổ chức code theo **package-by-feature** (`auth/`, `catalog/`, `cart/`, `order/`,
  `payment/`...), mỗi package tự chứa `entity/repository/dto/mapper/service/controller/`, thay vì
  package-by-layer (`controllers/`, `services/`, `repositories/` dùng chung).
- **Reason:** Dễ tìm toàn bộ code liên quan 1 tính năng ở 1 chỗ; giảm coupling giữa các module
  nghiệp vụ không liên quan; dễ tách microservice sau này nếu cần (không bắt buộc, nhưng không bị
  cản trở).
- **Alternatives:** Package-by-layer (phổ biến trong tutorial nhưng khó maintain khi số lượng
  entity tăng — 1 package `repository/` chứa hàng chục file không liên quan nhau).
- **Status:** Accepted

---

### ADR-002
- **Date:** 2026-08-08
- **Decision:** Mọi HTTP response (thành công lẫn lỗi) bọc trong envelope thống nhất
  `ApiResponse<T> { success, data, error, timestamp }`. Lỗi nghiệp vụ ném `AppException` (có
  `ErrorCode`), xử lý tập trung tại `GlobalExceptionHandler` — không controller nào tự trả lỗi
  thủ công.
- **Reason:** Frontend chỉ cần 1 logic parse response duy nhất cho toàn bộ API; tránh mỗi
  endpoint tự định dạng lỗi khác nhau.
- **Alternatives:** Trả HTTP status thuần (REST "chuẩn") không bọc envelope — bị bác vì khó phân
  biệt lỗi mạng/lỗi server với lỗi nghiệp vụ có cấu trúc rõ ràng khi debug từ log.
- **Status:** Accepted

---

### ADR-003
- **Date:** 2026-08-08
- **Decision:** Flyway là nguồn quản lý schema DUY NHẤT. `spring.jpa.hibernate.ddl-auto=validate`
  — Hibernate không bao giờ tự sinh/sửa bảng. Mọi thay đổi DB là 1 file migration mới
  (`V{n}__ten.sql`); không sửa migration đã áp dụng.
- **Reason:** Đảm bảo schema giống hệt nhau giữa mọi môi trường (dev/staging/prod), có lịch sử
  thay đổi rõ ràng, tránh Hibernate tự đoán sai kiểu cột khi entity thay đổi.
- **Alternatives:** `ddl-auto=update` (Hibernate tự sinh) — bác vì không kiểm soát được DDL thực
  tế chạy ra (VD: Hibernate có thể không tạo đúng index, FK, CHECK constraint như ý).
- **Status:** Accepted

---

### ADR-004
- **Date:** 2026-08-08
- **Decision:** Xác thực bằng **JWT stateless** (access token 1 giờ + refresh token 30 ngày), không
  dùng session server-side. `POST /auth/logout` chỉ trả `204`, không thu hồi token phía server.
- **Reason:** Đơn giản cho giai đoạn hiện tại, không cần Redis/DB tra cứu session mỗi request,
  scale ngang dễ dàng (không cần sticky session).
- **Alternatives:** Session + cookie (cần lưu trạng thái server, phức tạp hơn khi scale ngang);
  JWT + Redis blacklist ngay từ đầu (chưa cần thiết — chưa có yêu cầu nghiệp vụ nào đòi hỏi thu
  hồi token tức thời).
- **Status:** Accepted
- **Note:** Nếu sau này cần thu hồi token tức thời (đổi mật khẩu, khóa tài khoản), đó là 1 ADR
  mới bổ sung cơ chế blacklist — KHÔNG coi là thay đổi ADR-004, mà là mở rộng thêm.

---

### ADR-005
- **Date:** 2026-08-08
- **Decision:** `product_attributes` là bảng key-value (`attr_key`, `attr_value` dạng string tự
  do) thay vì cột cứng (`weight_column`, `balance_column`...) trên bảng `products`.
- **Reason:** Chuẩn bị nền tảng dữ liệu cho AI tư vấn (RAG) ở Phase 4 — cần thêm thông số kỹ
  thuật mới (VD: chất liệu khung, công nghệ độc quyền của hãng) mà không cần migration mỗi lần;
  đồng thời là "kiến thức" mà hệ thống RAG sẽ retrieve.
- **Alternatives:** Cột cứng trên `products` (nhanh hơn để query/filter đơn giản, nhưng cứng nhắc,
  mỗi thông số mới cần 1 migration, và không tự nhiên map sang dạng text cho embedding/RAG).
- **Status:** Accepted

---

### ADR-006
- **Date:** 2026-08-08
- **Decision:** AI Service (RAG/chatbot) sẽ là **service riêng biệt** (dự kiến Python/FastAPI),
  Spring Boot chỉ đóng vai trò gateway (forward request, validate kết quả, lưu lịch sử hội
  thoại) — KHÔNG nhét logic AI/embedding vào Spring Boot monolith.
- **Reason:** Hệ sinh thái AI/ML (embedding models, vector DB client, LLM SDK) mạnh hơn nhiều ở
  Python; tách service cho phép scale AI riêng (thường tốn tài nguyên hơn CRUD thường) độc lập
  với backend chính.
- **Alternatives:** Gọi thẳng Claude API từ Spring Boot (Java SDK có sẵn) — bác vì embedding
  model + vector DB tooling ở Java kém phong phú hơn, và muốn giữ backend chính đơn giản, không
  phình to vì thêm 1 domain hoàn toàn khác (AI/RAG).
- **Status:** Accepted (thiết kế — CHƯA triển khai, xem ARCHITECTURE.md § AI chatbot architecture)

---

### ADR-007
- **Date:** 2026-08-08
- **Decision:** RAG dùng **hybrid retrieval**: lọc cứng (giá, tồn kho, thương hiệu) query trực
  tiếp MySQL qua catalog module hiện có; tìm kiếm ngữ nghĩa (vector search) chỉ áp dụng cho phần
  "cảm giác/lối chơi" mềm. KHÔNG dùng vector-only retrieval.
- **Reason:** Vector search không đáng tin cậy cho ràng buộc cứng như "giá dưới 1.5 triệu" hay
  "còn hàng" — dễ bỏ sót/thừa kết quả. Filter cứng ở SQL chính xác 100%, vector chỉ lo phần AI
  thực sự cần thiết (ngữ nghĩa).
- **Alternatives:** Vector-only (nhúng toàn bộ câu hỏi + để LLM tự lọc lại) — bác vì kém chính
  xác cho ràng buộc số/enum, tốn token hơn để LLM tự lọc.
- **Status:** Accepted (thiết kế — CHƯA triển khai)

---

### ADR-008
- **Date:** 2026-08-08
- **Decision:** `payments` có quan hệ **1-nhiều** với `orders` (`order_id` KHÔNG unique) — 1 đơn
  có thể có nhiều payment attempt (VD: link VNPay cũ hết hạn, người dùng bấm "thanh toán lại" tạo
  attempt mới với `vnp_TxnRef` riêng).
- **Reason:** Giao dịch qua cổng thanh toán bên thứ 3 thường cần định danh giao dịch duy nhất mỗi
  lần thử; ràng buộc 1-1 sẽ buộc phải xóa/ghi đè payment cũ, mất lịch sử các lần thử thanh toán
  thất bại — có giá trị cho việc debug/đối soát.
- **Alternatives:** 1-1 (đơn giản hơn, nhưng mất lịch sử các lần thử; phải xóa payment cũ mỗi lần
  tạo lại URL, phức tạp hơn về mặt xử lý race condition khi user bấm thanh toán lại nhiều lần).
- **Status:** Accepted

---

### ADR-009
- **Date:** 2026-08-08
- **Decision:** Trừ/hoàn tồn kho (`product_variants.stock_quantity`) PHẢI qua
  `SELECT ... FOR UPDATE` (`ProductVariantRepository.findByIdForUpdate`, khóa pessimistic) bên
  trong 1 `@Transactional`, không đọc-rồi-ghi không khóa.
- **Reason:** Nhiều request checkout đồng thời cho cùng 1 variant có thể bán vượt tồn kho thực tế
  nếu không khóa row — đã kiểm chứng bằng test thủ công (mô phỏng hết hàng giữa chừng, xác nhận
  rollback đúng, không tạo state rác).
- **Alternatives:** Optimistic locking (`@Version`) — cần thêm logic retry phía client/service khi
  conflict, phức tạp hơn cho use case tần suất conflict thấp nhưng cần đúng tuyệt đối (bán vợt,
  không phải hệ thống cực high-throughput); pessimistic đơn giản và đủ dùng ở quy mô hiện tại.
- **Status:** Accepted

---

### ADR-010
- **Date:** 2026-08-08
- **Decision:** Mapping entity↔DTO viết tay bằng static factory method (`XxxResponse.from(entity)`)
  hoặc `@Component` mapper (`ProductMapper`, `OrderMapper`) cho logic phức tạp — KHÔNG dùng
  MapStruct dù dependency đã có sẵn trong `pom.xml`.
- **Reason:** Số lượng field mapping hiện tại nhỏ, viết tay dễ đọc/debug hơn, tránh thêm
  annotation-processing phức tạp khi chưa thực sự cần. Dependency MapStruct giữ lại phòng khi
  module sau này (VD: admin CRUD nhiều field) cần giảm boilerplate.
- **Alternatives:** Dùng MapStruct ngay từ đầu — bác vì overhead học/debug generated code chưa
  tương xứng với lợi ích ở quy mô hiện tại.
- **Status:** Accepted
- **Note:** Nếu 1 module mới quyết định dùng MapStruct, đó là thay đổi cách làm cần ADR mới giải
  thích lý do, không tự ý trộn 2 cách làm không có lý do rõ ràng.

---

### ADR-011
- **Date:** 2026-08-08
- **Decision:** `GET /payments/vnpay/return` (redirect trình duyệt) chỉ verify chữ ký để hiển thị
  kết quả cho người dùng, KHÔNG ghi DB. `POST /payments/vnpay/ipn` (webhook server-to-server) là
  nguồn xác thực DUY NHẤT cập nhật `orders.status`/`payments.status`.
- **Reason:** Người dùng có thể đóng trình duyệt/mất mạng trước khi redirect về `return` URL —
  nếu dựa vào đó để cập nhật trạng thái thanh toán, đơn hàng có thể mãi mãi ở trạng thái sai. IPN
  là server-to-server, đáng tin cậy hơn (VNPay retry nếu chưa nhận được ACK hợp lệ).
- **Alternatives:** Cập nhật ở cả 2 nơi — bác vì có nguy cơ race condition/xử lý trùng giữa 2
  luồng độc lập; đã giải quyết bằng cách chỉ 1 nguồn xác thực + idempotency check trong IPN
  (`payment.status != PENDING` → trả `RspCode 02`, không xử lý lại).
- **Status:** Accepted

---

### ADR-012
- **Date:** 2026-08-08
- **Decision:** Docker Compose MySQL dev map ra cổng host **3307** (không phải 3306 mặc định).
- **Reason:** Máy dev đã có sẵn MySQL service khác chạy ở cổng 3306 (phát hiện lúc chạy
  `docker compose up`), tránh xung đột cổng thay vì yêu cầu tắt service có sẵn của người khác.
- **Alternatives:** Dùng cổng 3306 và yêu cầu user tắt MySQL service có sẵn — bác vì không nên
  đụng vào service không phải do mình khởi động.
- **Status:** Accepted

---

### ADR-013
- **Date:** 2026-08-08
- **Decision:** Phí ship là hằng số cố định trong code (`OrderService.FREE_SHIP_THRESHOLD` =
  2,000,000đ, `FLAT_SHIPPING_FEE` = 30,000đ) — miễn phí ship nếu subtotal ≥ ngưỡng.
- **Reason:** MVP cho Phase 2, chưa cần cấu hình động qua DB/admin panel; đơn giản, dễ test.
- **Alternatives:** Bảng cấu hình phí ship trong DB (linh hoạt hơn nhưng thừa phức tạp cho giai
  đoạn hiện tại — chưa có admin panel để quản lý giá trị này).
- **Status:** Accepted
- **Note:** Khi có admin panel (Phase 3) và cần thay đổi phí ship không cần deploy lại code, đó
  là ADR mới thay thế ADR-013, không sửa trực tiếp.

---

### ADR-014
- **Date:** 2026-08-09
- **Decision:** Ảnh upload (Phase 3, module `media/`) lưu trên **local disk** của server, đường dẫn
  gốc cấu hình qua `app.storage.local-path` (mặc định `./uploads`, mount volume khi chạy Docker).
  Code nghiệp vụ KHÔNG gọi trực tiếp `java.io.File`/`Files` — mọi thao tác đi qua interface
  `media.service.StorageService` (`store(MultipartFile, String folder) -> String key`,
  `delete(String key)`, `resolveUrl(String key)`), impl duy nhất hiện tại là
  `LocalDiskStorageService`.
- **Reason:** Chưa có tài khoản AWS/domain production, chưa có nhu cầu scale nhiều instance — S3
  thật sẽ chặn việc dev/test ngay hôm nay vì cần credential. Local disk cho phép test end-to-end
  bằng Docker Compose sẵn có. Interface `StorageService` là ngoại lệ có chủ đích với quy tắc
  "không thêm abstraction cho 1 use case" (CLAUDE.md §6): việc đổi sang object storage khi lên
  production là **chắc chắn xảy ra**, và abstraction này chỉ có 2 method, không phải tầng dư thừa.
- **Alternatives:**
  - MinIO qua Docker Compose (code dev == code prod, dùng AWS SDK ngay) — bác vì thêm 1 service
    vào compose và thêm dependency AWS SDK cho nhu cầu chưa tồn tại.
  - AWS S3 trực tiếp — bác vì cần credential thật ngay, tốn phí, không dev offline được.
  - Lưu ảnh dạng BLOB trong MySQL — bác thẳng: phình DB, phá vỡ backup/restore, không cache được
    ở tầng HTTP.
- **Status:** Accepted
- **Note:** Khi lên production và chuyển sang S3/MinIO → **thêm impl mới** (`S3StorageService`) +
  ADR mới supersede ADR-014, KHÔNG sửa `LocalDiskStorageService` thành gọi S3. Hạn chế đã biết của
  local disk: file không tồn tại qua container mới nếu quên mount volume, và không dùng được khi
  chạy nhiều instance sau load balancer.

---

### ADR-015
- **Date:** 2026-08-09
- **Decision:** Phân quyền trong module `admin/` tách 2 mức: **STAFF = vận hành**, **ADMIN = toàn
  quyền**. STAFF được xử lý đơn hàng, cập nhật tồn kho, ẩn review vi phạm. Chỉ ADMIN được CRUD
  sản phẩm/variant/brand/category, quản lý user (đổi role, khóa tài khoản), xem dashboard doanh
  thu, và mọi thao tác xóa dữ liệu. Quy tắc khai báo tập trung tại
  `common/config/SecurityConfig` theo path + HTTP method, không rải `@PreAuthorize` trong
  controller (ARCHITECTURE.md § Authentication đã quy định).
- **Reason:** Nhân viên cần xử lý đơn hàng hằng ngày nhưng không nên sửa được giá bán hay xóa sản
  phẩm — đây là ranh giới rủi ro thật (sai giá / mất dữ liệu catalog), không phải phân quyền hình
  thức. Role `STAFF` đã có sẵn trong enum DB từ V1 nên không cần migration.
- **Alternatives:**
  - STAFF và ADMIN quyền như nhau — bác vì mất ý nghĩa của việc đã tách 2 role trong schema.
  - Chỉ ADMIN, bỏ STAFF ở Phase 3 — bác vì sẽ phải sửa lại SecurityConfig + docs khi thêm nhân
    viên thật, trong khi chi phí làm đúng ngay bây giờ chỉ là vài dòng `requestMatchers`.
  - Bảng permission động (role ↔ permission trong DB) — bác vì thừa phức tạp khi chỉ có 3 role cố
    định và không có nhu cầu tạo role mới lúc runtime.
- **Status:** Accepted
- **Note:** `SecurityConfig` hiện có 1 dòng gộp
  `.requestMatchers("/api/v1/admin/**").hasAnyRole("ADMIN", "STAFF")` — dòng này phải được tách
  nhỏ theo method + path khi code Phase 3, xem [PHASE3_SCOPE.md](PHASE3_SCOPE.md) § Ma trận phân quyền.

---

### ADR-016
- **Date:** 2026-08-09
- **Decision:** Khi admin chuyển đơn sang **CANCELLED hoặc REFUNDED**, hệ thống **hoàn tồn kho**
  cho mọi `order_items` của đơn đó (có khóa row `findByIdForUpdate`, dùng lại đúng cơ chế của
  `OrderService.checkout()`). Ba trạng thái cuối CANCELLED/COMPLETED/REFUNDED không chuyển đi đâu
  được nữa nên không có nguy cơ hoàn kho 2 lần.
- **Reason:** Hai trạng thái này nghĩa là hàng không bán được nữa, kho phải phản ánh đúng số hàng
  thực còn bán được — nếu không, tồn kho tụt dần theo mỗi đơn hủy và shop mất doanh thu vì hệ
  thống tưởng hết hàng. Việc hoàn kho khi hủy đã có tiền lệ ở `OrderService.cancel()` (khách tự
  hủy đơn PENDING); ADR này mở rộng nhất quán sang đường admin.
- **Alternatives:**
  - Chỉ hoàn kho khi CANCELLED, không hoàn khi REFUNDED (lập luận: đơn REFUNDED có thể đã giao
    hàng rồi) — bác vì state machine hiện tại chỉ cho `PAID → REFUNDED`, mà PAID nghĩa là đã trả
    tiền nhưng CHƯA giao (`SHIPPING`/`DELIVERED` là các trạng thái riêng, và không có đường
    `DELIVERED → REFUNDED`). Nếu sau này mở đường hoàn tiền sau khi đã giao thì phải có ADR mới.
  - Để admin tự điều chỉnh kho thủ công qua `PATCH /admin/inventory/{variantId}` — bác vì dựa vào
    trí nhớ con người cho một việc máy làm được chính xác, và dễ quên đúng lúc bận.
- **Status:** Accepted

---

### ADR-017
- **Date:** 2026-08-09
- **Decision:** Vector DB cho AI Service (Phase 4) là **Qdrant**, chạy như một service trong
  `docker-compose.yml` khi bắt đầu dựng AI Service. **Chưa triển khai** — đây là quyết định chốt
  trước để không treo, không phải mô tả thứ đã tồn tại.
- **Reason:** Qdrant sinh ra để làm vector search, client Python gọn, và lọc metadata (giá, tồn
  kho, thương hiệu) tốt — hợp với **hybrid search** đã chốt trong ARCHITECTURE.md (lọc cứng bằng
  metadata + tìm ngữ nghĩa bằng vector). Thêm 1 service vào compose đã có sẵn MySQL/Redis là chi
  phí nhỏ.
- **Alternatives:**
  - pgvector — phải chạy thêm một Postgres bên cạnh MySQL chỉ để chứa vector: hai hệ CSDL khác
    nhau cho cùng 1 ứng dụng, trong khi dữ liệu nghiệp vụ vẫn nằm ở MySQL nên lợi thế "join được
    metadata" gần như không dùng tới.
  - Nhét vector vào MySQL — bác vì MySQL 8.4 không có kiểu vector và không có ANN index.
- **Status:** ⚠️ **SUPERSEDED bởi ADR-021 (2026-08-16)** — AI Service cuối cùng KHÔNG dùng Qdrant.
  Catalog chỉ ~40 sản phẩm nên truy hồi trực tiếp từ MySQL cho kết quả đúng hơn mà không cần thêm
  vector DB. Giữ lại mục này để lưu vết lý do đã cân nhắc; đừng dựng Qdrant theo ADR này nữa.
- **Note:** Quyết định này KHÔNG ảnh hưởng module `ai/` phía Spring Boot: theo ADR-006 gateway
  không đụng tới vector DB. Đổi Qdrant sang thứ khác chỉ cần ADR mới, không phải sửa backend.
  (Đúng như dự đoán: ADR-021 đổi cả LLM lẫn cách truy hồi mà không phải sửa dòng nào ở backend.)

---

### ADR-018
- **Date:** 2026-08-09
- **Decision:** Hợp đồng nội bộ gateway ↔ AI Service là **`POST /api/v1/rag/answer`** với body
  `{ sessionId, message, history[] }` → `{ answer, productIds[], tokenUsage }`. Gateway **không
  tin `productIds`**: phải đối chiếu DB, loại id không tồn tại và sản phẩm `HIDDEN`, giữ nguyên
  thứ tự xếp hạng của AI; chỉ id đã lọc mới được lưu vào `chat_messages.retrieved_product_ids`.
  Mọi lỗi khi gọi AI Service quy về `503 SERVICE_UNAVAILABLE` (mã lỗi mới thêm vào `ErrorCode`),
  không để bung thành 500.
- **Reason:** LLM có thể trả về productId không tồn tại hoặc sản phẩm đã ngừng bán; nếu gateway
  chuyển thẳng cho frontend thì khách bấm vào sẽ ra trang 404, hoặc tệ hơn là được tư vấn mua
  hàng shop không còn bán. Ranh giới "AI đề xuất — backend kiểm chứng" phải nằm ở gateway vì đây
  là nơi duy nhất có DB thật. Tách riêng mã 503 để frontend phân biệt được "trợ lý tạm thời không
  dùng được" (hiện thông báo nhẹ nhàng, giữ nguyên giỏ hàng) với lỗi hệ thống thật.
- **Alternatives:**
  - Tin thẳng `productIds` từ AI Service và để AI Service tự bảo đảm tính hợp lệ — bác vì đẩy ràng
    buộc dữ liệu ra khỏi nơi sở hữu dữ liệu; AI Service chỉ có bản sao embedding, có thể cũ.
  - Cho AI Service tự truy vấn MySQL — bác vì phá ranh giới service (2 service cùng ghi/đọc trực
    tiếp 1 DB), và trái ADR-006.
  - Trả 500 khi AI Service chết — bác vì client không phân biệt được lỗi tạm thời với lỗi thật.
- **Status:** Accepted
- **Note:** Streaming SSE (API.md từng ghi là "khuyến nghị") **không làm ở đợt này** — trả một lần
  cho đơn giản và giữ đúng envelope `ApiResponse`. Muốn streaming thì cần ADR mới vì SSE không bọc
  được trong envelope.

---

### ADR-019
- **Date:** 2026-08-09
- **Decision:** Frontend (React) đặt trong **thư mục con `frontend/` của cùng repo
  `Badminton_shop`** (monorepo), KHÔNG phải repo riêng như PROJECT_CONTEXT.md/ARCHITECTURE.md
  ghi trước đó. Stack: **Vite + React + TypeScript + Tailwind CSS**, gọi backend qua REST
  (`axios` + `@tanstack/react-query`), không dùng SSR (Next.js) vì chưa cần SEO phức tạp ở giai
  đoạn này. Phạm vi: cả trang khách hàng (đăng ký/đăng nhập, catalog, giỏ hàng, checkout, hồ sơ,
  đơn hàng) lẫn trang quản trị (dashboard, CRUD sản phẩm, đơn hàng, tồn kho, user, kiểm duyệt
  review) — khớp `PHASE3_SCOPE.md` đã cài đặt ở backend.
- **Reason:** Người dùng quyết định trực tiếp khi được hỏi (AskUserQuestion, 2026-08-09) — một
  người vận hành cả 2 phần thì monorepo giảm ma sát (không phải đồng bộ 2 repo, 2 lần commit).
- **Alternatives:**
  - Repo riêng (`Badminton_shop_frontend`) — đây là kế hoạch ban đầu ghi trong
    PROJECT_CONTEXT.md, bị thay bằng monorepo theo lựa chọn thực tế của người dùng.
  - Next.js (SSR) — bác vì chưa cần SEO cho giai đoạn xem thử tính năng; có thể đổi sau bằng
    ADR mới nếu cần SEO cho trang sản phẩm.
- **Status:** Accepted
- **Note:** `frontend/` là **codebase độc lập** (package.json, node_modules, build pipeline
  riêng) — không ảnh hưởng tới `pom.xml`/Maven của backend. `.gitignore` phải thêm
  `frontend/node_modules/`, `frontend/dist/`. CLAUDE.md mục "Không giả định frontend đã có" cần
  cập nhật lại vì giờ đã có frontend trong repo.

---

### ADR-020
- **Date:** 2026-08-09
- **Decision:** Mở rộng phạm vi kinh doanh từ **"chỉ bán vợt cầu lông"** sang **shop cầu lông
  đầy đủ**: thêm 5 ngành hàng gốc (Giày cầu lông, Quả cầu lông, Túi & Balo, Phụ kiện, Trang phục)
  với 12 danh mục con, 3 thương hiệu mới (Kumpoo, Kawasaki, LP Support) và 24 sản phẩm phụ kiện
  (migration `V9__seed_accessories_catalog.sql`). Kèm theo: bộ lọc `category` phía backend đổi từ
  so khớp slug chính xác sang **bao gồm cả danh mục con cháu**.
- **Reason:** Người dùng yêu cầu hoàn thiện trang web "như 1 trang web chính thức" trước khi tích
  hợp chatbot. Một shop cầu lông thật không thể chỉ bán vợt — khách mua vợt gần như luôn mua kèm
  cước, quấn cán, quả cầu. Mở rộng ngành hàng cũng làm giàu dữ liệu cho RAG ở Phase 4 (chatbot tư
  vấn được cả "mua giày gì", "cầu nào bền", không chỉ tư vấn vợt).
- **Alternatives:**
  - Giữ nguyên chỉ bán vợt, chỉ làm đẹp giao diện — bác vì trang chủ có mỗi 9 cây vợt thì không
    thể trông như shop thật, và bộ lọc danh mục sẽ mãi chỉ có 1 nhánh.
  - Thêm sản phẩm qua trang admin thay vì migration — bác vì dữ liệu nền của shop cần
    reproducible: người khác clone repo phải có ngay catalog đầy đủ, không phải nhập tay 24 lần.
  - Giữ bộ lọc `category` khớp chính xác, bắt frontend tự khai triển danh mục con thành nhiều
    query — bác vì logic cây danh mục thuộc về server (frontend sẽ phải gọi N request), và
    "bấm vào ngành hàng thấy toàn bộ sản phẩm trong đó" là hành vi thương mại điện tử tiêu chuẩn.
- **Status:** Accepted
- **Note:** Thay đổi bộ lọc `category` là **breaking change về hành vi** (không phải về hợp đồng
  API): cùng 1 request `?category=vot-cau-long` trước trả 0 sản phẩm, giờ trả 9. Đây là sửa lỗi —
  hành vi cũ khiến bộ lọc danh mục gốc luôn rỗng. Sản phẩm vẫn phải gán vào **danh mục lá**;
  không gán sản phẩm trực tiếp vào danh mục gốc.

---

### ADR-021
- **Date:** 2026-08-16
- **Decision:** AI Service (Phase 4) dùng **OpenAI `gpt-4o-mini`** làm LLM, và truy hồi sản phẩm
  **trực tiếp từ MySQL** bằng tool calling — **KHÔNG dùng Qdrant, KHÔNG embedding, KHÔNG vector
  search**. Quyết định này **thay thế ADR-017** (chốt Qdrant làm vector DB) và **sửa lại ADR-006**
  ở điểm "AI Service gọi Claude API" thành "gọi OpenAI API".
  Kiến trúc thực tế: model được cấp một công cụ `search_products(query, category, brand,
  price_min, price_max, attributes, variant, limit)`; nó tự quyết định gọi với điều kiện nào,
  AI Service chạy truy vấn thật trên MySQL rồi đưa kết quả ngược lại cho model viết câu trả lời.
- **Reason:** Người dùng chọn trực tiếp khi được hỏi (AskUserQuestion, 2026-08-16): dùng OpenAI vì
  đó là API key họ đang có, và truy hồi từ MySQL vì catalog chỉ ~40 sản phẩm. Ở quy mô này câu hỏi
  của khách hầu hết quy về **ràng buộc rõ ràng** (ngành hàng, thương hiệu, ngân sách, trình độ,
  lối chơi, cỡ giày) — những thứ đã nằm sẵn trong cột và `product_attributes`. Lọc chính xác cho
  kết quả đúng hơn tìm tương đồng ngữ nghĩa, mà không phải nuôi thêm vector DB lẫn pipeline
  embedding (vốn còn kéo theo một nhà cung cấp embedding nữa vì OpenAI/Anthropic tách riêng).
- **Alternatives:**
  - Qdrant + embedding như ADR-017 — bác ở giai đoạn này vì thêm 1 container, 1 pipeline đồng bộ
    dữ liệu và 1 phụ thuộc embedding, đổi lại gần như không cải thiện chất lượng trên 40 sản phẩm.
    Đáng làm lại khi catalog lên hàng nghìn sản phẩm hoặc cần tìm theo mô tả tự do.
  - Nhét toàn bộ catalog vào system prompt — chạy được ở 40 sản phẩm nhưng phình tuyến tính theo
    catalog và không lọc được tồn kho theo thời gian thực.
  - Giữ Claude API theo ADR-006 — bác vì người dùng không có khóa Anthropic.
- **Status:** Accepted (thay thế ADR-017)
- **Note:** Gateway Spring Boot **không đổi một dòng nào** — đúng như ADR-006 dự liệu: gateway chỉ
  biết `POST /api/v1/rag/answer`, không quan tâm bên trong dùng LLM nào hay truy hồi ra sao. Đây là
  bằng chứng thực tế cho giá trị của ranh giới đó.
  Cỡ giày/áo nằm ở `product_variants.variant_name`, **không** ở `product_attributes` — vì vậy
  `search_products` có tham số `variant` riêng. Bỏ sót điểm này khiến chatbot trả lời "shop chưa
  có giày size 42" trong khi kho còn 3 mẫu (đã phát hiện và sửa khi kiểm thử thật).
  AI Service chỉ **ĐỌC** MySQL; mọi thao tác ghi vẫn thuộc Spring Boot.
