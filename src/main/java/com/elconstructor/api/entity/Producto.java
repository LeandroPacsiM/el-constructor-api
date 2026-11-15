package com.elconstructor.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Producto de ferretería tal como lo espera el frontend:
// { id, nombre, precio, stock, categoria, imagen, activo }.
@Entity
@Table(name = "productos")
public class Producto {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 150)
	private String nombre;

	@Column(nullable = false)
	private Double precio;

	@Column(nullable = false)
	private Integer stock;

	@Column(nullable = false, length = 60)
	private String categoria;

	@Column(length = 500)
	private String imagen; // URL opcional, puede ser null

	// Borrado lógico: false = descontinuado (no sale en el catálogo).
	// Con ddl-auto=validate el esquema lo crea Flyway (db/migration), no Hibernate.
	@Column(nullable = false)
	private boolean activo = true;

	public Producto() {
	}

	public Producto(String nombre, Double precio, Integer stock, String categoria, String imagen) {
		this.nombre = nombre;
		this.precio = precio;
		this.stock = stock;
		this.categoria = categoria;
		this.imagen = imagen;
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

	public Double getPrecio() {
		return precio;
	}

	public void setPrecio(Double precio) {
		this.precio = precio;
	}

	public Integer getStock() {
		return stock;
	}

	public void setStock(Integer stock) {
		this.stock = stock;
	}

	public String getCategoria() {
		return categoria;
	}

	public void setCategoria(String categoria) {
		this.categoria = categoria;
	}

	public String getImagen() {
		return imagen;
	}

	public void setImagen(String imagen) {
		this.imagen = imagen;
	}

	public boolean isActivo() {
		return activo;
	}

	public void setActivo(boolean activo) {
		this.activo = activo;
	}
}
