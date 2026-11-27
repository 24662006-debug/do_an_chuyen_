package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
		@NotBlank(message = "Mật khẩu hiện tại không được để trống.")
		@Size(max = 72, message = "Mật khẩu hiện tại không hợp lệ.")
		String currentPassword,
		@NotBlank(message = "Mật khẩu mới không được để trống.")
		@Size(min = 8, max = 72, message = "Mật khẩu mới cần từ 8 đến 72 ký tự.")
		String newPassword) {
}
