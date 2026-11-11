package com.elconstructor.api.service;

import com.elconstructor.api.entity.Usuario;
import com.elconstructor.api.exception.CredencialesInvalidasException;
import com.elconstructor.api.exception.RecursoNoEncontradoException;
import com.elconstructor.api.exception.SolicitudInvalidaException;
import com.elconstructor.api.exception.UsuarioYaExisteException;
import com.elconstructor.api.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

// Lógica de login y registro. (La clave se compara en texto plano porque
// es una demo universitaria con seed fijo, igual que el mock del frontend).
@Service
public class UsuarioService {

	private final UsuarioRepository usuarios;

	public UsuarioService(UsuarioRepository usuarios) {
		this.usuarios = usuarios;
	}

	// Busca por documento (correo o DNI) y valida la clave. Falla → 401.
	// Un usuario desactivado tampoco entra (borrado lógico) → 401.
	public Usuario login(String documento, String clave) {
		Usuario usuario = usuarios.findByDocumento(documento).orElseThrow(
				() -> new CredencialesInvalidasException("Credenciales inválidas"));
		if (!usuario.isActivo()) {
			throw new CredencialesInvalidasException("Usuario desactivado. Contacta al administrador");
		}
		if (!usuario.getClave().equals(clave)) {
			throw new CredencialesInvalidasException("Credenciales inválidas");
		}
		return usuario;
	}

	// Cambia la clave del usuario logueado (el documento viene del JWT, no del body).
	// Se trimea todo (el frontend también trimea por tolerancia) y se revalida
	// el largo DESPUÉS del trim: " abc " pasa el @Size pero queda en 3 → 400.
	public void cambiarClave(String documento, String actual, String nueva) {
		String actualLimpia = actual.trim();
		String nuevaLimpia = nueva.trim();
		if (nuevaLimpia.length() < 4) {
			throw new SolicitudInvalidaException("La nueva clave debe tener al menos 4 caracteres");
		}
		Usuario usuario = usuarios.findByDocumento(documento)
				.filter(u -> u.getClave().equals(actualLimpia))
				.orElseThrow(() -> new CredencialesInvalidasException("La clave actual es incorrecta"));
		usuario.setClave(nuevaLimpia);
		usuarios.save(usuario);
	}

	// Recupera la clave solo con el documento (público: no hay email/SMS en el alcance).
	// Documento inexistente → 404. Nueva inválida → 400.
	public void recuperarClave(String documento, String nueva) {
		Usuario usuario = usuarios.findByDocumento(documento.trim())
				.orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con ese documento"));
		String nuevaLimpia = nueva.trim();
		if (nuevaLimpia.length() < 4) {
			throw new SolicitudInvalidaException("La nueva clave debe tener al menos 4 caracteres");
		}
		usuario.setClave(nuevaLimpia);
		usuarios.save(usuario);
	}

	// Edita el nombre propio (documento y rol no se tocan).
	public Usuario editarPerfil(String documento, String nombre) {
		Usuario usuario = usuarios.findByDocumento(documento)
				.orElseThrow(() -> new RecursoNoEncontradoException("Usuario no existe"));
		usuario.setNombre(nombre.trim());
		return usuarios.save(usuario);
	}

	// Crea el usuario. El documento no se puede repetir. Rol por defecto: CLIENTE.
	public Usuario registrar(String nombre, String documento, String clave, String rol) {
		if (usuarios.existsByDocumento(documento)) {
			throw new UsuarioYaExisteException("El documento ya está registrado");
		}
		String rolFinal = (rol == null || rol.isBlank()) ? "CLIENTE" : rol.toUpperCase();
		return usuarios.save(new Usuario(nombre, documento, clave, rolFinal));
	}

	// ---- Administración (solo ADMIN, ver UsuarioController) ----

	// Lista todos los usuarios (activos e inactivos).
	public java.util.List<Usuario> listarTodos() {
		return usuarios.findAll();
	}

	// Un usuario por id. Inexistente → 404.
	public Usuario obtenerPorId(Long id) {
		return usuarios.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException("Usuario no existe"));
	}

	// Cambia el rol (CLIENTE ↔ ADMIN). Rol inválido → 400 (lo valida el DTO).
	// Un admin no puede quitarse su propio rol → 400 (evita quedarse sin admins).
	public Usuario cambiarRol(Long id, String rol, Long adminId) {
		Usuario usuario = obtenerPorId(id);
		if (id.equals(adminId) && !"ADMIN".equals(rol.toUpperCase())) {
			throw new SolicitudInvalidaException("No puedes quitarte tu propio rol de administrador");
		}
		usuario.setRol(rol.toUpperCase());
		return usuarios.save(usuario);
	}

	// Activa o desactiva (borrado lógico). Un admin no puede desactivarse a sí
	// mismo → 400 (evita bloquear la administración).
	public Usuario cambiarEstado(Long id, boolean activo, Long adminId) {
		Usuario usuario = obtenerPorId(id);
		if (id.equals(adminId) && !activo) {
			throw new SolicitudInvalidaException("No puedes desactivar tu propia cuenta");
		}
		usuario.setActivo(activo);
		return usuarios.save(usuario);
	}
}
