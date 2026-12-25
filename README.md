# Cafe POS API

[![CI](https://github.com/baoqn161005-ctrl/cafe-pos-api/actions/workflows/ci.yml/badge.svg)](https://github.com/baoqn161005-ctrl/cafe-pos-api/actions/workflows/ci.yml)

Ứng dụng POS cho quán đồ uống, hỗ trợ nhân viên theo ca và quản lý. Dự án tập trung vào tính tiền an toàn khi có request đồng thời, giữ nguyên lịch sử giao dịch và cung cấp quy trình vận hành từ bán hàng đến chốt ca.

## Điểm nhấn kỹ thuật

- **Đồng thời & toàn vẹn đơn hàng:** khóa ca bằng `SELECT ... FOR UPDATE`; `Idempotency-Key` chống tạo đơn lặp khi retry; PostgreSQL partial unique index chỉ cho phép một ca `OPEN` phù hợp.
- **Lịch sử giá chính xác:** lưu snapshot tên món, size, topping và giá trên từng dòng đơn để chỉnh sửa menu không làm đổi giao dịch cũ.
- **Thu hồi JWT:** claim `token_version` được đối chiếu với database; vô hiệu hóa/kích hoạt lại tài khoản hoặc reset mật khẩu sẽ bump version và làm token cũ hết hiệu lực.
- **Audit & xuất báo cáo:** `audit_logs` ghi lịch sử thay đổi quản trị; CSV dùng UTF-8 BOM và trung hòa ô bắt đầu bằng ký tự có thể kích hoạt Formula Injection.
- **Thanh toán QR:** VietQR được dựng ở client theo EMVCo TLV, kèm CRC-16/CCITT-FALSE.
- **Database & kiểm thử:** Flyway quản lý schema, Hibernate chạy `ddl-auto=validate`; test tích hợp dùng PostgreSQL qua Testcontainers.

**Stack:** Java 21 · Spring Boot 4 · Spring Data JPA · Spring Security/JWT · PostgreSQL 16 · Flyway · Testcontainers · Docker Compose

## Chạy nhanh

### Docker Compose

```bash
docker compose up --build
```

Mở [http://localhost:8080/login.html](http://localhost:8080/login.html). Có thể sao chép `.env.example` thành `.env` để đổi cấu hình local.

### Maven local

Cần PostgreSQL đang chạy và cấu hình datasource trong `demo/src/main/resources/application.properties`.

```bash
cd demo
# macOS / Linux
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run
```

### Tài khoản demo

| Tài khoản | Mật khẩu | Quyền / ca |
| --- | --- | --- |
| `admin` | `Admin123!` | Quản lý |
| `ca_sang` | `Sang123!` | Nhân viên ca sáng |
| `ca_trua` | `Trua123!` | Nhân viên ca trưa |
| `ca_toi` | `Toi123!` | Nhân viên ca tối |

Seeder chỉ thêm dữ liệu tương ứng khi bảng còn trống. Hãy đổi mật khẩu demo trước khi dùng ngoài môi trường local.

## ERD

```mermaid
erDiagram
    users ||--o{ shifts : opens
    users ||--o{ orders : creates
    users o|--o{ audit_logs : acts
    categories ||--o{ drinks : groups
    drinks ||--o{ drink_sizes : offers
    shifts ||--o{ orders : contains
    orders ||--|{ order_items : includes
    drinks ||--o{ order_items : snapshots
    drink_sizes o|--o{ order_items : selected_size
    order_items ||--o{ order_item_toppings : adds
    toppings ||--o{ order_item_toppings : snapshots

    users {
        bigint id PK
        varchar username UK
        varchar role
        varchar assigned_shift
        boolean is_active
        int token_version
    }
    categories {
        bigint id PK
        varchar name UK
        int display_order
        boolean is_active
    }
    drinks {
        bigint id PK
        bigint category_id FK
        varchar name
        numeric price
        boolean is_active
    }
    drink_sizes {
        bigint id PK
        bigint drink_id FK
        varchar name
        numeric price
    }
    toppings {
        bigint id PK
        varchar name UK
        numeric price
        boolean active
    }
    shifts {
        bigint id PK
        bigint user_id FK
        date shift_date
        varchar shift_type
        int session_number
        varchar status
        numeric cash_revenue
        numeric transfer_revenue
    }
    orders {
        bigint id PK
        varchar order_code UK
        bigint shift_id FK
        bigint created_by_id FK
        varchar idempotency_key UK
        varchar payment_method
        varchar status
        numeric subtotal_amount
        numeric discount_amount
        numeric total_amount
    }
    order_items {
        bigint id PK
        bigint order_id FK
        bigint drink_id FK
        bigint size_id FK
        varchar drink_name_snapshot
        numeric unit_price_snapshot
        int quantity
        numeric line_total
    }
    order_item_toppings {
        bigint id PK
        bigint order_item_id FK
        bigint topping_id FK
        varchar topping_name_snapshot
        numeric unit_price_snapshot
    }
    audit_logs {
        bigint id PK
        bigint actor_id FK
        varchar action
        varchar entity_type
        bigint entity_id
        text old_value
        text new_value
        timestamptz created_at
    }
```

## Ảnh giao diện

| POS: chọn size/topping và áp dụng giảm giá | Popup VietQR thanh toán |
| --- | --- |
| ![POS với modal chọn size, topping và giảm giá](docs/images/pos-size-topping-discount.png) | ![Popup VietQR với số tiền và nội dung chuyển khoản](docs/images/vietqr-popup.png) |

| Phiếu chốt ca 80 mm có đối soát két | Dashboard doanh thu theo giờ cao điểm |
| --- | --- |
| ![Phiếu chốt ca 80 mm và khối đối soát tiền mặt](docs/images/receipt-80mm-cash-check.png) | ![Dashboard báo cáo doanh thu và giờ cao điểm](docs/images/dashboard-peak-hour.png) |

**Tài khoản & JWT Ver**

![Danh sách tài khoản quản lý kèm phiên bản JWT](docs/images/accounts-jwt-version.png)
## Kiểm thử & API

```bash
cd demo
./mvnw test
```

Trên Windows PowerShell: `cd demo; .\mvnw.cmd test`. CI chạy Maven test khi push lên `main` và khi mở pull request vào `main`. Sau khi chạy ứng dụng, Swagger UI có tại [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).
