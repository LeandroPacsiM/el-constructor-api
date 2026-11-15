package com.elconstructor.api.service;

import com.elconstructor.api.dto.request.ItemPedidoRequest;
import com.elconstructor.api.entity.Pedido;
import com.elconstructor.api.entity.PedidoItem;
import com.elconstructor.api.entity.Producto;
import com.elconstructor.api.entity.Usuario;
import com.elconstructor.api.exception.RecursoNoEncontradoException;
import com.elconstructor.api.exception.SolicitudInvalidaException;
import com.elconstructor.api.exception.StockInsuficienteException;
import com.elconstructor.api.repository.PedidoRepository;
import com.elconstructor.api.repository.ProductoRepository;
import com.elconstructor.api.repository.UsuarioRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Pedidos online (carrito) y ventas de tienda (caja).
// El total y el stock SIEMPRE los calcula/descuenta el backend.
@Service
public class PedidoService {

	public static final String CANAL_ONLINE = "ONLINE";
	public static final String CANAL_TIENDA = "TIENDA";

	// Sin caracteres ambiguos (O/0/I/1) para dictar el código por teléfono.
	private static final char[] ALFABETO_CODIGO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
	private static final int LARGO_CODIGO = 6;
	private static final SecureRandom RANDOM = new SecureRandom();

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

	@Transactional(readOnly = true)
	public List<Pedido> listarOnline() {
		return pedidos.findByCanalOrderByFechaDesc(CANAL_ONLINE);
	}

	@Transactional(readOnly = true)
	public List<Pedido> listarTienda() {
		return pedidos.findByCanalOrderByFechaDesc(CANAL_TIENDA);
	}

	@Transactional(readOnly = true)
	public Pedido obtener(Long id) {
		return pedidos.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("Pedido no existe"));
	}

	@Transactional(readOnly = true)
	public Pedido buscarPorCodigo(String codigo) {
		return pedidos.findByCodigoRecojo(normalizarCodigo(codigo))
				.orElseThrow(() -> new RecursoNoEncontradoException("No hay un pedido con ese código"));
	}

	// Cambia el estado del pedido. Estado inválido → 400 (lo valida el DTO).
	// Las reglas de quién puede cambiar qué viven en el controlador.
	@Transactional
	public Pedido cambiarEstado(Long id, String estado) {
		Pedido pedido = obtener(id);
		pedido.setEstado(estado);
		return pedidos.save(pedido);
	}

	// Pedido del carrito: nace PENDIENTE y con código único de recojo.
	@Transactional
	public Pedido crear(Long userId, List<ItemPedidoRequest> items) {
		Usuario usuario = usuarios.findById(userId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Usuario no existe"));

		Pedido pedido = construirPedido(usuario, null, CANAL_ONLINE, null, items);
		pedido.setEstado("PENDIENTE");
		pedido.setCodigoRecojo(generarCodigoUnico());
		return pedidos.save(pedido);
	}

	// Venta de mostrador: sin cuenta de cliente, vendedor = STAFF/ADMIN del token.
	// Se cobra y se entrega en el acto, por eso nace ENTREGADO.
	@Transactional
	public Pedido crearTienda(Long vendedorId, String clienteNombre, List<ItemPedidoRequest> items) {
		Usuario vendedor = usuarios.findById(vendedorId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Vendedor no existe"));
		String nombre = (clienteNombre == null || clienteNombre.isBlank())
				? null
				: clienteNombre.trim();

		Pedido pedido = construirPedido(null, vendedor, CANAL_TIENDA, nombre, items);
		pedido.setEstado("ENTREGADO");
		return pedidos.save(pedido);
	}

	// Entrega de un pedido online validando el código que muestra el cliente.
	@Transactional
	public Pedido entregarPorCodigo(String codigo) {
		Pedido pedido = buscarPorCodigo(codigo);
		if (!CANAL_ONLINE.equals(pedido.getCanal())) {
			throw new SolicitudInvalidaException("Ese código no corresponde a un pedido online");
		}
		if ("ENTREGADO".equals(pedido.getEstado())) {
			throw new SolicitudInvalidaException("Ese código ya fue usado");
		}
		if ("CANCELADO".equals(pedido.getEstado())) {
			throw new SolicitudInvalidaException("El pedido está cancelado");
		}
		pedido.setEstado("ENTREGADO");
		return pedidos.save(pedido);
	}

	private Pedido construirPedido(Usuario cliente, Usuario vendedor, String canal,
			String clienteNombre, List<ItemPedidoRequest> items) {
		Pedido pedido = new Pedido();
		pedido.setUsuario(cliente);
		pedido.setVendedor(vendedor);
		pedido.setCanal(canal);
		pedido.setClienteNombre(clienteNombre);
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
		return pedido;
	}

	private String generarCodigoUnico() {
		for (int intento = 0; intento < 10; intento++) {
			StringBuilder sb = new StringBuilder(LARGO_CODIGO);
			for (int i = 0; i < LARGO_CODIGO; i++) {
				sb.append(ALFABETO_CODIGO[RANDOM.nextInt(ALFABETO_CODIGO.length)]);
			}
			String codigo = sb.toString();
			if (!pedidos.existsByCodigoRecojo(codigo)) {
				return codigo;
			}
		}
		throw new IllegalStateException("No se pudo generar un código de recojo único");
	}

	private String normalizarCodigo(String codigo) {
		if (codigo == null || codigo.isBlank()) {
			throw new SolicitudInvalidaException("El código es obligatorio");
		}
		return codigo.trim().toUpperCase();
	}
}
