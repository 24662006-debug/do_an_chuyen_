package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
		@NotBlank(message = "Email không được để trống.")
		@Email(message = "Email chưa đúng định dạng.")
		String email,
		@NotBlank(message = "Mật khẩu không được để trống.")
		@Size(max = 72, message = "Mật khẩu không hợp lệ.")
		String password) {
}
