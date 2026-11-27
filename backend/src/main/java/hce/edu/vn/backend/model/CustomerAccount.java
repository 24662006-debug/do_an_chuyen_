package hce.edu.vn.backend.model;

public record CustomerAccount(
		long userId,
		long customerId,
		String email,
		String passwordHash,
		boolean active,
		String fullName,
		String phone,
		String address,
		String roleName) {
}
