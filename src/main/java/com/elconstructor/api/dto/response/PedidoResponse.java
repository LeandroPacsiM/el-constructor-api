package com.elconstructor.api.dto.response;

import com.elconstructor.api.entity.Pedido;
import com.elconstructor.api.entity.Usuario;
import java.time.LocalDateTime;
import java.util.List;

// Pedido como lo espera el frontend:
// { id, userId, cliente, documento, clienteNombre, canal, vendedorId, vendedor,
//   codigoRecojo, items, total, estado, fecha }.
// En ventas de mostrador userId/cliente/documento pueden ser null.
public record PedidoResponse(
		Long id,
		Long userId,
		String cliente,
		String documento,
		String clienteNombre,
		String canal,
		Long vendedorId,
		String vendedor,
		String codigoRecojo,
		List<ItemPedidoResponse> items,
		Double total,
		String estado,
		LocalDateTime fecha) {

	public static PedidoResponse de(Pedido p) {
		List<ItemPedidoResponse> items = p.getItems().stream()
				.map(i -> new ItemPedidoResponse(i.getProducto().getId(), i.getCantidad(), i.getPrecio()))
				.toList();
		Usuario cliente = p.getUsuario();
		Usuario vendedor = p.getVendedor();
		String nombreCliente = cliente != null
				? cliente.getNombre()
				: (p.getClienteNombre() == null || p.getClienteNombre().isBlank()
						? "Consumidor final"
						: p.getClienteNombre());
		return new PedidoResponse(
				p.getId(),
				cliente != null ? cliente.getId() : null,
				nombreCliente,
				cliente != null ? cliente.getDocumento() : null,
				p.getClienteNombre(),
				p.getCanal(),
				vendedor != null ? vendedor.getId() : null,
				vendedor != null ? vendedor.getNombre() : null,
				p.getCodigoRecojo(),
				items,
				p.getTotal(),
				p.getEstado(),
				p.getFecha());
	}
}
