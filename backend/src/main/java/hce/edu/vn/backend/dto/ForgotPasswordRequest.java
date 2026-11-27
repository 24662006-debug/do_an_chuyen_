package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequest(
		@NotBlank(message = "Email không được để trống.")
		@Email(message = "Email chưa đúng định dạng.")
		@Size(max = 150, message = "Email tối đa 150 ký tự.")
		String email) {
}
