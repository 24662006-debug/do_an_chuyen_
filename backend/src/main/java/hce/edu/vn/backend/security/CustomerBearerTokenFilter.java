package hce.edu.vn.backend.security;

import hce.edu.vn.backend.service.CustomerTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class CustomerBearerTokenFilter extends OncePerRequestFilter {
	private final CustomerTokenService tokenService;

	public CustomerBearerTokenFilter(CustomerTokenService tokenService) {
		this.tokenService = tokenService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String authorization = request.getHeader("Authorization");
		if (authorization != null && authorization.startsWith("Bearer ")
				&& SecurityContextHolder.getContext().getAuthentication() == null) {
			String rawToken = authorization.substring(7).trim();
			tokenService.authenticate(rawToken).ifPresent(principal -> {
				var authentication = new UsernamePasswordAuthenticationToken(
						principal,
						rawToken,
						List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
				SecurityContextHolder.getContext().setAuthentication(authentication);
			});
		}
		chain.doFilter(request, response);
	}
}
