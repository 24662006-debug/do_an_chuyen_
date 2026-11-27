package hce.edu.vn.backend.service;

import hce.edu.vn.backend.repository.CustomerAccountRepository;
import hce.edu.vn.backend.security.CustomerPrincipal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CustomerTokenService {
	private final CustomerAccountRepository repository;
	private final SecureRandom secureRandom = new SecureRandom();
	private final long sessionHours;

	public CustomerTokenService(CustomerAccountRepository repository,
			@Value("${app.auth.session-hours:12}") long sessionHours) {
		this.repository = repository;
		this.sessionHours = sessionHours;
	}

	public String createSession(long userId) {
		String token = createOpaqueToken();
		repository.insertSession(userId, hashToken(token), Instant.now().plus(sessionHours, ChronoUnit.HOURS));
		return token;
	}

	public Optional<CustomerPrincipal> authenticate(String token) {
		if (token == null || token.isBlank() || token.length() > 200) return Optional.empty();
		return repository.findPrincipalByTokenHash(hashToken(token));
	}

	public String createOpaqueToken() {
		byte[] randomBytes = new byte[32];
		secureRandom.nextBytes(randomBytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
	}

	public String hashToken(String rawToken) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}

	public void revoke(String token) {
		if (token != null && !token.isBlank()) repository.revokeSession(hashToken(token));
	}
}
