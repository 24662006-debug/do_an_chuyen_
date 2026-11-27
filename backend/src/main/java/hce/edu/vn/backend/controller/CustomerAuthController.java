package hce.edu.vn.backend.controller;

import hce.edu.vn.backend.dto.AuthResponse;
import hce.edu.vn.backend.dto.ForgotPasswordRequest;
import hce.edu.vn.backend.dto.ForgotPasswordResponse;
import hce.edu.vn.backend.dto.LoginRequest;
import hce.edu.vn.backend.dto.MessageResponse;
import hce.edu.vn.backend.dto.RegisterRequest;
import hce.edu.vn.backend.dto.ResetPasswordRequest;
import hce.edu.vn.backend.security.CustomerPrincipal;
import hce.edu.vn.backend.service.CustomerAccountService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class CustomerAuthController {
	private final CustomerAccountService customerAccountService;

	public CustomerAuthController(CustomerAccountService customerAccountService) {
		this.customerAccountService = customerAccountService;
	}

	@PostMapping("/register")
	public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
		AuthResponse response = customerAccountService.register(request);
		return ResponseEntity.created(URI.create("/api/customer/me")).body(response);
	}

	@PostMapping("/login")
	public AuthResponse login(@Valid @RequestBody LoginRequest request) {
		return customerAccountService.login(request);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(Authentication authentication) {
		customerAccountService.logout((String) authentication.getCredentials());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/forgot-password")
	public ForgotPasswordResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
		return customerAccountService.forgotPassword(request.email());
	}

	@PostMapping("/reset-password")
	public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
		customerAccountService.resetPassword(request);
		return new MessageResponse("Mật khẩu đã được đặt lại. Bạn có thể đăng nhập.");
	}
}
