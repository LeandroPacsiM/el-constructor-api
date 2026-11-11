package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotNull;

// Body de PATCH /productos/{id}/estado. false = descontinuar (borrado
// lógico, sale del catálogo pero se conserva el historial), true = restaurar.
public record ProductoEstadoRequest(
		@NotNull(message = "El estado es obligatorio") Boolean activo) {
}
