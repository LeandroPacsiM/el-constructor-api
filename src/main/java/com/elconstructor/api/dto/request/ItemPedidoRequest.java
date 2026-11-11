package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Una línea del pedido que manda el cliente. El precio NO se recibe:
// lo pone el backend desde su propia tabla de productos.
public record ItemPedidoRequest(
		@NotNull(message = "El productoId es obligatorio") Long productoId,
		@NotNull(message = "La cantidad es obligatoria") @Min(value = 1, message = "La cantidad mínima es 1") Integer cantidad) {
}
