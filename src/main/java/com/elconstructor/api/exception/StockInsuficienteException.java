package com.elconstructor.api.exception;

// Se pidió más cantidad de la disponible → 400.
public class StockInsuficienteException extends RuntimeException {

	public StockInsuficienteException(String mensaje) {
		super(mensaje);
	}
}
