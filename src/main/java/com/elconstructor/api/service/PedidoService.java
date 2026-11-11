package com.elconstructor.api.service;

import com.elconstructor.api.dto.request.ItemPedidoRequest;
import com.elconstructor.api.entity.Pedido;
import com.elconstructor.api.entity.PedidoItem;
import com.elconstructor.api.entity.Producto;
import com.elconstructor.api.entity.Usuario;
import com.elconstructor.api.exception.RecursoNoEncontradoException;
import com.elconstructor.api.exception.StockInsuficienteException;
import com.elconstructor.api.repository.PedidoRepository;
import com.elconstructor.api.repository.ProductoRepository;
import com.elconstructor.api.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class PedidoService {

	private final PedidoRepository pedidos;
	private final ProductoRepository productos;
	private final UsuarioRepository usuarios;

	public PedidoService(PedidoRepository pedidos, ProductoRepository productos, UsuarioRepository usuarios) {
		this.pedidos = pedidos;
		this.productos = productos;
		this.usuarios = usuarios;
	}

	@Transactional(readOnly = true)
	public List<Pedido> listarPorUsuario(Long userId) {
		return pedidos.findByUsuarioIdOrderByFechaDesc(userId);
	}

	// Todos los pedidos para administración, del más reciente al más antiguo.
	@Transactional(readOnly = true)
	public List<Pedido> listarTodos() {
		return pedidos.findAllByOrderByFechaDesc();
	}

	// Cambia el estado del pedido. Estado inválido → 400 (lo valida el DTO).
	// Inexistente → 404.
	@Transactional
	public Pedido cambiarEstado(Long id, String estado) {
		Pedido pedido = pedidos.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("Pedido no existe"));
		pedido.setEstado(estado);
		return pedidos.save(pedido);
	}

	
	@Transactional
	public Pedido crear(Long userId, List<ItemPedidoRequest> items) {
		Usuario usuario = usuarios.findById(userId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Usuario no existe"));

		Pedido pedido = new Pedido();
		pedido.setUsuario(usuario);
		pedido.setEstado("PENDIENTE");
		pedido.setFecha(LocalDateTime.now());

		double total = 0;
		for (ItemPedidoRequest item : items) {
			Producto producto = productos.findById(item.productoId())
					.orElseThrow(() -> new RecursoNoEncontradoException(
							"Producto no existe: " + item.productoId()));
			if (producto.getStock() < item.cantidad()) {
				throw new StockInsuficienteException("Stock insuficiente de " + producto.getNombre());
			}
			producto.setStock(producto.getStock() - item.cantidad());

			PedidoItem linea = new PedidoItem();
			linea.setPedido(pedido);
			linea.setProducto(producto);
			linea.setCantidad(item.cantidad());
			linea.setPrecio(producto.getPrecio());
			pedido.getItems().add(linea);

			total += producto.getPrecio() * item.cantidad();
		}
		pedido.setTotal(total);
		return pedidos.save(pedido);
	}
}
