package hce.edu.vn.backend.security;

public record CustomerPrincipal(long userId, long customerId, String email) {
}
