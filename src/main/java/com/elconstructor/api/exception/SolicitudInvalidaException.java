package com.elconstructor.api.exception;

// Datos válidos en forma pero inválidos en fondo → 400.
// (Las anotaciones @NotBlank/@Size cubren lo vacío; esto cubre lo demás:
// largo post-trim, tipo de archivo, etc.).
public class SolicitudInvalidaException extends RuntimeException {

	public SolicitudInvalidaException(String mensaje) {
		super(mensaje);
	}
}
