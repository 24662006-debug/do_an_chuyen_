package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record DailyCapacityRequest(
		@NotNull(message = "Vui lòng chọn ngày.") @FutureOrPresent(message = "Không thể cấu hình sức chứa cho ngày đã qua.")
		LocalDate date,
		@Min(value = 1, message = "Sức chứa phải ít nhất là 1.") int capacity) {
}
