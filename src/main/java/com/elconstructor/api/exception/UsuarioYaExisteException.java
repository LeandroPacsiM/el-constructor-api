package com.elconstructor.api.exception;

// Registro con un documento ya existente → 409 Conflict (no 401:
// el usuario SÍ está autenticado/identificado, el recurso ya existe).
public class UsuarioYaExisteException extends RuntimeException {

	public UsuarioYaExisteException(String mensaje) {
		super(mensaje);
	}
}
