package com.elconstructor.api.security;

import com.elconstructor.api.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Crea y lee los JWT firmados con HS256.
// El secreto sale de la variable de entorno JWT_SECRET (ver application.properties).
@Service
public class JwtService {

	private final SecretKey llave;
	private final long expiracionMs;

	public JwtService(
			@Value("${app.jwt.secret}") String secreto,
			@Value("${app.jwt.expiration-ms}") long expiracionMs) {
		this.llave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
		this.expiracionMs = expiracionMs;
	}

	// Genera el token del login con id, documento y rol como claims.
	public String generarToken(Usuario usuario) {
		Map<String, Object> claims = new HashMap<>();
		claims.put("id", usuario.getId());
		claims.put("documento", usuario.getDocumento());
		claims.put("rol", usuario.getRol());
		Date ahora = new Date();
		return Jwts.builder()
				.claims(claims)
				.subject(usuario.getDocumento())
				.issuedAt(ahora)
				.expiration(new Date(ahora.getTime() + expiracionMs))
				.signWith(llave, Jwts.SIG.HS256) // HS256 explícito, como dice la guía
				.compact();
	}

	// Valida la firma y la vigencia. Si el token es malo o venció, lanza excepción.
	public Claims leerToken(String token) {
		return Jwts.parser()
				.verifyWith(llave)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}
}
