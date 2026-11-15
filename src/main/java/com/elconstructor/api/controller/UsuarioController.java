package com.elconstructor.api.controller;

import com.elconstructor.api.dto.request.CambiarClaveRequest;
import com.elconstructor.api.dto.request.CambiarEstadoRequest;
import com.elconstructor.api.dto.request.CambiarRolRequest;
import com.elconstructor.api.dto.request.EditarPerfilRequest;
import com.elconstructor.api.dto.request.LoginRequest;
import com.elconstructor.api.dto.request.RecuperarClaveRequest;
import com.elconstructor.api.dto.request.RegistroUsuarioRequest;
import com.elconstructor.api.dto.response.AuthResponse;
import com.elconstructor.api.dto.response.UsuarioResponse;
import com.elconstructor.api.entity.Usuario;
import com.elconstructor.api.exception.AccesoDenegadoException;
import com.elconstructor.api.security.AuthPrincipal;
import com.elconstructor.api.security.JwtService;
import com.elconstructor.api.service.FotoService;
import com.elconstructor.api.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

// Rutas públicas: POST /usuarios/login, POST /usuarios (registro) y
// POST /usuarios/recuperar. El resto exige JWT (ver SecurityConfig).
@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

	private final UsuarioService usuarios;
	private final FotoService fotos;
	private final JwtService jwt;

	public UsuarioController(UsuarioService usuarios, FotoService fotos, JwtService jwt) {
		this.usuarios = usuarios;
		this.fotos = fotos;
		this.jwt = jwt;
	}

	// Login con { documento, clave } → 200 { token, user } o 401 si falla.
	@PostMapping("/login")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
		Usuario usuario = usuarios.login(req.documento().trim(), req.clave());
		return ResponseEntity.ok(new AuthResponse(jwt.generarToken(usuario), UsuarioResponse.de(usuario)));
	}

	// Registro público: siempre crea CLIENTE. El rol del body se ignora a
	// propósito; STAFF/ADMIN solo los asigna un ADMIN por PATCH /{id}/rol.
	@PostMapping
	public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroUsuarioRequest req) {
		Usuario creado = usuarios.registrar(req.nombre(), req.documento().trim(), req.clave(), "CLIENTE");
		return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponse.de(creado));
	}

	// Cambio de clave del usuario logueado (PROTEGIDO: exige JWT).
	// Body { actual, nueva }; el usuario sale del token, NO del body.
	// → 200 { message } | actual errónea → 401 | nueva inválida → 400.
	@PatchMapping("/password")
	public ResponseEntity<Map<String, String>> cambiarClave(@Valid @RequestBody CambiarClaveRequest req) {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		if (!(principal instanceof AuthPrincipal ap)) {
			throw new AccesoDenegadoException("No autenticado");
		}
		usuarios.cambiarClave(yo().documento(), req.actual(), req.nueva());
		return ResponseEntity.ok(Map.of("message", "Contraseña actualizada"));
	}

	// Recupero de clave SIN sesión (público): con solo el documento se fija
	// una clave nueva (no hay email/SMS en el alcance del proyecto).
	// → 200 { message } | documento inexistente → 404 | nueva inválida → 400.
	@PostMapping("/recuperar")
	public ResponseEntity<Map<String, String>> recuperar(@Valid @RequestBody RecuperarClaveRequest req) {
		usuarios.recuperarClave(req.documento(), req.nueva());
		return ResponseEntity.ok(Map.of("message", "Contraseña restablecida. Ingresa con tu nueva clave."));
	}

	// Edita el nombre del usuario logueado (PROTEGIDO).
	// → 200 usuario sin clave | nombre vacío → 400.
	@PutMapping("/perfil")
	public ResponseEntity<UsuarioResponse> editarPerfil(@Valid @RequestBody EditarPerfilRequest req) {
		Usuario actualizado = usuarios.editarPerfil(yo().documento(), req.nombre());
		return ResponseEntity.ok(UsuarioResponse.de(actualizado));
	}

	// Sube la foto de perfil del usuario logueado (PROTEGIDO).
	// multipart con campo `file` (JPG/PNG/WEBP, máx. 2 MB) → 200 { imagen }.
	@PostMapping(value = "/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<Map<String, String>> subirFoto(@RequestParam("file") MultipartFile file) {
		String url = fotos.guardarFoto(yo().id(), file);
		return ResponseEntity.ok(Map.of("imagen", url));
	}

	// ---- Administración: solo rol ADMIN (CLIENTE → 403) ----

	// Perfil propio desde el token (cualquier sesión válida).
	// Sirve para validar la sesión al arrancar la app y refrescar rol/estado.
	@GetMapping("/me")
	public UsuarioResponse miPerfil() {
		return UsuarioResponse.de(usuarios.obtenerPorId(yo().id()));
	}

	// Lista todos los usuarios, activos e inactivos.
	@GetMapping
	public List<UsuarioResponse> listar() {
		exigirAdmin();
		return usuarios.listarTodos().stream().map(UsuarioResponse::de).toList();
	}

	// Un usuario por id. Inexistente → 404.
	@GetMapping("/{id}")
	public UsuarioResponse obtener(@PathVariable Long id) {
		exigirAdmin();
		return UsuarioResponse.de(usuarios.obtenerPorId(id));
	}

	// Cambia el rol con { rol: CLIENTE|STAFF|ADMIN }. Rol inválido → 400.
	// Quitarse el propio rol ADMIN → 400.
	@PatchMapping("/{id}/rol")
	public UsuarioResponse cambiarRol(@PathVariable Long id, @Valid @RequestBody CambiarRolRequest req) {
		AuthPrincipal admin = exigirAdmin();
		return UsuarioResponse.de(usuarios.cambiarRol(id, req.rol(), admin.id()));
	}

	// Activa o desactiva con { activo: true|false } (borrado lógico).
	// Desactivarse a sí mismo → 400.
	@PatchMapping("/{id}/estado")
	public UsuarioResponse cambiarEstado(@PathVariable Long id,
			@Valid @RequestBody CambiarEstadoRequest req) {
		AuthPrincipal admin = exigirAdmin();
		return UsuarioResponse.de(usuarios.cambiarEstado(id, req.activo(), admin.id()));
	}

	// El que llama debe ser ADMIN; si no, 403. Devuelve el principal para
	// comparar ids (nadie se degrada ni se desactiva a sí mismo).
	private AuthPrincipal exigirAdmin() {
		AuthPrincipal actual = yo();
		if (!"ADMIN".equals(actual.rol())) {
			throw new AccesoDenegadoException("Solo un administrador puede gestionar usuarios");
		}
		return actual;
	}

	// Usuario del token actual (lo dejó el JwtAuthFilter).
	private AuthPrincipal yo() {
		Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		if (principal instanceof AuthPrincipal ap) {
			return ap;
		}
		throw new AccesoDenegadoException("No autenticado");
	}
}
