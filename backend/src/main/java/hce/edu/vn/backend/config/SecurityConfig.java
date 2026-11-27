package hce.edu.vn.backend.config;

import hce.edu.vn.backend.exception.ApiError;
import hce.edu.vn.backend.repository.AdminAccountRepository;
import hce.edu.vn.backend.security.AdminBearerTokenFilter;
import hce.edu.vn.backend.security.CustomerBearerTokenFilter;
import hce.edu.vn.backend.service.CustomerTokenService;
import tools.jackson.databind.json.JsonMapper;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {
	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http,
			CustomerTokenService tokenService,
			AdminAccountRepository adminAccountRepository,
			JsonMapper jsonMapper) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(cors -> {})
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.requestMatchers(HttpMethod.POST,
								"/api/auth/register",
								"/api/auth/login",
								"/api/auth/forgot-password",
								"/api/auth/reset-password",
								"/api/admin/auth/login").permitAll()
						.requestMatchers("/api/public/**", "/api/danhsachsanpham/**").permitAll()
						.requestMatchers("/api/admin/**").hasRole("ADMIN")
						.requestMatchers("/api/auth/logout", "/api/customer/**").hasRole("CUSTOMER")
						.anyRequest().permitAll())
				.exceptionHandling(exceptions -> exceptions.authenticationEntryPoint((request, response, exception) -> {
					response.setStatus(HttpStatus.UNAUTHORIZED.value());
					response.setContentType(MediaType.APPLICATION_JSON_VALUE);
					ApiError body = new ApiError(Instant.now(), HttpStatus.UNAUTHORIZED.value(),
							HttpStatus.UNAUTHORIZED.getReasonPhrase(), "Vui lòng đăng nhập để tiếp tục.",
							request.getRequestURI());
					jsonMapper.writeValue(response.getOutputStream(), body);
				}))
				.addFilterBefore(new AdminBearerTokenFilter(tokenService, adminAccountRepository), UsernamePasswordAuthenticationFilter.class)
				.addFilterBefore(new CustomerBearerTokenFilter(tokenService), UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}

	@Bean
	UrlBasedCorsConfigurationSource corsConfigurationSource(
			@Value("${app.cors.allowed-origin:http://localhost:3000}") String allowedOrigin) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(List.of(allowedOrigin));
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
		configuration.setAllowCredentials(false);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}
}
