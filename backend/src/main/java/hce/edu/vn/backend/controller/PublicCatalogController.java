package hce.edu.vn.backend.controller;

import hce.edu.vn.backend.dto.CourseResponse;
import hce.edu.vn.backend.dto.DailyCapacityResponse;
import hce.edu.vn.backend.dto.TicketTypeResponse;
import java.time.LocalDate;
import hce.edu.vn.backend.service.PoolBookingService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicCatalogController {
	private final PoolBookingService poolBookingService;

	public PublicCatalogController(PoolBookingService poolBookingService) {
		this.poolBookingService = poolBookingService;
	}

	@GetMapping("/tickets")
	public List<TicketTypeResponse> tickets() { return poolBookingService.ticketTypes(); }

	@GetMapping("/courses")
	public List<CourseResponse> courses() { return poolBookingService.courses(); }

	@GetMapping("/daily-capacity")
	public DailyCapacityResponse dailyCapacity(@RequestParam LocalDate date) {
		return poolBookingService.dailyCapacity(date);
	}
}
