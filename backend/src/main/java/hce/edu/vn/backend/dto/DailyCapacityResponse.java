package hce.edu.vn.backend.dto;

import java.time.LocalDate;

public record DailyCapacityResponse(LocalDate date, int capacity, int bookedTickets,
		int remainingTickets, boolean custom) {
}
