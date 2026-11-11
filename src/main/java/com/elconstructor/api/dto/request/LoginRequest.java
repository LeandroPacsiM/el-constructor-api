package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotBlank;

// Body de POST /usuarios/login. OJO: se llaman "documento" y "clave"
// (NO email/password), igual que en el frontend.
public record LoginRequest(
		@NotBlank(message = "El documento es obligatorio") String documento,
		@NotBlank(message = "La clave es obligatoria") String clave) {
}
