package com.elconstructor.api.dto.response;

// Una línea del pedido como la espera el frontend: { productoId, cantidad, precio }.
public record ItemPedidoResponse(Long productoId, Integer cantidad, Double precio) {
}
