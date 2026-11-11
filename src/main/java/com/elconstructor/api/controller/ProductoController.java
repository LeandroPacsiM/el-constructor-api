package com.elconstructor.api.controller;

import com.elconstructor.api.dto.request.ProductoEstadoRequest;
import com.elconstructor.api.dto.request.ProductoRequest;
import com.elconstructor.api.entity.Producto;
import com.elconstructor.api.exception.AccesoDenegadoException;
import com.elconstructor.api.security.AuthPrincipal;
import com.elconstructor.api.service.ProductoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Catálogo público: GET /productos?q=&categoria= (solo activos).
// La gestión (crear, editar, estado y ver inactivos) es solo ADMIN.
@RestController
@RequestMapping("/productos")
public class ProductoController {

	private final ProductoService productos;

	public ProductoController(ProductoService productos) {
		this.productos = productos;
	}

	@GetMapping
	public List<Producto> listar(
			@RequestParam(required = false) String q,
			@RequestParam(required = false) String categoria,
			@RequestParam(required = false, defaultValue = "false") boolean inactivos) {
		if (inactivos) {
			exigirAdmin();
			return productos.listarTodos(q, categoria);
		}
		return productos.listar(q, categoria);
	}

	// Crea el producto → 201 con el producto creado.
	@PostMapping
	public ResponseEntity<Producto> crear(@Valid @RequestBody ProductoRequest req) {
		exigirAdmin();
		Producto creado = productos.crear(req.nombre(), req.precio(), req.stock(), req.categoria(),
				req.imagen());
		return ResponseEntity.status(HttpStatus.CREATED).body(creado);
	}

	// Reemplaza los datos editables → 200. Inexistente → 404, datos mal → 400.
	@PutMapping("/{id}")
	public Producto actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest req) {
		exigirAdmin();
		return productos.actualizar(id, req.nombre(), req.precio(), req.stock(), req.categoria(),
				req.imagen());
	}

	// Descontinúa o restaura con { activo } → 200. No borra el historial.
	@PatchMapping("/{id}/estado")
	public Producto cambiarEstado(@PathVariable Long id,
			@Valid @RequestBody ProductoEstadoRequest req) {
		exigirAdmin();
		return productos.cambiarEstado(id, req.activo());
	}

	private void exigirAdmin() {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		if (!(principal instanceof AuthPrincipal ap) || !"ADMIN".equals(ap.rol())) {
			throw new AccesoDenegadoException("Solo un administrador puede gestionar productos");
		}
	}
}
