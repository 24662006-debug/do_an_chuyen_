# Cấp tài khoản admin

1. Khởi động backend một lần để script database tạo role `ADMIN`.
2. Tạo một tài khoản riêng ở trang khách hàng `/account`.
3. Trong phpMyAdmin, chọn `pool_management` → **SQL** và chạy:

   ```sql
   UPDATE users
   SET role_id = (SELECT role_id FROM roles WHERE role_name = 'ADMIN')
   WHERE email = 'email-admin-cua-ban@example.com';
   ```

4. Vào `/admin` và đăng nhập bằng tài khoản vừa được cấp quyền.

Không đưa mật khẩu database hoặc mật khẩu admin vào mã nguồn. Tài khoản admin được tách khỏi luồng đăng nhập khách hàng.
