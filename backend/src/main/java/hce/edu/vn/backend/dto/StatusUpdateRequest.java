package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record StatusUpdateRequest(@NotBlank(message = "Vui lòng chọn trạng thái.") String status) {
}
