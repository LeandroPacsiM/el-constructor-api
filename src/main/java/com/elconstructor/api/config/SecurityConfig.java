package com.elconstructor.api.config;

import com.elconstructor.api.security.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

// Reglas de seguridad (los paths son SIN el /api del context-path):
// - Públicas: login, registro y ver productos.
// - Todo lo demás (pedidos) exige JWT válido. Sin sesiones en servidor.
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	private final JwtAuthFilter jwtAuthFilter;

	public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
		this.jwtAuthFilter = jwtAuthFilter;
	}

	@Bean
	SecurityFilterChain filtro(HttpSecurity http) throws Exception {
		http
				// CORS del CorsConfig (orígenes LAN cambiantes): atiende el preflight
				// OPTIONS antes de exigir auth (en web el navegador lo pide siempre).
				.cors(cors -> {
				})
				.csrf(csrf -> csrf.disable())
				.sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(errores -> errores
						.authenticationEntryPoint((req, res, ex) -> responder(res, 401,
								"No autenticado: falta un token Bearer válido"))
						.accessDeniedHandler((req, res, ex) -> responder(res, 403,
								"Sin permiso para este recurso")))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, "/usuarios/login", "/usuarios", "/usuarios/recuperar")
						.permitAll()
						.requestMatchers(HttpMethod.GET, "/productos/**", "/img/**").permitAll()
						.anyRequest().authenticated())
				.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	private void responder(jakarta.servlet.http.HttpServletResponse res, int estado, String mensaje)
			throws java.io.IOException {
		res.setStatus(estado);
		res.setContentType(MediaType.APPLICATION_JSON_VALUE);
		res.getWriter().write("{\"message\":\"" + mensaje + "\"}");
	}
}
