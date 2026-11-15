package com.elconstructor.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// Body de PATCH /pedidos/{id}/estado. Solo acepta estados del flujo de venta.
public record PedidoEstadoRequest(
		@NotBlank(message = "El estado es obligatorio") @Pattern(regexp = "^(PENDIENTE|CONFIRMADO|EN_PREPARACION|LISTO_PARA_RECOGER|ENVIADO|ENTREGADO|CANCELADO)$", message = "Estado de pedido inválido") String estado) {
}
