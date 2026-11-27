package hce.edu.vn.backend.repository;

import hce.edu.vn.backend.security.AdminPrincipal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminAccountRepository {
	private final JdbcTemplate jdbc;

	public AdminAccountRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	public Optional<AdminAccount> findByEmail(String email) {
		String sql = "SELECT u.user_id, u.email, u.password_hash, u.is_active FROM users u "
				+ "JOIN roles r ON r.role_id=u.role_id WHERE LOWER(u.email)=? AND r.role_name='ADMIN' LIMIT 1";
		return jdbc.query(sql, (rs, row) -> new AdminAccount(rs.getLong("user_id"),
				rs.getString("email"), rs.getString("password_hash"), rs.getBoolean("is_active")),
				email.toLowerCase(java.util.Locale.ROOT)).stream().findFirst();
	}

	public Optional<AdminPrincipal> findPrincipalByTokenHash(String tokenHash) {
		String sql = "SELECT u.user_id, u.email FROM auth_sessions s "
				+ "JOIN users u ON u.user_id=s.user_id JOIN roles r ON r.role_id=u.role_id "
				+ "WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>CURRENT_TIMESTAMP(3) "
				+ "AND u.is_active=TRUE AND r.role_name='ADMIN' LIMIT 1";
		return jdbc.query(sql, (rs, row) -> new AdminPrincipal(rs.getLong("user_id"), rs.getString("email")),
				tokenHash).stream().findFirst();
	}

	public void insertSession(long userId, String tokenHash, Instant expiresAt) {
		jdbc.update("INSERT INTO auth_sessions(user_id,token_hash,expires_at) VALUES(?,?,?)",
				userId, tokenHash, Timestamp.from(expiresAt));
	}

	public void revokeSession(String tokenHash) {
		jdbc.update("UPDATE auth_sessions SET revoked_at=CURRENT_TIMESTAMP(3) WHERE token_hash=? AND revoked_at IS NULL", tokenHash);
	}

	public record AdminAccount(long userId, String email, String passwordHash, boolean active) {
	}
}
