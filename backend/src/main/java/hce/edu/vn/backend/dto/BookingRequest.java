package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record BookingRequest(
		@NotNull(message = "Vui lòng chọn loại vé.") Long ticketTypeId,
		@NotNull(message = "Vui lòng chọn ngày sử dụng.") LocalDate visitDate,
		@Min(value = 1, message = "Số vé tối thiểu là 1.")
		@Max(value = 10, message = "Mỗi lượt chỉ được đặt tối đa 10 vé.") int quantity) {
}
