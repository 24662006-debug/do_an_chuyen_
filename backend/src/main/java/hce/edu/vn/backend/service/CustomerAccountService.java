package hce.edu.vn.backend.service;

import hce.edu.vn.backend.dto.AuthResponse;
import hce.edu.vn.backend.dto.ChangePasswordRequest;
import hce.edu.vn.backend.dto.CustomerHistoryResponse;
import hce.edu.vn.backend.dto.CustomerResponse;
import hce.edu.vn.backend.dto.ForgotPasswordResponse;
import hce.edu.vn.backend.dto.LoginRequest;
import hce.edu.vn.backend.dto.ProfileUpdateRequest;
import hce.edu.vn.backend.dto.RegisterRequest;
import hce.edu.vn.backend.dto.ResetPasswordRequest;
import hce.edu.vn.backend.exception.ApiException;
import hce.edu.vn.backend.model.CustomerAccount;
import hce.edu.vn.backend.repository.CustomerAccountRepository;
import hce.edu.vn.backend.repository.PoolBookingRepository;
import hce.edu.vn.backend.security.CustomerPrincipal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerAccountService {
	private static final String GENERIC_RESET_MESSAGE =
			"Nếu email được đăng ký, hướng dẫn đặt lại mật khẩu sẽ được gửi đến bạn.";

	private final CustomerAccountRepository repository;
	private final PoolBookingRepository poolBookingRepository;
	private final CustomerTokenService tokenService;
	private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
	private final long resetMinutes;
	private final boolean exposeResetLink;
	private final String frontendBaseUrl;

	public CustomerAccountService(CustomerAccountRepository repository,
			PoolBookingRepository poolBookingRepository,
			CustomerTokenService tokenService,
			org.springframework.security.crypto.password.PasswordEncoder passwordEncoder,
			@Value("${app.auth.password-reset-minutes:15}") long resetMinutes,
			@Value("${app.auth.expose-reset-link:false}") boolean exposeResetLink,
			@Value("${app.auth.frontend-base-url:http://localhost:3000}") String frontendBaseUrl) {
		this.repository = repository;
		this.poolBookingRepository = poolBookingRepository;
		this.tokenService = tokenService;
		this.passwordEncoder = passwordEncoder;
		this.resetMinutes = resetMinutes;
		this.exposeResetLink = exposeResetLink;
		this.frontendBaseUrl = frontendBaseUrl.replaceAll("/$", "");
	}

	@Transactional
	public AuthResponse register(RegisterRequest request) {
		String email = normalizeEmail(request.email());
		validatePasswordLength(request.password());
		if (repository.emailExists(email)) {
			throw new ApiException(HttpStatus.CONFLICT, "Email này đã được đăng ký.");
		}

		long roleId = repository.customerRoleId();
		long userId = repository.insertUser(roleId, email, passwordEncoder.encode(request.password()));
		repository.insertCustomer(userId, request.fullName().trim(), request.phone().trim());
		CustomerAccount account = repository.findAccountByUserId(userId)
				.orElseThrow(() -> new IllegalStateException("Created customer account could not be loaded."));
		return new AuthResponse(tokenService.createSession(userId), toCustomerResponse(account));
	}

	@Transactional
	public AuthResponse login(LoginRequest request) {
		String email = normalizeEmail(request.email());
		CustomerAccount account = repository.findAccountByEmail(email).orElse(null);
		if (account == null || !account.active() || !"CUSTOMER".equals(account.roleName())
				|| !passwordEncoder.matches(request.password(), account.passwordHash())) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng.");
		}
		return new AuthResponse(tokenService.createSession(account.userId()), toCustomerResponse(account));
	}

	public CustomerResponse getProfile(CustomerPrincipal principal) {
		return toCustomerResponse(findCurrentAccount(principal));
	}

	@Transactional
	public CustomerResponse updateProfile(CustomerPrincipal principal, ProfileUpdateRequest request) {
		CustomerAccount current = findCurrentAccount(principal);
		String phone = request.phone() == null ? "" : request.phone().trim();
		String address = request.address() == null || request.address().isBlank()
				? null : request.address().trim();
		repository.updateProfile(current.customerId(), request.fullName().trim(), phone, address);
		return getProfile(principal);
	}

	@Transactional
	public void changePassword(CustomerPrincipal principal, String currentToken, ChangePasswordRequest request) {
		CustomerAccount account = findCurrentAccount(principal);
		if (!passwordEncoder.matches(request.currentPassword(), account.passwordHash())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng.");
		}
		validatePasswordLength(request.newPassword());
		repository.updatePassword(account.userId(), passwordEncoder.encode(request.newPassword()));
		repository.revokeOtherSessions(account.userId(), tokenService.hashToken(currentToken));
	}

	public CustomerHistoryResponse getHistory(CustomerPrincipal principal) {
		findCurrentAccount(principal);
		return new CustomerHistoryResponse(
				poolBookingRepository.findCustomerBookings(principal.customerId()),
				poolBookingRepository.findCustomerEnrollments(principal.customerId()), List.of(), List.of());
	}

	@Transactional
	public ForgotPasswordResponse forgotPassword(String requestedEmail) {
		String rawToken = tokenService.createOpaqueToken();
		CustomerAccount account = repository.findAccountByEmail(normalizeEmail(requestedEmail)).orElse(null);
		if (account != null && account.active() && "CUSTOMER".equals(account.roleName())) {
			repository.insertPasswordResetToken(
					account.userId(),
					tokenService.hashToken(rawToken),
					Instant.now().plus(resetMinutes, ChronoUnit.MINUTES));
		}
		String resetUrl = exposeResetLink
				? frontendBaseUrl + "/account?resetToken=" + rawToken
				: null;
		return new ForgotPasswordResponse(GENERIC_RESET_MESSAGE, resetUrl);
	}

	@Transactional
	public void resetPassword(ResetPasswordRequest request) {
		validatePasswordLength(request.newPassword());
		String tokenHash = tokenService.hashToken(request.token());
		long userId = repository.findValidResetTokenUserForUpdate(tokenHash)
				.orElseThrow(() -> new ApiException(
						HttpStatus.BAD_REQUEST, "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn."));
		repository.updatePassword(userId, passwordEncoder.encode(request.newPassword()));
		repository.markResetTokenUsed(tokenHash);
		repository.revokeAllSessions(userId);
	}

	public void logout(String currentToken) {
		tokenService.revoke(currentToken);
	}

	private CustomerAccount findCurrentAccount(CustomerPrincipal principal) {
		CustomerAccount account = repository.findAccountByUserId(principal.userId())
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Tài khoản không còn khả dụng."));
		if (!account.active() || !"CUSTOMER".equals(account.roleName())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Tài khoản không có quyền khách hàng.");
		}
		return account;
	}

	private CustomerResponse toCustomerResponse(CustomerAccount account) {
		return new CustomerResponse(account.customerId(), account.fullName(), account.email(),
				account.phone(), account.address() == null ? "" : account.address());
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(java.util.Locale.ROOT);
	}

	private void validatePasswordLength(String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Mật khẩu tối đa 72 byte UTF-8.");
		}
	}
}
