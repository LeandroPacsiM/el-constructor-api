package com.elconstructor.api.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Usuario(id, nombre, documento, clave, rol, foto, activo).
// "documento" acepta correo o DNI y es único. La clave NUNCA sale en el JSON.
@Entity
@Table(name = "usuarios")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String nombre;

	@Column(nullable = false, unique = true, length = 120)
	private String documento;

	@JsonIgnore // la clave nunca se serializa en las respuestas
	@Column(nullable = false, length = 120)
	private String clave;

	@Column(nullable = false, length = 20)
	private String rol; // CLIENTE, STAFF o ADMIN

	@Column(length = 255)
	private String foto; // URL absoluta de la foto de perfil, o null si no tiene

	// Borrado lógico: false = desactivado (no puede iniciar sesión).
	// Con ddl-auto=validate el esquema lo crea Flyway (db/migration), no Hibernate.
	@Column(nullable = false)
	private boolean activo = true;

	public Usuario() {
	}

	public Usuario(String nombre, String documento, String clave, String rol) {
		this.nombre = nombre;
		this.documento = documento;
		this.clave = clave;
		this.rol = rol;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getDocumento() {
		return documento;
	}

	public void setDocumento(String documento) {
		this.documento = documento;
	}

	public String getClave() {
		return clave;
	}

	public void setClave(String clave) {
		this.clave = clave;
	}

	public String getRol() {
		return rol;
	}

	public void setRol(String rol) {
		this.rol = rol;
	}

	public String getFoto() {
		return foto;
	}

	public void setFoto(String foto) {
		this.foto = foto;
	}

	public boolean isActivo() {
		return activo;
	}

	public void setActivo(boolean activo) {
		this.activo = activo;
	}
}
