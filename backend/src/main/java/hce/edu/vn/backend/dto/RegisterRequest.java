package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank(message = "Họ và tên không được để trống.")
		@Size(max = 120, message = "Họ và tên tối đa 120 ký tự.")
		String fullName,
		@NotBlank(message = "Email không được để trống.")
		@Email(message = "Email chưa đúng định dạng.")
		@Size(max = 150, message = "Email tối đa 150 ký tự.")
		String email,
		@NotBlank(message = "Số điện thoại không được để trống.")
		@Pattern(regexp = "^[+0-9() .-]{7,20}$", message = "Số điện thoại chưa đúng định dạng.")
		String phone,
		@NotBlank(message = "Mật khẩu không được để trống.")
		@Size(min = 8, max = 72, message = "Mật khẩu cần từ 8 đến 72 ký tự.")
		String password) {
}
