package com.elconstructor.api.controller;

import com.elconstructor.api.dto.request.CrearPedidoRequest;
import com.elconstructor.api.dto.request.PedidoEstadoRequest;
import com.elconstructor.api.dto.response.PedidoResponse;
import com.elconstructor.api.entity.Pedido;
import com.elconstructor.api.exception.AccesoDenegadoException;
import com.elconstructor.api.security.AuthPrincipal;
import com.elconstructor.api.service.PedidoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {

	private final PedidoService pedidos;

	public PedidoController(PedidoService pedidos) {
		this.pedidos = pedidos;
	}

	@GetMapping
	public List<PedidoResponse> listar(@RequestParam Long userId) {
		exigirAccesoSobre(userId);
		return pedidos.listarPorUsuario(userId).stream().map(PedidoResponse::de).toList();
	}

	@PostMapping
	public ResponseEntity<PedidoResponse> crear(@Valid @RequestBody CrearPedidoRequest req) {
		exigirAccesoSobre(req.userId());
		Pedido creado = pedidos.crear(req.userId(), req.items());
		return ResponseEntity.status(HttpStatus.CREATED).body(PedidoResponse.de(creado));
	}

	// Todos los pedidos para administración (solo ADMIN) → 200.
	// Incluye el nombre del cliente en cada pedido (ver PedidoResponse).
	@GetMapping("/todos")
	public List<PedidoResponse> listarTodos() {
		AuthPrincipal actual = yo();
		if (!"ADMIN".equals(actual.rol())) {
			throw new AccesoDenegadoException("Solo un administrador puede ver todos los pedidos");
		}
		return pedidos.listarTodos().stream().map(PedidoResponse::de).toList();
	}

	// Cambia el estado con { estado }. Estado inválido → 400, inexistente → 404.
	@PatchMapping("/{id}/estado")
	public PedidoResponse cambiarEstado(@PathVariable Long id,
			@Valid @RequestBody PedidoEstadoRequest req) {
		AuthPrincipal actual = yo();
		if (!"ADMIN".equals(actual.rol())) {
			throw new AccesoDenegadoException("Solo un administrador puede cambiar el estado");
		}
		return PedidoResponse.de(pedidos.cambiarEstado(id, req.estado()));
	}

	// Usuario del token actual (lo dejó el JwtAuthFilter).
	private AuthPrincipal yo() {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		if (principal instanceof AuthPrincipal ap) {
			return ap;
		}
		throw new AccesoDenegadoException("No autenticado");
	}

	// Un CLIENTE solo opera sobre SUS pedidos; el ADMIN sobre los de cualquiera.
	private void exigirAccesoSobre(Long userId) {
		AuthPrincipal actual = yo();
		if ("ADMIN".equals(actual.rol())) {
			return;
		}
		if (!actual.id().equals(userId)) {
			throw new AccesoDenegadoException("Solo puedes ver tus propios pedidos");
		}
	}
}
