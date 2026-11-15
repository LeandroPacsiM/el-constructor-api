package com.elconstructor.api.controller;

import com.elconstructor.api.dto.request.CrearPedidoRequest;
import com.elconstructor.api.dto.request.EntregaRecojoRequest;
import com.elconstructor.api.dto.request.PedidoEstadoRequest;
import com.elconstructor.api.dto.request.VentaTiendaRequest;
import com.elconstructor.api.dto.response.PedidoResponse;
import com.elconstructor.api.entity.Pedido;
import com.elconstructor.api.exception.AccesoDenegadoException;
import com.elconstructor.api.security.AuthPrincipal;
import com.elconstructor.api.service.PedidoService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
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

	// Estados que un STAFF puede poner sin código. ENTREGADO exige el código.
	private static final Set<String> ESTADOS_STAFF = Set.of(
			"CONFIRMADO", "EN_PREPARACION", "LISTO_PARA_RECOGER");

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

	// Venta de caja (STAFF/ADMIN). El vendedor sale del token, no del body.
	@PostMapping("/tienda")
	public ResponseEntity<PedidoResponse> crearTienda(@Valid @RequestBody VentaTiendaRequest req) {
		AuthPrincipal actual = exigirStaffOAdmin();
		Pedido creado = pedidos.crearTienda(actual.id(), req.clienteNombre(), req.items());
		return ResponseEntity.status(HttpStatus.CREATED).body(PedidoResponse.de(creado));
	}

	// Pedidos online para preparar y entregar (STAFF/ADMIN).
	@GetMapping("/online")
	public List<PedidoResponse> listarOnline() {
		exigirStaffOAdmin();
		return pedidos.listarOnline().stream().map(PedidoResponse::de).toList();
	}

	// Ventas de mostrador (STAFF/ADMIN): nacen ENTREGADO, sin código.
	@GetMapping("/tienda")
	public List<PedidoResponse> listarTienda() {
		exigirStaffOAdmin();
		return pedidos.listarTienda().stream().map(PedidoResponse::de).toList();
	}

	// Vista previa del pedido antes de entregarlo (STAFF/ADMIN).
	@GetMapping("/recojo/{codigo}")
	public PedidoResponse buscarRecojo(@PathVariable String codigo) {
		exigirStaffOAdmin();
		return PedidoResponse.de(pedidos.buscarPorCodigo(codigo));
	}

	// Entrega con el código del cliente. Código usado/cancelado → 400.
	@PostMapping("/recojo/entregar")
	public PedidoResponse entregarRecojo(@Valid @RequestBody EntregaRecojoRequest req) {
		exigirStaffOAdmin();
		return PedidoResponse.de(pedidos.entregarPorCodigo(req.codigo()));
	}

	// Todos los pedidos para administración (solo ADMIN) → 200.
	@GetMapping("/todos")
	public List<PedidoResponse> listarTodos() {
		AuthPrincipal actual = yo();
		if (!"ADMIN".equals(actual.rol())) {
			throw new AccesoDenegadoException("Solo un administrador puede ver todos los pedidos");
		}
		return pedidos.listarTodos().stream().map(PedidoResponse::de).toList();
	}

	// ADMIN cambia cualquier estado. STAFF solo pedidos online y solo hasta
	// LISTO_PARA_RECOGER: ENTREGADO se hace con el código de recojo.
	@PatchMapping("/{id}/estado")
	public PedidoResponse cambiarEstado(@PathVariable Long id,
			@Valid @RequestBody PedidoEstadoRequest req) {
		AuthPrincipal actual = yo();
		if ("ADMIN".equals(actual.rol())) {
			return PedidoResponse.de(pedidos.cambiarEstado(id, req.estado()));
		}
		if ("STAFF".equals(actual.rol())) {
			Pedido pedido = pedidos.obtener(id);
			if (!PedidoService.CANAL_ONLINE.equals(pedido.getCanal())) {
				throw new AccesoDenegadoException("Solo puedes cambiar pedidos online");
			}
			if (!ESTADOS_STAFF.contains(req.estado())) {
				throw new AccesoDenegadoException("Para entregar un pedido usa el código de recojo");
			}
			return PedidoResponse.de(pedidos.cambiarEstado(id, req.estado()));
		}
		throw new AccesoDenegadoException("Solo el personal puede cambiar el estado");
	}

	// Usuario del token actual (lo dejó el JwtAuthFilter).
	private AuthPrincipal yo() {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		if (principal instanceof AuthPrincipal ap) {
			return ap;
		}
		throw new AccesoDenegadoException("No autenticado");
	}

	private AuthPrincipal exigirStaffOAdmin() {
		AuthPrincipal actual = yo();
		if (!"STAFF".equals(actual.rol()) && !"ADMIN".equals(actual.rol())) {
			throw new AccesoDenegadoException("Solo el personal de tienda puede hacer esto");
		}
		return actual;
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
