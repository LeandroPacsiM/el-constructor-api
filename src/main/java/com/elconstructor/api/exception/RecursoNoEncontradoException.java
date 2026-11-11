package com.elconstructor.api.exception;

// Usuario o producto inexistente → 404.
public class RecursoNoEncontradoException extends RuntimeException {

	public RecursoNoEncontradoException(String mensaje) {
		super(mensaje);
	}
}
