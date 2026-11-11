package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Body de PATCH /usuarios/password. El usuario NO se envía: sale del JWT.
// Nueva inválida (vacía o <4 caracteres) → 400 vía GlobalExceptionHandler.
public record CambiarClaveRequest(
		@NotBlank(message = "La clave actual es obligatoria") String actual,
		@NotBlank(message = "La nueva clave es obligatoria") @Size(min = 4, message = "La nueva clave debe tener al menos 4 caracteres") String nueva) {
}
