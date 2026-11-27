package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record TicketTypeRequest(
		@NotBlank(message = "Vui lòng nhập tên loại vé.") @Size(max = 100) String name,
		@NotBlank(message = "Vui lòng nhập mô tả loại vé.") @Size(max = 500) String description,
		@NotNull(message = "Vui lòng nhập giá vé.")
		@DecimalMin(value = "0.0", message = "Giá vé không được âm.")
		@Digits(integer = 10, fraction = 2, message = "Giá vé tối đa 10 chữ số và 2 chữ số thập phân.")
		BigDecimal unitPrice,
		boolean active) {
}
