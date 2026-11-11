package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotNull;

// Body de PATCH /usuarios/{id}/estado. false = desactivar (borrado lógico),
// true = restaurar. Un usuario desactivado no puede iniciar sesión.
public record CambiarEstadoRequest(
		@NotNull(message = "El estado es obligatorio") Boolean activo) {
}
