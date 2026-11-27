package hce.edu.vn.backend.controller;

import hce.edu.vn.backend.dto.ChangePasswordRequest;
import hce.edu.vn.backend.dto.BookingRequest;
import hce.edu.vn.backend.dto.CustomerHistoryResponse;
import hce.edu.vn.backend.dto.CustomerResponse;
import hce.edu.vn.backend.dto.EnrollmentRequest;
import hce.edu.vn.backend.dto.MessageResponse;
import hce.edu.vn.backend.dto.ProfileUpdateRequest;
import hce.edu.vn.backend.security.CustomerPrincipal;
import hce.edu.vn.backend.service.CustomerAccountService;
import hce.edu.vn.backend.service.PoolBookingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer/me")
public class CustomerController {
	private final CustomerAccountService customerAccountService;
	private final PoolBookingService poolBookingService;

	public CustomerController(CustomerAccountService customerAccountService, PoolBookingService poolBookingService) {
		this.customerAccountService = customerAccountService;
		this.poolBookingService = poolBookingService;
	}

	@GetMapping
	public CustomerResponse getProfile(@AuthenticationPrincipal CustomerPrincipal principal) {
		return customerAccountService.getProfile(principal);
	}

	@PutMapping
	public CustomerResponse updateProfile(@AuthenticationPrincipal CustomerPrincipal principal,
			@Valid @RequestBody ProfileUpdateRequest request) {
		return customerAccountService.updateProfile(principal, request);
	}

	@PutMapping("/password")
	public ResponseEntity<MessageResponse> changePassword(
			@AuthenticationPrincipal CustomerPrincipal principal,
			org.springframework.security.core.Authentication authentication,
			@Valid @RequestBody ChangePasswordRequest request) {
		customerAccountService.changePassword(principal, (String) authentication.getCredentials(), request);
		return ResponseEntity.ok(new MessageResponse("Mật khẩu đã được đổi."));
	}

	@GetMapping("/history")
	public CustomerHistoryResponse getHistory(@AuthenticationPrincipal CustomerPrincipal principal) {
		return customerAccountService.getHistory(principal);
	}

	@org.springframework.web.bind.annotation.PostMapping("/bookings")
	public java.util.Map<String, Object> createBooking(@AuthenticationPrincipal CustomerPrincipal principal,
			@Valid @RequestBody BookingRequest request) {
		return poolBookingService.createBooking(principal, request);
	}

	@org.springframework.web.bind.annotation.PostMapping("/bookings/{bookingId}/cancel")
	public ResponseEntity<Void> cancelBooking(@AuthenticationPrincipal CustomerPrincipal principal,
			@org.springframework.web.bind.annotation.PathVariable long bookingId) {
		poolBookingService.cancelBooking(bookingId, principal.customerId());
		return ResponseEntity.noContent().build();
	}

	@org.springframework.web.bind.annotation.PostMapping("/enrollments")
	public java.util.Map<String, Object> enroll(@AuthenticationPrincipal CustomerPrincipal principal,
			@Valid @RequestBody EnrollmentRequest request) {
		return poolBookingService.enroll(principal, request);
	}
}
