package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SwimCourseRequest(
		@NotBlank(message = "Vui lòng nhập tên lớp.") @Size(max = 150) String title,
		@NotBlank(message = "Vui lòng nhập mô tả lớp.") @Size(max = 1000) String description,
		@NotBlank(message = "Vui lòng nhập lịch học.") @Size(max = 200) String schedule,
		@Min(value = 1, message = "Sức chứa lớp tối thiểu là 1.") int capacity,
		@NotNull(message = "Vui lòng nhập học phí.")
		@DecimalMin(value = "0.0", message = "Học phí không được âm.")
		@Digits(integer = 10, fraction = 2, message = "Học phí tối đa 10 chữ số và 2 chữ số thập phân.")
		BigDecimal price,
		boolean active) {
}
