package hce.edu.vn.backend.dto;

import java.math.BigDecimal;

public record AdminTicketTypeResponse(long ticketTypeId, String name, String description,
		BigDecimal unitPrice, boolean active) {
}
