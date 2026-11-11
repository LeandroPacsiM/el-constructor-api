package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotBlank;

// Body de PUT /usuarios/perfil. Solo el nombre se edita
// (documento y rol salen del JWT y no se tocan).
public record EditarPerfilRequest(
		@NotBlank(message = "El nombre es obligatorio") String nombre) {
}
