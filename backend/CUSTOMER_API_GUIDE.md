# Chạy API tài khoản khách hàng

Backend dùng Spring Boot, Spring JDBC, Spring Security và MySQL. SQL tạo bảng tài khoản nằm ở `src/main/resources/db/schema-customer.sql`; khi khởi động, Spring tạo những bảng còn thiếu và thêm role `CUSTOMER`.

## 1. Tạo database và cấu hình MySQL

Đảm bảo MySQL đang chạy ở cổng `3306`. Mở và chạy file `src/main/resources/db/create-database.sql` trong MySQL Workbench để tạo database `pool_management`.

Mặc định backend kết nối `localhost:3306`, user `root`, database `pool_management`. Nếu MySQL cần mật khẩu, khai báo biến môi trường `DB_PASSWORD` trước khi chạy. Không commit mật khẩu thật lên Git.

PowerShell mẫu:

```powershell
$env:DB_HOST = "127.0.0.1"
$env:DB_PORT = "3306"
$env:DB_NAME = "pool_management"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<mật khẩu MySQL của máy bạn>"
$env:FRONTEND_ORIGIN = "http://localhost:3000"
$env:EXPOSE_RESET_LINK = "true"
.\mvnw.cmd spring-boot:run
```

`EXPOSE_RESET_LINK=true` chỉ để thử quên mật khẩu local khi nhóm chưa tích hợp email. Link thử nghiệm có thể hiện trong giao diện. Đặt cờ thành `false` khi chạy ngoài môi trường phát triển.

Nếu MySQL chạy trong Docker/Codespaces, dùng host và thông tin kết nối đúng với container. React mặc định gọi `http://localhost:8080/api`; khi React và backend không cùng máy, đặt `REACT_APP_API_BASE_URL` thành URL cổng backend được forward rồi khởi động lại React.

## 2. Chạy và thử giao diện

Mở terminal tại thư mục `backend` và chạy lệnh trên. Giữ terminal đó hoạt động. Khi backend kết nối được MySQL và khởi động trên cổng `8080`, quay lại React ở cổng `3000` và thử đăng ký bằng dữ liệu thử nghiệm.

Đăng ký tạo `users` và `customers` trong một transaction, gán role `CUSTOMER`, băm mật khẩu, tạo phiên và trả token cùng hồ sơ khách hàng. Database chỉ lưu SHA-256 hash của token phiên. Các API `/api/customer/me/**` yêu cầu token Bearer và chỉ truy xuất hồ sơ theo principal của phiên.

## 3. API được cung cấp

| Method | Path | Đăng nhập | Mục đích |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Không | Tạo tài khoản và phiên khách hàng. |
| `POST` | `/api/auth/login` | Không | Đăng nhập và cấp token. |
| `POST` | `/api/auth/logout` | Có | Thu hồi token hiện tại. |
| `POST` | `/api/auth/forgot-password` | Không | Tạo token đặt lại; trả link demo nếu bật cờ local. |
| `POST` | `/api/auth/reset-password` | Không | Đặt mật khẩu mới bằng token còn hạn/chưa dùng. |
| `GET` | `/api/customer/me` | Có | Xem hồ sơ. |
| `PUT` | `/api/customer/me` | Có | Cập nhật họ tên, điện thoại, địa chỉ. |
| `PUT` | `/api/customer/me/password` | Có | Đổi mật khẩu; giữ phiên hiện tại và thu hồi phiên khác. |
| `GET` | `/api/customer/me/history` | Có | Trả bốn nhóm lịch sử; hiện là mảng rỗng tới khi ghép các bảng nghiệp vụ. |

Request/response đầy đủ có trong `../CUSTOMER_API_CONTRACT.md`.

## 4. API Northwind cũ

API sản phẩm Northwind dùng SQL Server và chỉ được bật với profile `northwind`:

```powershell
$env:DB_HOST = "127.0.0.1"
$env:DB_PORT = "1433"
$env:DB_NAME = "Northwind"
$env:DB_USERNAME = "sa"
$env:DB_PASSWORD = "<mật khẩu SQL Server>"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=northwind"
```

Profile này không phải database của đề tài hồ bơi.
