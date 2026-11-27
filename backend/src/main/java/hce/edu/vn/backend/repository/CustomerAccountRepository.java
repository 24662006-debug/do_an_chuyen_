package hce.edu.vn.backend.repository;

import hce.edu.vn.backend.model.CustomerAccount;
import hce.edu.vn.backend.security.CustomerPrincipal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class CustomerAccountRepository {
	private static final String ACCOUNT_SELECT = """
			SELECT u.user_id, c.customer_id, u.email, u.password_hash, u.is_active,
			       c.full_name, c.phone, c.address, r.role_name
			FROM users u
			JOIN roles r ON r.role_id = u.role_id
			JOIN customers c ON c.user_id = u.user_id
			""";

	private final JdbcTemplate jdbcTemplate;

	public CustomerAccountRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public boolean emailExists(String normalizedEmail) {
		Integer count = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM users WHERE email = ?", Integer.class, normalizedEmail);
		return count != null && count > 0;
	}

	public long customerRoleId() {
		Long roleId = jdbcTemplate.queryForObject(
				"SELECT role_id FROM roles WHERE role_name = 'CUSTOMER'", Long.class);
		if (roleId == null) throw new IllegalStateException("CUSTOMER role is missing from roles table.");
		return roleId;
	}

	public long insertUser(long roleId, String normalizedEmail, String passwordHash) {
		return insertAndReturnId(
				"INSERT INTO users (role_id, email, password_hash, is_active) VALUES (?, ?, ?, TRUE)",
				roleId, normalizedEmail, passwordHash);
	}

	public long insertCustomer(long userId, String fullName, String phone) {
		return insertAndReturnId(
				"INSERT INTO customers (user_id, full_name, phone) VALUES (?, ?, ?)",
				userId, fullName, phone);
	}

	public Optional<CustomerAccount> findAccountByEmail(String normalizedEmail) {
		return findAccount(ACCOUNT_SELECT + " WHERE u.email = ? LIMIT 1", normalizedEmail);
	}

	public Optional<CustomerAccount> findAccountByUserId(long userId) {
		return findAccount(ACCOUNT_SELECT + " WHERE u.user_id = ? LIMIT 1", userId);
	}

	public Optional<CustomerPrincipal> findPrincipalByTokenHash(String tokenHash) {
		String sql = """
				SELECT u.user_id, c.customer_id, u.email
				FROM auth_sessions s
				JOIN users u ON u.user_id = s.user_id
				JOIN roles r ON r.role_id = u.role_id
				JOIN customers c ON c.user_id = u.user_id
				WHERE s.token_hash = ?
				  AND s.revoked_at IS NULL
				  AND s.expires_at > CURRENT_TIMESTAMP(3)
				  AND u.is_active = TRUE
				  AND r.role_name = 'CUSTOMER'
				LIMIT 1
				""";
		return jdbcTemplate.query(sql,
				(rs, row) -> new CustomerPrincipal(
						rs.getLong("user_id"), rs.getLong("customer_id"), rs.getString("email")),
					tokenHash).stream().findFirst();
	}

	public void insertSession(long userId, String tokenHash, Instant expiresAt) {
		jdbcTemplate.update(
				"INSERT INTO auth_sessions (user_id, token_hash, expires_at) VALUES (?, ?, ?)",
				userId, tokenHash, Timestamp.from(expiresAt));
	}

	public void revokeSession(String tokenHash) {
		jdbcTemplate.update(
				"UPDATE auth_sessions SET revoked_at = CURRENT_TIMESTAMP(3) "
						+ "WHERE token_hash = ? AND revoked_at IS NULL",
				tokenHash);
	}

	public void revokeOtherSessions(long userId, String currentTokenHash) {
		jdbcTemplate.update(
				"UPDATE auth_sessions SET revoked_at = CURRENT_TIMESTAMP(3) "
						+ "WHERE user_id = ? AND token_hash <> ? AND revoked_at IS NULL",
				userId, currentTokenHash);
	}

	public void revokeAllSessions(long userId) {
		jdbcTemplate.update(
				"UPDATE auth_sessions SET revoked_at = CURRENT_TIMESTAMP(3) "
						+ "WHERE user_id = ? AND revoked_at IS NULL",
				userId);
	}

	public void updateProfile(long customerId, String fullName, String phone, String address) {
		jdbcTemplate.update(
				"UPDATE customers SET full_name = ?, phone = ?, address = ? WHERE customer_id = ?",
				fullName, phone, address, customerId);
	}

	public void updatePassword(long userId, String passwordHash) {
		jdbcTemplate.update(
				"UPDATE users SET password_hash = ? WHERE user_id = ?",
				passwordHash, userId);
	}

	public void insertPasswordResetToken(long userId, String tokenHash, Instant expiresAt) {
		jdbcTemplate.update(
				"UPDATE password_reset_tokens SET used_at = CURRENT_TIMESTAMP(3) "
						+ "WHERE user_id = ? AND used_at IS NULL",
				userId);
		jdbcTemplate.update(
				"INSERT INTO password_reset_tokens (user_id, token_hash, expires_at) VALUES (?, ?, ?)",
				userId, tokenHash, Timestamp.from(expiresAt));
	}

	public Optional<Long> findValidResetTokenUserForUpdate(String tokenHash) {
		String sql = """
				SELECT user_id FROM password_reset_tokens
				WHERE token_hash = ? AND used_at IS NULL AND expires_at > CURRENT_TIMESTAMP(3)
				FOR UPDATE
				""";
		List<Long> userIds = jdbcTemplate.query(sql, (rs, row) -> rs.getLong("user_id"), tokenHash);
		return userIds.stream().findFirst();
	}

	public void markResetTokenUsed(String tokenHash) {
		jdbcTemplate.update(
				"UPDATE password_reset_tokens SET used_at = CURRENT_TIMESTAMP(3) WHERE token_hash = ?",
				tokenHash);
	}

	private Optional<CustomerAccount> findAccount(String sql, Object parameter) {
		return jdbcTemplate.query(sql, (rs, row) -> new CustomerAccount(
				rs.getLong("user_id"),
				rs.getLong("customer_id"),
				rs.getString("email"),
				rs.getString("password_hash"),
				rs.getBoolean("is_active"),
				rs.getString("full_name"),
				rs.getString("phone"),
				rs.getString("address"),
				rs.getString("role_name")), parameter).stream().findFirst();
	}

	private long insertAndReturnId(String sql, Object... parameters) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
			for (int index = 0; index < parameters.length; index++) {
				statement.setObject(index + 1, parameters[index]);
			}
			return statement;
		}, keyHolder);

		Number key = keyHolder.getKey();
		if (key == null) throw new IllegalStateException("Database did not return the generated ID.");
		return key.longValue();
	}
}
