package hce.edu.vn.backend.security;

import hce.edu.vn.backend.repository.AdminAccountRepository;
import hce.edu.vn.backend.service.CustomerTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class AdminBearerTokenFilter extends OncePerRequestFilter {
	private static final Logger logger = LoggerFactory.getLogger(AdminBearerTokenFilter.class);

	private final CustomerTokenService tokens;
	private final AdminAccountRepository admins;

	public AdminBearerTokenFilter(CustomerTokenService tokens, AdminAccountRepository admins) {
		this.tokens = tokens;
		this.admins = admins;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String authorization = request.getHeader("Authorization");
		if (authorization != null && authorization.startsWith("Bearer ")
				&& SecurityContextHolder.getContext().getAuthentication() == null) {
			String rawToken = authorization.substring(7).trim();
			if (!rawToken.isBlank() && rawToken.length() <= 200) {
				try {
					admins.findPrincipalByTokenHash(tokens.hashToken(rawToken)).ifPresent(principal -> {
						var auth = new UsernamePasswordAuthenticationToken(principal, rawToken,
								List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
						SecurityContextHolder.getContext().setAuthentication(auth);
					});
				} catch (DataAccessException exception) {
					logger.error("Database failure while authenticating admin request {}",
							request.getRequestURI(), exception);
					throw exception;
				}
			}
		}
		chain.doFilter(request, response);
	}
}
