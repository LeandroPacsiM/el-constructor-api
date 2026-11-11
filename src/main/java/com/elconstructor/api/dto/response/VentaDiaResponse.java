package com.elconstructor.api.dto.response;

import java.time.LocalDate;

// Ventas de un día: cantidad de pedidos e ingresos (sin CANCELADO).
public record VentaDiaResponse(
		LocalDate fecha,
		long pedidos,
		double ingresos) {
}
