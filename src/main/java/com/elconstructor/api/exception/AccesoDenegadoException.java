package com.elconstructor.api.exception;

// Un CLIENTE intentó ver/crear pedidos de otro usuario → 403.
// (El ADMIN sí puede operar sobre cualquier usuario).
public class AccesoDenegadoException extends RuntimeException {

	public AccesoDenegadoException(String mensaje) {
		super(mensaje);
	}
}
