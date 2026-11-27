package hce.edu.vn.backend.dto;

public record AdminLoginResponse(String token, AdminProfile admin) {
	public record AdminProfile(long userId, String email) {
	}
}
