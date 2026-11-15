package com.elconstructor.api.service;

import com.elconstructor.api.dto.response.ResumenResponse;
import com.elconstructor.api.dto.response.TopProductoResponse;
import com.elconstructor.api.dto.response.VentaDiaResponse;
import com.elconstructor.api.dto.response.PedidoResponse;
import com.elconstructor.api.dto.response.VentasResponse;
import com.elconstructor.api.entity.Pedido;
import com.elconstructor.api.entity.Producto;
import com.elconstructor.api.entity.Usuario;
import com.elconstructor.api.exception.SolicitudInvalidaException;
import com.elconstructor.api.repository.PedidoItemRepository;
import com.elconstructor.api.repository.PedidoRepository;
import com.elconstructor.api.repository.ProductoRepository;
import com.elconstructor.api.repository.UsuarioRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Agregados de solo lectura para el dashboard (no tocan el esquema).
// Las ventas e ingresos excluyen pedidos CANCELADO.
@Service
public class ReporteService {

	private static final int STOCK_BAJO = 20; // igual que el aviso del catálogo

	private final UsuarioRepository usuarios;
	private final ProductoRepository productos;
	private final PedidoRepository pedidos;
	private final PedidoItemRepository items;

	public ReporteService(UsuarioRepository usuarios, ProductoRepository productos,
			PedidoRepository pedidos, PedidoItemRepository items) {
		this.usuarios = usuarios;
		this.productos = productos;
		this.pedidos = pedidos;
		this.items = items;
	}

	@Transactional(readOnly = true)
	public ResumenResponse resumen() {
		List<Usuario> todosUsuarios = usuarios.findAll();
		List<Producto> todosProductos = productos.findAll();
		List<Pedido> todosPedidos = pedidos.findAll();
		List<Pedido> validos = todosPedidos.stream()
				.filter(p -> !"CANCELADO".equals(p.getEstado()))
				.toList();

		double ventasTotal = validos.stream().mapToDouble(Pedido::getTotal).sum();
		return new ResumenResponse(
				todosUsuarios.size(),
				todosUsuarios.stream().filter(Usuario::isActivo).count(),
				todosProductos.size(),
				todosProductos.stream().filter(Producto::isActivo).count(),
				todosProductos.stream()
						.filter(p -> p.isActivo() && p.getStock() < STOCK_BAJO)
						.count(),
				todosPedidos.size(),
				todosPedidos.stream().filter(p -> "PENDIENTE".equals(p.getEstado())).count(),
				ventasTotal,
				validos.isEmpty() ? 0 : ventasTotal / validos.size());
	}

	@Transactional(readOnly = true)
	public List<TopProductoResponse> topProductos(int limite) {
		int n = Math.min(Math.max(limite, 1), 20);
		return items.topProductos(PageRequest.of(0, n)).stream()
				.map(fila -> new TopProductoResponse(
						(Long) fila[0],
						(String) fila[1],
						((Number) fila[2]).longValue(),
						((Number) fila[3]).doubleValue()))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<VentaDiaResponse> ventasPorDia(int dias) {		int n = Math.min(Math.max(dias, 1), 30);
		LocalDate hoy = LocalDate.now();
		Map<LocalDate, long[]> conteo = new LinkedHashMap<>();
		Map<LocalDate, double[]> ingresos = new LinkedHashMap<>();
		for (int i = n - 1; i >= 0; i--) {
			LocalDate fecha = hoy.minusDays(i);
			conteo.put(fecha, new long[1]);
			ingresos.put(fecha, new double[1]);
		}
		for (Pedido p : pedidos.findAll()) {
			if ("CANCELADO".equals(p.getEstado())) {
				continue;
			}
			LocalDate fecha = p.getFecha().toLocalDate();
			if (conteo.containsKey(fecha)) {
				conteo.get(fecha)[0]++;
				ingresos.get(fecha)[0] += p.getTotal();
			}
		}
		List<VentaDiaResponse> salida = new ArrayList<>();
		conteo.forEach((fecha, c) -> salida.add(new VentaDiaResponse(fecha, c[0], ingresos.get(fecha)[0])));
		return salida;
	}

	// Ventas filtrables para el módulo de reportes (excluye CANCELADO).
	// Sin filtros = todas (tienda + online). canal: TIENDA|ONLINE.
	// vendedorId: solo ventas de mostrador de ese vendedor.
	@Transactional(readOnly = true)
	public VentasResponse ventas(String canal, Long vendedorId) {
		String c = (canal == null || canal.isBlank()) ? null : canal.trim().toUpperCase();
		if (c != null && !"ONLINE".equals(c) && !"TIENDA".equals(c)) {
			throw new SolicitudInvalidaException("Canal inválido (ONLINE o TIENDA)");
		}
		List<PedidoResponse> lista = pedidos.findAllByOrderByFechaDesc().stream()
				.filter(p -> !"CANCELADO".equals(p.getEstado()))
				.filter(p -> c == null || c.equals(p.getCanal()))
				.filter(p -> vendedorId == null
						|| (p.getVendedor() != null && vendedorId.equals(p.getVendedor().getId())))
				.map(PedidoResponse::de)
				.toList();
		double total = lista.stream().mapToDouble(PedidoResponse::total).sum();
		return new VentasResponse(lista.size(), total, lista);
	}
}
