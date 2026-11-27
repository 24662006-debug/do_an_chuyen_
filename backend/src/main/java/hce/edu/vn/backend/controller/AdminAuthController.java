package hce.edu.vn.backend.controller;

import hce.edu.vn.backend.dto.AdminLoginResponse;
import hce.edu.vn.backend.dto.LoginRequest;
import hce.edu.vn.backend.exception.ApiException;
import hce.edu.vn.backend.repository.AdminAccountRepository;
import hce.edu.vn.backend.service.CustomerTokenService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {
	private final AdminAccountRepository admins;
	private final CustomerTokenService tokens;
	private final PasswordEncoder passwordEncoder;
	private final long sessionHours;

	public AdminAuthController(AdminAccountRepository admins, CustomerTokenService tokens,
			PasswordEncoder passwordEncoder,
			@Value("${app.auth.session-hours:12}") long sessionHours) {
		this.admins = admins;
		this.tokens = tokens;
		this.passwordEncoder = passwordEncoder;
		this.sessionHours = sessionHours;
	}

	@PostMapping("/login")
	public AdminLoginResponse login(@Valid @RequestBody LoginRequest request) {
		var admin = admins.findByEmail(request.email().trim().toLowerCase(java.util.Locale.ROOT)).orElse(null);
		if (admin == null || !admin.active() || !passwordEncoder.matches(request.password(), admin.passwordHash())) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu admin không đúng.");
		}
		String token = tokens.createOpaqueToken();
		admins.insertSession(admin.userId(), tokens.hashToken(token), Instant.now().plus(sessionHours, ChronoUnit.HOURS));
		return new AdminLoginResponse(token, new AdminLoginResponse.AdminProfile(admin.userId(), admin.email()));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(Authentication authentication) {
		admins.revokeSession(tokens.hashToken((String) authentication.getCredentials()));
		return ResponseEntity.noContent().build();
	}
}
