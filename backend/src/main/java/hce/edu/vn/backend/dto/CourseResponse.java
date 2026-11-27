package hce.edu.vn.backend.dto;

import java.math.BigDecimal;

public record CourseResponse(long courseId, String title, String description, String schedule,
		int capacity, int confirmedCount, int pendingCount, BigDecimal price) {
}
