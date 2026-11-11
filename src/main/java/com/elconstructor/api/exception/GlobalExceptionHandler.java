package com.elconstructor.api.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

// Traduce las excepciones de negocio a respuestas JSON con su código HTTP.
// Todas responden { "mensaje": "..." } para que el frontend las muestre fácil.
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(CredencialesInvalidasException.class)
	public ResponseEntity<Map<String, String>> credenciales(CredencialesInvalidasException e) {
		return estado(HttpStatus.UNAUTHORIZED, e.getMessage());
	}

	@ExceptionHandler(UsuarioYaExisteException.class)
	public ResponseEntity<Map<String, String>> duplicado(UsuarioYaExisteException e) {
		return estado(HttpStatus.CONFLICT, e.getMessage());
	}

	@ExceptionHandler(AccesoDenegadoException.class)
	public ResponseEntity<Map<String, String>> acceso(AccesoDenegadoException e) {
		return estado(HttpStatus.FORBIDDEN, e.getMessage());
	}

	@ExceptionHandler(RecursoNoEncontradoException.class)
	public ResponseEntity<Map<String, String>> noEncontrado(RecursoNoEncontradoException e) {
		return estado(HttpStatus.NOT_FOUND, e.getMessage());
	}

	@ExceptionHandler(StockInsuficienteException.class)
	public ResponseEntity<Map<String, String>> stock(StockInsuficienteException e) {
		return estado(HttpStatus.BAD_REQUEST, e.getMessage());
	}

	// Datos inválidos en fondo (largo post-trim, tipo de archivo, etc.) → 400.
	@ExceptionHandler(SolicitudInvalidaException.class)
	public ResponseEntity<Map<String, String>> solicitud(SolicitudInvalidaException e) {
		return estado(HttpStatus.BAD_REQUEST, e.getMessage());
	}

	// Archivo mayor a 2 MB: Spring lo rechaza antes del controlador → 400.
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<Map<String, String>> archivoGrande(MaxUploadSizeExceededException e) {
		return estado(HttpStatus.BAD_REQUEST, "La imagen no debe superar 2 MB");
	}

	// Falla no prevista: JSON 500 (nunca HTML ni stacktrace al cliente).
	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, String>> general(Exception e) {
		return estado(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
	}

	// Body con datos inválidos (@Valid): responde 400 con el primer error.
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, String>> validacion(MethodArgumentNotValidException e) {
		String mensaje = e.getBindingResult().getFieldErrors().stream()
				.findFirst()
				.map(error -> error.getDefaultMessage())
				.orElse("Datos inválidos");
		return estado(HttpStatus.BAD_REQUEST, mensaje);
	}

	private ResponseEntity<Map<String, String>> estado(HttpStatus codigo, String mensaje) {
		return ResponseEntity.status(codigo).body(Map.of("message", mensaje));
	}
}
