package com.elconstructor.api.dto.response;

// Producto más vendido: unidades e ingresos (sin CANCELADO).
public record TopProductoResponse(
		Long productoId,
		String nombre,
		long cantidad,
		double ingresos) {
}
