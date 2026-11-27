# AquaCare — bản mở trong VS Code

AquaCare là ứng dụng quản lý dịch vụ hồ bơi gồm trang giới thiệu công khai, khu vực khách hàng và khu vực admin. Giao diện dùng React; API dùng Spring Boot; dữ liệu lưu trong MariaDB/XAMPP.

## Cần cài

- JDK 21 trở lên
- Node.js 18 trở lên
- XAMPP có MariaDB/MySQL
- Visual Studio Code

## Mở và chạy trên máy

1. Mở thư mục dự án này trong VS Code.
2. Mở XAMPP Control Panel và bấm **Start** ở dòng **MySQL**. Chờ trạng thái xanh và thấy cổng `3306`.
3. Đảm bảo database `pool_management` tồn tại. Nếu chưa có, trong phpMyAdmin chọn tab **SQL** và chạy nội dung file `backend/src/main/resources/db/create-database.sql`.
4. Trong terminal VS Code thứ nhất, chạy backend:

   ```powershell
   cd .\backend
   $secureDbPassword = Read-Host "Nhập mật khẩu MariaDB" -AsSecureString
   $env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", $secureDbPassword).Password
   $env:EXPOSE_RESET_LINK = "true"
   .\mvnw.cmd spring-boot:run
   ```

   Nhập mật khẩu của tài khoản MariaDB `root`. Cấu hình kết nối mặc định dùng database `pool_management`, host `localhost`, cổng `3306`. Lần chạy đầu tự tạo các bảng AquaCare và dữ liệu mẫu nếu chưa có. Cờ `EXPOSE_RESET_LINK=true` bật liên kết khôi phục mật khẩu cho đồ án chạy local; khi triển khai thật, hãy cấu hình gửi email và tắt cờ này.

5. Mở terminal VS Code thứ hai, chạy giao diện:

   ```powershell
   cd .\my-app
   npm install
   npm start
   ```

   `npm install` chỉ cần chạy lần đầu hoặc khi thay đổi thư viện. Khi terminal báo `Compiled successfully`, mở [http://localhost:3000](http://localhost:3000).

Giữ cả hai terminal chạy khi sử dụng ứng dụng. Nếu đóng terminal hoặc tắt máy, cần chạy lại backend và frontend. **Cổng 3000** là giao diện; **8080** là API; **3306** là MariaDB. Không dùng trang gốc `localhost:8080` để xem giao diện.

Có thể chạy nhanh từ VS Code bằng **Terminal → Run Task → AquaCare: chạy ứng dụng**. Tác vụ backend sẽ hỏi mật khẩu MariaDB an toàn trong terminal.

## Các trang

- `/` — trang giới thiệu AquaCare, vé hồ bơi và lớp học đang mở.
- `/account` — đăng ký/đăng nhập, hồ sơ, đổi mật khẩu, lịch sử, đặt vé và đăng ký lớp.
- `/admin` — admin duyệt yêu cầu vé, xác nhận/từ chối học viên và xem sức chứa lớp.

Khách đăng ký sẽ có quyền `CUSTOMER` tự động. Để cấp quyền admin, tạo một tài khoản riêng trên `/account`, rồi trong phpMyAdmin mở database `pool_management` → tab **SQL** và chạy:

```sql
UPDATE users
SET role_id = (SELECT role_id FROM roles WHERE role_name = 'ADMIN')
WHERE email = 'email-admin-cua-ban@example.com';
```

Thay email mẫu bằng email admin vừa đăng ký. Đăng xuất tài khoản khách, vào `/admin` và đăng nhập bằng email/mật khẩu của tài khoản đó. Dùng một tài khoản riêng cho admin; tài khoản được cấp `ADMIN` không còn đăng nhập ở khu vực khách hàng.

## Luồng nghiệp vụ hiện có

1. Khách xem giá vé/lịch học, đăng nhập rồi gửi yêu cầu đặt vé hoặc đăng ký khóa học.
2. Với vé hồ bơi, hệ thống tính giá từ catalog, giữ chỗ theo ngày (mặc định 100 vé/ngày; admin có thể cấu hình sức chứa riêng) và tạo yêu cầu `PENDING`. Đơn chờ, đã xác nhận và đã check-in đều tính vào sức chứa.
3. Admin xác nhận hoặc từ chối yêu cầu tại `/admin`. Thanh toán là mô phỏng: admin ghi nhận thanh toán vé hoặc học phí sau khi yêu cầu được xác nhận; chỉ vé đã thanh toán mới được check-in đúng ngày sử dụng.
4. Khách có thể hủy vé đang chờ hoặc đã xác nhận trước ngày sử dụng. Nếu đã ghi nhận thanh toán, hệ thống chuyển trạng thái thanh toán sang `REFUNDED` (mô phỏng) và giải phóng chỗ; không thể hủy trong ngày sử dụng hoặc sau check-in.
5. Khách xem trạng thái đặt vé/thanh toán trong **Tài khoản → Lịch sử dịch vụ**. Admin quản lý loại vé, lớp học, giá, lịch, sức chứa, trạng thái mở bán, và xem báo cáo yêu cầu, doanh thu dịch vụ mô phỏng, lượt check-in và tỷ lệ lấp đầy.

Các thay đổi schema cần thiết được tạo tự động khi backend khởi động. Báo cáo doanh thu tính các vé/học phí có payment status `PAID` theo ngày ghi nhận thanh toán; hủy vé đã thanh toán sẽ hoàn tiền mô phỏng và không còn tính vào doanh thu.

Các vé và lớp hiện là dữ liệu mẫu của đồ án. Có thể chỉnh trong bảng `ticket_types` và `swim_courses` bằng phpMyAdmin. Thanh toán trực tuyến và gửi email thật chưa được tích hợp.

## Nếu trang không mở

- `localhost:3000` không mở: kiểm tra terminal frontend có dòng `Compiled successfully` không.
- Đăng nhập báo lỗi kết nối: kiểm tra backend đang chạy ở `8080`, MySQL ở `3306`, và mật khẩu MariaDB nhập lúc khởi động backend đúng.
- Cổng đã được chương trình khác sử dụng: đóng phiên cũ của đúng ứng dụng rồi chạy lại. Không cần đổi cổng 8080 sang 8080 khác trong XAMPP Tomcat.
- Tài khoản admin báo không đủ quyền: kiểm tra đã chạy câu SQL cấp role và đăng nhập đúng email đó chưa.

## Build kiểm tra

- Frontend: `cd my-app; npm run build`
- Backend: `cd backend; .\mvnw.cmd -DskipTests compile`
