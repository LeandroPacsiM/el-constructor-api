package com.elconstructor.api.exception;

// Login fallido: documento inexistente o clave incorrecta → 401.
public class CredencialesInvalidasException extends RuntimeException {

	public CredencialesInvalidasException(String mensaje) {
		super(mensaje);
	}
}
