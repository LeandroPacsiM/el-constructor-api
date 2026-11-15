package com.elconstructor.api.controller;

import com.elconstructor.api.dto.response.ResumenResponse;
import com.elconstructor.api.dto.response.TopProductoResponse;
import com.elconstructor.api.dto.response.VentaDiaResponse;
import com.elconstructor.api.dto.response.VentasResponse;
import com.elconstructor.api.exception.AccesoDenegadoException;
import com.elconstructor.api.security.AuthPrincipal;
import com.elconstructor.api.service.ReporteService;
import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Reportes de solo lectura para el dashboard (solo ADMIN).
// Las ventas e ingresos excluyen pedidos CANCELADO (ver ReporteService).
@RestController
@RequestMapping("/reportes")
public class ReporteController {

	private final ReporteService reportes;

	public ReporteController(ReporteService reportes) {
		this.reportes = reportes;
	}

	// Cifras generales: usuarios, productos, stock bajo, pedidos y ventas.
	@GetMapping("/resumen")
	public ResumenResponse resumen() {
		exigirAdmin();
		return reportes.resumen();
	}

	// Productos más vendidos por unidades (limite 1-20, por defecto 5).
	@GetMapping("/top-productos")
	public List<TopProductoResponse> topProductos(
			@RequestParam(required = false, defaultValue = "5") int limite) {
		exigirAdmin();
		return reportes.topProductos(limite);
	}

	// Ventas de los últimos días con ceros incluidos (dias 1-30, por defecto 7).
	@GetMapping("/ventas-por-dia")
	public List<VentaDiaResponse> ventasPorDia(
			@RequestParam(required = false, defaultValue = "7") int dias) {
		exigirAdmin();
		return reportes.ventasPorDia(dias);
	}

	// Ventas filtrables para reportes: ?canal=TIENDA|ONLINE&vendedorId=
	// Excluye CANCELADO. Sin filtros = todas (tienda + online).
	@GetMapping("/ventas")
	public VentasResponse ventas(
			@RequestParam(required = false) String canal,
			@RequestParam(required = false) Long vendedorId) {
		exigirAdmin();
		return reportes.ventas(canal, vendedorId);
	}

	private void exigirAdmin() {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		if (!(principal instanceof AuthPrincipal ap) || !"ADMIN".equals(ap.rol())) {
			throw new AccesoDenegadoException("Solo un administrador puede ver reportes");
		}
	}
}
