# API cần có cho khu vực khách hàng React

Frontend React trong `my-app` gọi Spring Boot qua `REACT_APP_API_BASE_URL` (mặc định `http://localhost:8080/api`). Các API tài khoản dưới đây đã được thêm vào `backend`; xem hướng dẫn chạy tại `backend/CUSTOMER_API_GUIDE.md`. API Northwind cũ chỉ bật khi chạy backend với profile `northwind`.

## Đăng ký và xác thực

### `POST /auth/register`

Request:

```json
{
  "fullName": "Nguyễn Văn An",
  "email": "an@example.com",
  "phone": "0901234567",
  "password": "matkhau-an-toan"
}
```

Trả `201 Created`. Đăng ký thành công sẽ đăng nhập luôn và trả cùng cấu trúc như `/auth/login`.

### `POST /auth/login`

Request: `{ "email": "an@example.com", "password": "matkhau-an-toan" }`

Trả `200 OK`:

```json
{
  "token": "opaque-access-token",
  "customer": {
    "id": 12,
    "fullName": "Nguyễn Văn An",
    "email": "an@example.com",
    "phone": "0901234567",
    "address": ""
  }
}
```

Frontend giữ token opaque trong `sessionStorage` và gửi `Authorization: Bearer <token>` cho các request cần đăng nhập. Backend lưu hash token phiên trong MySQL, băm mật khẩu bằng PasswordEncoder của Spring Security, gán quyền CUSTOMER khi tự đăng ký, kiểm tra quyền ở server và chỉ trả dữ liệu của tài khoản đang đăng nhập.

### `POST /auth/forgot-password`

Request: `{ "email": "an@example.com" }`. Trả thông báo chung, không tiết lộ email có tồn tại hay không. Khi chạy local với `EXPOSE_RESET_LINK=true`, response có thêm `resetUrl` để demo luồng đặt lại mật khẩu. Cờ này phải để `false` khi deploy; tích hợp email thật sau.

### `POST /auth/reset-password`

Request: `{ "token": "one-time-reset-token", "newPassword": "matkhau-moi" }`. Token phải hết hạn và chỉ dùng được một lần. Link gửi qua email mở frontend với query `?resetToken=...`.

## Hồ sơ khách hàng

- `GET /customer/me` — trả đối tượng khách hàng như trường `customer` ở trên.
- `PUT /customer/me` — nhận `{ "fullName": "...", "phone": "...", "address": "..." }`, trả hồ sơ sau khi cập nhật.
- `PUT /customer/me/password` — nhận `{ "currentPassword": "...", "newPassword": "..." }`, xác minh mật khẩu hiện tại trước khi lưu.
- `GET /customer/me/history` — trả bốn danh sách lịch sử bên dưới. Hiện backend trả mảng rỗng cho đến khi nhóm tích hợp bảng đặt vé/lớp học/đơn hàng/thanh toán vào các phân hệ đó.

```json
{
  "bookings": [
    { "id": 51, "code": "VE-00051", "poolName": "Hồ bơi Trung Tâm", "date": "2026-11-13", "status": "Đã xác nhận", "totalAmount": 120000 }
  ],
  "enrollments": [],
  "orders": [],
  "transactions": []
}
```

Các bản ghi lịch sử có thể có `id`, `code`, `poolName`, `courseName`, `productName`, `description`, `location`, `date`/`createdAt`, `status`, `totalAmount`/`amount`/`total`; giao diện dùng những trường có sẵn và chấp nhận mảng rỗng.

## Lỗi và cấu hình

Lỗi trả JSON có trường `message`, cùng các trường thời gian/trạng thái/đường dẫn. CORS mặc định cho phép `http://localhost:3000`, có thể đổi bằng `FRONTEND_ORIGIN`. Không dùng `/api/danhsachsanpham` cho tài khoản khách hàng: đó là endpoint sản phẩm Northwind, chỉ hoạt động trong profile `northwind`.
