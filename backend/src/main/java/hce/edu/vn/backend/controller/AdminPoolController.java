package hce.edu.vn.backend.controller;

import hce.edu.vn.backend.dto.AdminCourseResponse;
import hce.edu.vn.backend.dto.AdminTicketTypeResponse;
import hce.edu.vn.backend.dto.DailyCapacityRequest;
import hce.edu.vn.backend.dto.DailyCapacityResponse;
import hce.edu.vn.backend.dto.StatusUpdateRequest;
import hce.edu.vn.backend.dto.SwimCourseRequest;
import hce.edu.vn.backend.dto.TicketTypeRequest;
import hce.edu.vn.backend.service.PoolBookingService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminPoolController {
	private final PoolBookingService poolBookingService;

	public AdminPoolController(PoolBookingService poolBookingService) { this.poolBookingService = poolBookingService; }

	@GetMapping("/summary")
	public Map<String, Object> summary() { return poolBookingService.summary(); }

	@GetMapping("/bookings")
	public List<Map<String, Object>> bookings() { return poolBookingService.bookings(); }

	@GetMapping("/enrollments")
	public List<Map<String, Object>> enrollments() { return poolBookingService.enrollments(); }

	@GetMapping("/courses")
	public List<AdminCourseResponse> courses() { return poolBookingService.allCourses(); }

	@GetMapping("/tickets")
	public List<AdminTicketTypeResponse> tickets() { return poolBookingService.allTicketTypes(); }

	@PostMapping("/tickets")
	public ResponseEntity<Map<String, Long>> createTicket(@Valid @RequestBody TicketTypeRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("ticketTypeId", poolBookingService.createTicketType(request)));
	}

	@PutMapping("/tickets/{id}")
	public ResponseEntity<Void> updateTicket(@PathVariable long id, @Valid @RequestBody TicketTypeRequest request) {
		poolBookingService.updateTicketType(id, request);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/courses")
	public ResponseEntity<Map<String, Long>> createCourse(@Valid @RequestBody SwimCourseRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("courseId", poolBookingService.createCourse(request)));
	}

	@PutMapping("/courses/{id}")
	public ResponseEntity<Void> updateCourse(@PathVariable long id, @Valid @RequestBody SwimCourseRequest request) {
		poolBookingService.updateCourse(id, request);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/daily-capacity")
	public DailyCapacityResponse dailyCapacity(@RequestParam LocalDate date) {
		return poolBookingService.dailyCapacity(date);
	}

	@PutMapping("/daily-capacity")
	public DailyCapacityResponse updateDailyCapacity(@Valid @RequestBody DailyCapacityRequest request) {
		return poolBookingService.updateDailyCapacity(request);
	}

	@GetMapping("/reports")
	public Map<String, Object> report(@RequestParam LocalDate from, @RequestParam LocalDate to) {
		return poolBookingService.report(from, to);
	}

	@PutMapping("/bookings/{id}/status")
	public ResponseEntity<Void> updateBooking(@PathVariable long id, @Valid @RequestBody StatusUpdateRequest request) {
		poolBookingService.updateBookingStatus(id, request.status());
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/bookings/{id}/payment")
	public ResponseEntity<Void> recordPayment(@PathVariable long id) {
		poolBookingService.recordPayment(id);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/bookings/{id}/check-in")
	public ResponseEntity<Void> checkIn(@PathVariable long id) {
		poolBookingService.checkInBooking(id);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/enrollments/{id}/payment")
	public ResponseEntity<Void> recordEnrollmentPayment(@PathVariable long id) {
		poolBookingService.recordEnrollmentPayment(id);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/enrollments/{id}/status")
	public ResponseEntity<Void> updateEnrollment(@PathVariable long id, @Valid @RequestBody StatusUpdateRequest request) {
		poolBookingService.updateEnrollmentStatus(id, request.status());
		return ResponseEntity.noContent().build();
	}
}
