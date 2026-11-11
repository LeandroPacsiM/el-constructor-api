package com.elconstructor.api.dto.response;

// Cifras generales del negocio para el dashboard del administrador.
// Las ventas e ingresos excluyen pedidos CANCELADO.
public record ResumenResponse(
		long usuariosTotal,
		long usuariosActivos,
		long productosTotal,
		long productosActivos,
		long stockBajo,
		long pedidosTotal,
		long pedidosPendientes,
		double ventasTotal,
		double ticketPromedio) {
}
