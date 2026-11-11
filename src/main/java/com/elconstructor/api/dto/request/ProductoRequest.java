package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Body de POST /productos y PUT /productos/{id}. La imagen es opcional
// (URL completa o vacía). El estado no va aquí: se maneja con
// PATCH /productos/{id}/estado.
public record ProductoRequest(
		@NotBlank(message = "El nombre es obligatorio") String nombre,
		@NotNull(message = "El precio es obligatorio") @Positive(message = "El precio debe ser mayor a 0") Double precio,
		@NotNull(message = "El stock es obligatorio") @Min(value = 0, message = "El stock no puede ser negativo") Integer stock,
		@NotBlank(message = "La categoría es obligatoria") String categoria,
		String imagen) {
}
