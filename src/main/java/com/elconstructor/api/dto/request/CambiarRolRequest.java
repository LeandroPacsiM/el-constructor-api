package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// Body de PATCH /usuarios/{id}/rol. CLIENTE, STAFF o ADMIN (ver UsuarioService).
public record CambiarRolRequest(
		@NotBlank(message = "El rol es obligatorio") @Pattern(regexp = "^(CLIENTE|STAFF|ADMIN)$", message = "El rol debe ser CLIENTE, STAFF o ADMIN") String rol) {
}
