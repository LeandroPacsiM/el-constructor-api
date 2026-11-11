package com.elconstructor.api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

// Body de POST /pedidos: { userId, items: [{ productoId, cantidad }] }.
public record CrearPedidoRequest(
		@NotNull(message = "El userId es obligatorio") Long userId,
		@NotEmpty(message = "El pedido debe tener al menos un item") List<@Valid ItemPedidoRequest> items) {
}
