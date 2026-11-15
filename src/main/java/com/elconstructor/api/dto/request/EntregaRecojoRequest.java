package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotBlank;

// Body de POST /pedidos/recojo/entregar: el codigo que muestra el cliente.
public record EntregaRecojoRequest(
		@NotBlank(message = "El codigo es obligatorio") String codigo) {
}
