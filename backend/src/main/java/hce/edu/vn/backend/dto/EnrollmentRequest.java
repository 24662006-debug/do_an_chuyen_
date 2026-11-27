package hce.edu.vn.backend.dto;

import jakarta.validation.constraints.NotNull;

public record EnrollmentRequest(@NotNull(message = "Vui lòng chọn khóa học.") Long courseId) {
}
