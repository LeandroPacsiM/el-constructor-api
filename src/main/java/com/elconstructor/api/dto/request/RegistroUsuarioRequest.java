package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotBlank;

// Body de POST /usuarios (registro). Si no mandan rol, se asume CLIENTE.
public record RegistroUsuarioRequest(
		@NotBlank(message = "El nombre es obligatorio") String nombre,
		@NotBlank(message = "El documento es obligatorio") String documento,
		@NotBlank(message = "La clave es obligatoria") String clave,
		String rol) {
}
