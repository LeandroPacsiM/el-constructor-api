package com.elconstructor.api.dto.response;

import com.elconstructor.api.entity.Usuario;

// Usuario como lo ve el frontend: SIN la clave, CON foto (o null) y estado.
public record UsuarioResponse(Long id, String nombre, String documento, String rol, String foto,
		Boolean activo) {

	public static UsuarioResponse de(Usuario u) {
		return new UsuarioResponse(u.getId(), u.getNombre(), u.getDocumento(), u.getRol(), u.getFoto(),
				u.isActivo());
	}
}
