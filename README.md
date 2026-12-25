# Cafe POS API — Quản lý bán nước & chốt ca (3 ca Sáng / Trưa / Tối)

Hệ thống POS gọn nhẹ cho quán nước vận hành theo 3 ca (Sáng, Trưa, Tối), tập trung giải quyết các bài toán thực tế tại quầy: **tính tiền & xuất hóa đơn nhanh**, **chốt cứng giá tại thời điểm bán**, **khóa số liệu sau khi đóng ca**, **chống bấm đúp thanh toán**, và **xem/in lại phiếu ca ngày cũ khổ 80mm**.

> Dự án được xây dựng bằng **Java Spring Boot** + **PostgreSQL** kèm giao diện thu ngân tối giản (HTML/CSS/JS thuần đặt trong `src/main/resources/static/`) để chạy trọn luồng từ backend đến in phiếu mà không cần cài thêm Node.js.

## Tính năng chính

- **Phân quyền JWT (Stateless):** tách rõ tài khoản nhân viên theo ca (`STAFF`) và quản lý (`ADMIN`).
  - `STAFF`: mở/đóng ca được phân công, tạo & hủy hóa đơn trong ca đang mở, xem và in lại phiếu ca.
  - `ADMIN`: thêm/sửa/ẩn nhóm món & món nước, thao tác quản trị ca và xem tổng hợp doanh thu nhiều ngày.
- **Chốt cứng giá lịch sử (Price Snapshot):** sao chép tên và đơn giá món vào `order_items` lúc tạo hóa đơn — đổi giá trên menu sau này không làm lệch bill cũ hay phiếu ca đã bán.
- **Khóa an toàn dòng ca (`SELECT ... FOR UPDATE`):** khóa bi quan (`PESSIMISTIC_WRITE`) bản ghi `Shift` khi tạo đơn, hủy đơn và đóng ca để tránh chen ngang làm lệch tổng kết cuối ca.
- **Chống bấm đúp thanh toán (`Idempotency-Key`):** mỗi lần thanh toán gửi kèm 1 UUID; dù bấm đúp hay bắn 5 request song song cùng key, hệ thống chỉ tạo duy nhất 1 hóa đơn.
- **Tiền tệ chính xác:** toàn bộ phép tính dùng `BigDecimal` (tránh sai số số thực) và tách bạch `CASH` / `TRANSFER`.
- **Ràng buộc dữ liệu tầng DB:** chỉ cho phép tối đa 1 ca `OPEN` tại một thời điểm và không mở trùng `(shift_date, shift_type)` bằng partial unique index trên PostgreSQL.
- **3 màn hình thu ngân & mẫu in 80mm:** Đăng nhập (`/login.html`), Bán hàng + Đóng ca (`/pos.html`), Lịch sử ca (`/history.html`), in trực tiếp hoặc lưu PDF bằng CSS `@media print`.

## Kiến trúc công nghệ

- **Backend:** Java, Spring Boot, Spring Security (OAuth2 Resource Server + HS256 JWT), Spring Data JPA (Hibernate), Jakarta Validation
- **Database:** PostgreSQL
- **API Docs:** Swagger UI (`springdoc-openapi`) tích hợp nút **Authorize** (Bearer JWT)
- **Frontend:** HTML5, CSS3 (`@media print` khổ 80mm), Vanilla JavaScript
- **Testing:** JUnit 5, Mockito (Unit Test) và `@SpringBootTest` đa luồng trên PostgreSQL thật

## Sơ đồ cơ sở dữ liệu (6 bảng)

```mermaid
erDiagram
    users ||--o{ shifts : "mở / giữ ca"
    users ||--o{ orders : "tạo đơn"
    categories ||--o{ drinks : "phân loại"
    shifts ||--o{ orders : "chứa hóa đơn"
    orders ||--|{ order_items : "gồm chi tiết"
    drinks ||--o{ order_items : "tham chiếu"

    users {
        bigint id PK
        varchar username UK
        varchar full_name
        varchar password_hash
        varchar role "STAFF | ADMIN"
        varchar assigned_shift "MORNING | AFTERNOON | EVENING"
        boolean active
    }
    categories {
        bigint id PK
        varchar name UK
        int sort_order
        boolean active
    }
    drinks {
        bigint id PK
        bigint category_id FK
        varchar name
        numeric price
        boolean active
    }
    shifts {
        bigint id PK
        bigint user_id FK
        varchar shift_type
        date shift_date
        varchar status "OPEN | CLOSED"
        timestamptz opened_at
        timestamptz closed_at
        int total_orders
        int cancelled_orders
        numeric cash_revenue
        numeric transfer_revenue
        numeric total_revenue
        varchar note
    }
    orders {
        bigint id PK
        varchar order_code UK
        bigint shift_id FK
        bigint created_by_id FK
        varchar payment_method "CASH | TRANSFER"
        varchar status "PAID | CANCELLED"
        varchar idempotency_key UK
        numeric total_amount
        varchar note
        timestamptz created_at
        timestamptz cancelled_at
    }
    order_items {
        bigint id PK
        bigint order_id FK
        bigint drink_id FK
        varchar drink_name_snapshot
        numeric unit_price_snapshot
        int quantity
        numeric line_total
        varchar note
    }
```

> Lưu ý: có thêm 2 ràng buộc duy nhất ở PostgreSQL:
> `uq_one_open_shift` (`ON shifts (status) WHERE status = 'OPEN'`) và `uq_shift_date_type_session` (`ON shifts (shift_date, shift_type, session_number)`).

## Hướng dẫn chạy local

### 1. Chuẩn bị database
- Tạo database trống tên `cafe_pos_db` trong PostgreSQL.
- Cập nhật thông tin kết nối DB và khóa JWT dev trong `src/main/resources/application.properties` (không đẩy mật khẩu DB thật lên GitHub).
- (Khuyến nghị) Chạy 2 câu lệnh tạo unique index:
  ```sql
  ALTER TABLE shifts ADD COLUMN IF NOT EXISTS session_number INT NOT NULL DEFAULT 1;
  CREATE UNIQUE INDEX IF NOT EXISTS uq_one_open_shift ON shifts (status) WHERE status = 'OPEN';
  CREATE UNIQUE INDEX IF NOT EXISTS uq_shift_date_type_session ON shifts (shift_date, shift_type, session_number);
  ```

### 2. Chạy ứng dụng
```bash
./mvnw spring-boot:run
```
- Giao diện POS: `http://localhost:8080/login.html`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Tài khoản mẫu (tự động nạp khi khởi động)

| Vai trò | Tên đăng nhập | Mật khẩu | Ca mặc định |
|---|---|---|---|
| Quản lý (`ADMIN`) | `admin` | `Admin123!` | Tất cả |
| Nhân viên (`STAFF`) | `ca_sang` | `Sang123!` | Ca sáng |
| Nhân viên (`STAFF`) | `ca_trua` | `Trua123!` | Ca trưa |
| Nhân viên (`STAFF`) | `ca_toi` | `Toi123!` | Ca tối |

### 4. Chạy kiểm thử tự động
Đảm bảo PostgreSQL đang chạy và **không có ca nào đang ở trạng thái `OPEN`** trước khi chạy bài test đa luồng:

```bash
./mvnw test -DargLine=-Duser.timezone=Asia/Ho_Chi_Minh
```
*(Nếu đã cấu hình `argLine` trong `maven-surefire-plugin`, chỉ cần chạy `./mvnw test`.)*

Các bài test cốt lõi:
- `ShiftServiceTest`: kiểm tra cộng tách tiền mặt/chuyển khoản, bỏ qua đơn hủy và đếm tổng số ly.
- `OrderServiceTest`: kiểm tra chốt giá lịch sử, trả về đơn cũ khi trùng `Idempotency-Key` và chặn hủy đơn thuộc ca đã đóng.
- `OrderConcurrencyTest`: bắn 5 luồng đồng thời cùng `Idempotency-Key` (chỉ tạo đúng 1 hóa đơn) và đổi giá giữa ca (bill cũ giữ nguyên giá, phiếu ca tách dòng theo từng mức giá).

## Ảnh minh họa

| Màn hình bán hàng & giỏ hàng | Mẫu in bill / phiếu chốt ca (80mm) |
|---|---|
| ![POS Order](docs/images/pos-order.png) | ![Receipt 80mm](docs/images/receipt-80mm.png) |

| Lịch sử ca & tổng hợp nhiều ngày (ADMIN) | Kết quả kiểm thử tự động |
|---|---|
| ![History Summary](docs/images/history-summary.png) | ![Test Results](docs/images/test-green.png) |
