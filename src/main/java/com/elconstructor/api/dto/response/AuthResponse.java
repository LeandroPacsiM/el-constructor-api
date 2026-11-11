package com.elconstructor.api.dto.response;

// Respuesta del login: { token, user }. El frontend guarda ambos en sesión.
public record AuthResponse(String token, UsuarioResponse user) {
}
