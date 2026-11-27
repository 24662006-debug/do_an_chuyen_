# PHÂN TÍCH PHÂN HỆ TÀI KHOẢN KHÁCH HÀNG

> Tên công ty “AquaCare” trong bản nháp là tên tạm để minh họa. Nhóm có thể thay bằng tên trong báo cáo. Phạm vi tài liệu này là tài khoản khách hàng của website cung cấp dịch vụ hồ bơi; không bao gồm chức năng quản trị Admin.

## 1. Mục tiêu và phạm vi

Phân hệ tài khoản giúp khách hàng cá nhân tạo tài khoản, đăng nhập an toàn, cập nhật thông tin liên hệ và xem lại hoạt động của chính mình trên website. Các hoạt động được tra cứu gồm đặt vé hồ bơi, đăng ký lớp học bơi, mua hàng và thanh toán. Phân hệ này cung cấp danh tính khách hàng dùng chung cho các chức năng nghiệp vụ khác.

### Trong phạm vi

- Đăng ký tài khoản khách hàng bằng họ tên, email, số điện thoại và mật khẩu.
- Đăng nhập, đăng xuất và duy trì phiên đăng nhập.
- Xem, cập nhật họ tên, số điện thoại và địa chỉ.
- Đổi mật khẩu khi khách hàng còn nhớ mật khẩu hiện tại.
- Yêu cầu đặt lại mật khẩu qua email và đặt mật khẩu mới bằng mã có thời hạn.
- Xem lịch sử đặt vé, đăng ký lớp, đơn hàng và giao dịch thuộc tài khoản đang đăng nhập.

### Ngoài phạm vi của phân hệ

- Nhân viên/Admin tạo tài khoản, khóa tài khoản hoặc phân quyền nhân viên.
- Quản lý hồ bơi, lớp học, giá vé, sản phẩm, đơn hàng, hợp đồng và báo cáo.
- Tạo hoặc sửa lịch sử giao dịch từ giao diện khách hàng. Lịch sử được sinh từ các nghiệp vụ tương ứng.
- Xử lý thanh toán thực tế. Đồ án có thể mô phỏng thanh toán hoặc ghi nhận thanh toán tại quầy ở phân hệ khác.

## 2. Tác nhân và quy tắc nghiệp vụ

| Tác nhân | Vai trò |
| --- | --- |
| Khách vãng lai | Đăng ký, đăng nhập hoặc yêu cầu đặt lại mật khẩu. |
| Khách hàng đã đăng nhập | Xem/cập nhật hồ sơ, đổi mật khẩu và xem lịch sử của mình. |
| Dịch vụ email | Gửi liên kết/mã dùng một lần để đặt lại mật khẩu. Có thể mô phỏng trong giai đoạn demo nếu chưa tích hợp email. |
| Hệ thống | Xác thực danh tính, kiểm tra dữ liệu, phân quyền và ghi nhận thời điểm cập nhật. |

**Quy tắc nghiệp vụ:**

1. Email đăng nhập là duy nhất sau khi chuẩn hóa khoảng trắng và chữ hoa/thường.
2. Tài khoản tự đăng ký luôn nhận quyền `CUSTOMER`; người dùng không được tự chọn quyền `ADMIN` hay quyền nhân viên.
3. Mật khẩu lưu dưới dạng chuỗi băm có salt (ví dụ BCrypt), không lưu mật khẩu gốc.
4. Mỗi yêu cầu cần đăng nhập phải được backend xác thực. Backend chỉ trả hoặc sửa hồ sơ/lịch sử thuộc khách hàng hiện tại.
5. Đổi mật khẩu phải xác minh mật khẩu hiện tại. Đặt lại mật khẩu dùng token ngẫu nhiên, có hạn dùng và chỉ được sử dụng một lần.
6. Không tiết lộ email có tồn tại hay không trong phản hồi yêu cầu quên mật khẩu.
7. Không cho khách hàng tự sửa email đăng nhập hoặc vai trò trong chức năng cập nhật hồ sơ.
8. Tài khoản khách hàng không bị xóa cứng khi đã phát sinh đặt vé/đăng ký/đơn hàng; nếu cần ngưng sử dụng, Admin xử lý theo quy định riêng.

## 3. Phân rã chức năng (BFD)

```mermaid
flowchart TD
    A[Phân hệ tài khoản khách hàng]
    A --> B[Quản lý xác thực]
    A --> C[Quản lý hồ sơ]
    A --> D[Tra cứu hoạt động]
    B --> B1[Đăng ký]
    B --> B2[Đăng nhập]
    B --> B3[Đăng xuất]
    B --> B4[Quên mật khẩu]
    B --> B5[Đặt lại mật khẩu]
    C --> C1[Xem hồ sơ]
    C --> C2[Cập nhật thông tin liên hệ]
    C --> C3[Đổi mật khẩu]
    D --> D1[Lịch sử đặt vé]
    D --> D2[Lịch sử đăng ký lớp]
    D --> D3[Lịch sử đơn hàng]
    D --> D4[Lịch sử giao dịch]
```

## 4. Yêu cầu chức năng

| Mã | Yêu cầu | Điều kiện/kiểm tra chính |
| --- | --- | --- |
| FR-ACC-01 | Khách vãng lai đăng ký tài khoản. | Họ tên, email, mật khẩu hợp lệ; email chưa được dùng; mật khẩu đạt độ dài tối thiểu theo cấu hình. |
| FR-ACC-02 | Khách hàng đăng nhập bằng email và mật khẩu. | Thông tin đúng; tài khoản không bị vô hiệu hóa; phản hồi lỗi không tiết lộ tài khoản có tồn tại. |
| FR-ACC-03 | Khách hàng đăng xuất. | Phiên/token hiện tại bị hủy hoặc xóa khỏi phía khách hàng. |
| FR-ACC-04 | Khách hàng xem và cập nhật hồ sơ. | Cho sửa họ tên, điện thoại, địa chỉ; email và vai trò không cho sửa ở màn hình này. |
| FR-ACC-05 | Khách hàng đổi mật khẩu. | Mật khẩu hiện tại chính xác; mật khẩu mới đạt chính sách; xác nhận mật khẩu khớp. |
| FR-ACC-06 | Khách hàng yêu cầu đặt lại mật khẩu. | Phản hồi chung; token đặt lại được sinh an toàn, giới hạn thời gian và gửi tới email nếu có tích hợp. |
| FR-ACC-07 | Khách hàng đặt mật khẩu mới. | Token hợp lệ, chưa hết hạn, chưa sử dụng; mật khẩu mới hợp lệ. |
| FR-ACC-08 | Khách hàng xem lịch sử hoạt động. | Yêu cầu đã xác thực; chỉ trả bản ghi của khách hiện tại; danh sách rỗng trả mảng rỗng. |

## 5. Use Case tổng quát

```mermaid
flowchart LR
    Guest([Khách vãng lai])
    Customer([Khách hàng đã đăng nhập])
    Mail([Dịch vụ email])
    UC1((Đăng ký))
    UC2((Đăng nhập))
    UC3((Đăng xuất))
    UC4((Quản lý hồ sơ))
    UC5((Đổi mật khẩu))
    UC6((Yêu cầu đặt lại mật khẩu))
    UC7((Đặt mật khẩu mới))
    UC8((Xem lịch sử dịch vụ))
    UC9((Xem lịch sử vé, lớp học, đơn hàng, giao dịch))
    Guest --- UC1
    Guest --- UC2
    Guest --- UC6
    Guest --- UC7
    Customer --- UC3
    Customer --- UC4
    Customer --- UC5
    Customer --- UC8
    UC8 -. include .-> UC9
    UC6 --- Mail
    Mail --- UC7
```

## 6. Đặc tả Use Case

### UC-ACC-01 — Đăng ký tài khoản

| Thuộc tính | Nội dung |
| --- | --- |
| Tác nhân chính | Khách vãng lai |
| Tiền điều kiện | Khách đang ở màn hình đăng ký và chưa đăng nhập. |
| Kích hoạt | Khách chọn “Tạo tài khoản”. |
| Hậu điều kiện thành công | Tài khoản CUSTOMER được tạo; mật khẩu đã băm; hệ thống có thể tự đăng nhập và chuyển đến khu vực khách hàng. |

**Luồng chính:**

1. Hệ thống hiển thị biểu mẫu họ tên, email, số điện thoại, mật khẩu và xác nhận mật khẩu.
2. Khách nhập thông tin và gửi biểu mẫu.
3. Frontend kiểm tra trường bắt buộc, định dạng email và việc xác nhận mật khẩu.
4. Backend chuẩn hóa email, kiểm tra trùng email và kiểm tra chính sách mật khẩu.
5. Backend băm mật khẩu, tạo tài khoản với quyền CUSTOMER và tạo hồ sơ khách hàng.
6. Backend trả kết quả đăng ký; giao diện chuyển đến tổng quan khách hàng.

**Luồng thay thế/lỗi:** email đã tồn tại → báo khách đăng nhập hoặc dùng email khác; dữ liệu không hợp lệ → chỉ rõ trường cần sửa; lỗi lưu dữ liệu → không tạo phiên và hiển thị thông báo có thể thử lại.

### UC-ACC-02 — Đăng nhập

1. Khách nhập email và mật khẩu.
2. Frontend gửi thông tin qua HTTPS tới backend.
3. Backend tìm tài khoản theo email đã chuẩn hóa, kiểm tra trạng thái và so khớp mật khẩu với chuỗi băm.
4. Nếu hợp lệ, backend tạo phiên/token và trả thông tin hồ sơ cần hiển thị.
5. Frontend giữ thông tin xác thực theo cơ chế nhóm chọn và mở trang tổng quan.

**Ngoại lệ:** thông tin sai hoặc tài khoản bị khóa → trả thông báo chung; backend không gửi mật khẩu/hash về frontend.

### UC-ACC-03 — Cập nhật hồ sơ

1. Khách đã đăng nhập mở “Thông tin cá nhân”.
2. Hệ thống hiển thị họ tên, email chỉ đọc, điện thoại và địa chỉ.
3. Khách sửa thông tin cho phép và lưu.
4. Backend xác thực khách, kiểm tra dữ liệu và chỉ cập nhật hồ sơ gắn với tài khoản đó.
5. Hệ thống trả hồ sơ sau cập nhật và hiển thị thông báo thành công.

### UC-ACC-04 — Đổi mật khẩu

1. Khách đã đăng nhập mở “Bảo mật”, nhập mật khẩu hiện tại, mật khẩu mới và xác nhận.
2. Frontend kiểm tra mật khẩu mới và xác nhận khớp.
3. Backend xác thực phiên và kiểm tra mật khẩu hiện tại.
4. Backend kiểm tra chính sách mật khẩu, băm mật khẩu mới rồi cập nhật.
5. Hệ thống thông báo thành công; các phiên khác có thể bị thu hồi theo chính sách bảo mật.

### UC-ACC-05 — Quên và đặt lại mật khẩu

1. Khách nhập email tại màn hình “Quên mật khẩu”.
2. Backend trả cùng một thông báo chung dù email có tồn tại hay không.
3. Nếu tìm thấy tài khoản, backend sinh token ngẫu nhiên, lưu bản băm của token cùng thời hạn hết hạn và gửi liên kết qua email.
4. Khách mở liên kết, nhập mật khẩu mới và xác nhận.
5. Backend kiểm tra token, hạn dùng và trạng thái đã sử dụng; nếu hợp lệ thì cập nhật mật khẩu đã băm và đánh dấu token đã dùng.
6. Frontend quay lại màn hình đăng nhập.

### UC-ACC-06 — Xem lịch sử dịch vụ

1. Khách đăng nhập và mở “Lịch sử dịch vụ”.
2. Hệ thống lấy các nhóm đặt vé, đăng ký lớp học, đơn hàng và giao dịch của khách hiện tại.
3. Khách chọn loại lịch sử để xem mã, ngày, trạng thái và số tiền.
4. Nếu chưa phát sinh nghiệp vụ, hệ thống hiển thị trạng thái rỗng có hướng dẫn.

## 7. Activity Diagram — Đăng ký

```mermaid
flowchart TD
    S([Bắt đầu]) --> A[Khách mở màn hình đăng ký]
    A --> B[Nhập họ tên, email, điện thoại, mật khẩu]
    B --> C{Frontend hợp lệ?}
    C -- Không --> D[Hiển thị lỗi tại trường]
    D --> B
    C -- Có --> E[Gửi yêu cầu đăng ký đến backend]
    E --> F{Email đã tồn tại?}
    F -- Có --> G[Thông báo email đã được sử dụng]
    G --> B
    F -- Không --> H[Băm mật khẩu và tạo User CUSTOMER]
    H --> I[Tạo hồ sơ Customer]
    I --> J{Tạo dữ liệu thành công?}
    J -- Không --> K[Hiển thị lỗi hệ thống]
    K --> B
    J -- Có --> L[Tạo phiên đăng nhập]
    L --> M[Mở trang tổng quan khách hàng]
    M --> N([Kết thúc])
```

## 8. Dữ liệu cần thống nhất với người phụ trách SQL

Bản kế hoạch đề xuất các bảng `users`, `roles`, `customers`. Có thể dùng thiết kế khái niệm sau; cần thống nhất tên cột và khóa với SQL thực tế trước khi viết entity/repository.

```mermaid
erDiagram
    ROLES ||--o{ USERS : grants
    USERS ||--o| CUSTOMERS : owns
    CUSTOMERS ||--o{ BOOKINGS : makes
    CUSTOMERS ||--o{ ENROLLMENTS : registers
    CUSTOMERS ||--o{ ORDERS : places
    CUSTOMERS ||--o{ PAYMENTS : pays
    USERS {
        bigint user_id PK
        bigint role_id FK
        varchar email UK
        varchar password_hash
        boolean is_active
        datetime created_at
    }
    ROLES {
        bigint role_id PK
        varchar role_name UK
    }
    CUSTOMERS {
        bigint customer_id PK
        bigint user_id FK
        varchar full_name
        varchar phone
        varchar address
        datetime updated_at
    }
```

`BOOKINGS`, `ENROLLMENTS`, `ORDERS`, `PAYMENTS` là các thực thể nghiệp vụ của những phân hệ khác, không có nghĩa tài khoản được phép tự ghi trực tiếp vào các bảng này. Đối với khách doanh nghiệp, nhóm có thể dùng hồ sơ doanh nghiệp riêng liên kết với tài khoản hoặc mô hình `customers` tổng quát; không nên gộp tùy tiện khi chưa chốt nghiệp vụ.

### Ràng buộc dữ liệu đề xuất

- `users.email`: bắt buộc, duy nhất; so sánh không phân biệt chữ hoa/thường.
- `users.password_hash`: bắt buộc; không trả qua API.
- `users.role_id`: khóa ngoại tới vai trò; tài khoản tự đăng ký được gán CUSTOMER ở backend.
- `customers.user_id`: duy nhất nếu một tài khoản chỉ có một hồ sơ khách hàng.
- `customers.phone`: lưu chuỗi để giữ số 0 đầu và hỗ trợ mã quốc gia.
- Khóa ngoại giữa lịch sử và khách hàng phải bảo đảm chỉ tra cứu bằng ID lấy từ phiên đăng nhập, không tin `customerId` do client gửi lên.

## 9. Tách frontend/backend và liên kết mã nguồn

Tài liệu kế hoạch ban đầu có dòng đề xuất Thymeleaf trong cùng Spring Boot. Theo yêu cầu thầy trong ảnh, nhóm cần thể hiện rõ frontend riêng và backend riêng; phần giao diện trong bản triển khai này dùng React, Spring Boot cung cấp REST API và MySQL lưu dữ liệu. Backend Northwind hiện có trong repo chỉ là ví dụ quản lý sản phẩm, chưa phải backend của hệ thống hồ bơi.

- Giao diện đăng nhập/đăng ký/quên mật khẩu: `my-app/src/components/AuthScreen.js`.
- Khu vực hồ sơ/lịch sử/bảo mật: `my-app/src/components/CustomerDashboard.js`.
- Ghép trạng thái ứng dụng và xử lý phiên: `my-app/src/App.js`.
- Các lời gọi REST API: `my-app/src/services/customerApi.js`.
- Hợp đồng endpoint để tích hợp: `CUSTOMER_API_CONTRACT.md`.

Các API hiện là hợp đồng frontend chờ backend triển khai. Trước khi tích hợp, nhóm cần chốt database MySQL, cách xác thực (JWT hoặc session) và đúng địa chỉ CORS. Không dùng endpoint Northwind `/api/danhsachsanpham` cho tài khoản khách hàng.

## 10. Gợi ý trình bày phần này

Khi thuyết trình, mô tả theo thứ tự: vấn đề khách khó theo dõi nhiều dịch vụ bằng nhiều kênh → mục tiêu có tài khoản dùng chung → luồng đăng ký/đăng nhập → quyền riêng tư hồ sơ và lịch sử → cách phần tài khoản liên kết với đặt vé, lớp học, đơn hàng và thanh toán → phân chia trách nhiệm giữa React, Spring Boot và MySQL. Thay tên tạm, bổ sung ảnh giao diện và sơ đồ ERD cuối cùng sau khi nhóm thống nhất schema thật.
