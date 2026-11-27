package hce.edu.vn.backend.dto;

import java.util.List;
import java.util.Map;

public record CustomerHistoryResponse(
		List<Map<String, Object>> bookings,
		List<Map<String, Object>> enrollments,
		List<Map<String, Object>> orders,
		List<Map<String, Object>> transactions) {
}
