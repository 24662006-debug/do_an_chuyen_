package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
		@NotBlank(message = "Họ và tên không được để trống.")
		@Size(max = 120, message = "Họ và tên tối đa 120 ký tự.")
		String fullName,
		@Pattern(regexp = "^[+0-9() .-]{0,20}$", message = "Số điện thoại chưa đúng định dạng.")
		String phone,
		@Size(max = 255, message = "Địa chỉ tối đa 255 ký tự.")
		String address) {
}
