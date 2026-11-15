package com.elconstructor.api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

// Body de POST /pedidos/tienda: venta de mostrador hecha por STAFF/ADMIN.
// El vendedor sale del token; el cliente puede ser anonimo (clienteNombre opcional).
public record VentaTiendaRequest(
		@NotEmpty(message = "La venta debe tener al menos un item") List<@Valid ItemPedidoRequest> items,
		String clienteNombre) {
}
