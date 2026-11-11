package com.elconstructor.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Filtro que se ejecuta en cada request: si trae "Authorization: Bearer <jwt>"
// válido, deja al usuario autenticado. Si el token es malo, responde 401.
// Si no trae token, deja pasar y Security decidirá (401 solo en rutas protegidas).
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

	private final JwtService jwtService;

	public JwtAuthFilter(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String header = request.getHeader("Authorization");
		if (header == null || !header.startsWith("Bearer ")) {
			chain.doFilter(request, response);
			return;
		}
		try {
			Claims claims = jwtService.leerToken(header.substring(7));
			// Los números pequeños del JWT llegan como Integer: se leen como Number.
			Number id = claims.get("id", Number.class);
			String documento = claims.get("documento", String.class);
			if (documento == null) {
				documento = claims.getSubject(); // compatibilidad con tokens antiguos
			}
			String rol = claims.get("rol", String.class);
			AuthPrincipal principal = new AuthPrincipal(id.longValue(), documento, rol);
			UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
					principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
			SecurityContextHolder.getContext().setAuthentication(auth);
			chain.doFilter(request, response);
		} catch (JwtException | IllegalArgumentException | NullPointerException e) {
			responder401(response, "Token inválido o expirado");
		}
	}

	private void responder401(HttpServletResponse response, String mensaje) throws IOException {
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.getWriter().write("{\"message\":\"" + mensaje + "\"}");
	}
}
