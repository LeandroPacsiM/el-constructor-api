package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Body de POST /usuarios/recuperar (público, sin sesión).
public record RecuperarClaveRequest(
		@NotBlank(message = "El documento es obligatorio") String documento,
		@NotBlank(message = "La nueva clave es obligatoria") @Size(min = 4, message = "La nueva clave debe tener al menos 4 caracteres") String nueva) {
}
