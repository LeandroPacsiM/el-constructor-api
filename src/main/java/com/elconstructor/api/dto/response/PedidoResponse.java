package com.elconstructor.api.dto.response;

import com.elconstructor.api.entity.Pedido;
import java.time.LocalDateTime;
import java.util.List;

// Pedido como lo espera el frontend:
// { id, userId, cliente, documento, items, total, estado, fecha }.
public record PedidoResponse(
		Long id,
		Long userId,
		String cliente,
		String documento,
		List<ItemPedidoResponse> items,
		Double total,
		String estado,
		LocalDateTime fecha) {

	public static PedidoResponse de(Pedido p) {
		List<ItemPedidoResponse> items = p.getItems().stream()
				.map(i -> new ItemPedidoResponse(i.getProducto().getId(), i.getCantidad(), i.getPrecio()))
				.toList();
		return new PedidoResponse(
				p.getId(), p.getUsuario().getId(), p.getUsuario().getNombre(),
				p.getUsuario().getDocumento(), items, p.getTotal(), p.getEstado(), p.getFecha());
	}
}
