package com.elconstructor.api.dto.response;

import java.util.List;

// Ventas filtrables para reportes (excluye CANCELADO).
// cantidad = número de pedidos; total = suma; pedidos = detalle.
public record VentasResponse(
		long cantidad,
		double total,
		List<PedidoResponse> pedidos) {
}
