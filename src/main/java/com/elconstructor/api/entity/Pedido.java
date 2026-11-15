package com.elconstructor.api.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Cabecera del pedido. El detalle va en PedidoItem.
// El total lo calcula el backend (nunca se confía en el que mande el cliente).
@Entity
@Table(name = "pedidos")
public class Pedido {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@JsonIgnore // en el JSON se expone como "userId" vía PedidoResponse
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "usuario_id")
	private Usuario usuario; // null en ventas de mostrador (sin cuenta)

	@OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<PedidoItem> items = new ArrayList<>();

	@Column(nullable = false)
	private Double total;

	@Column(nullable = false, length = 20)
	private String estado; // PENDIENTE, etc.

	@Column(nullable = false)
	private LocalDateTime fecha;

	// ONLINE (carrito del cliente) o TIENDA (venta de caja).
	@Column(nullable = false, length = 10)
	private String canal;

	@JsonIgnore // en el JSON se expone como "vendedorId"/"vendedor" vía PedidoResponse
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "vendedor_id")
	private Usuario vendedor; // STAFF/ADMIN que cobró; null en online

	@Column(name = "codigo_recojo", length = 12)
	private String codigoRecojo; // solo pedidos online

	@Column(name = "cliente_nombre", length = 120)
	private String clienteNombre; // opcional, venta de mostrador

	public Long getId() {
		return id;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public List<PedidoItem> getItems() {
		return items;
	}

	public Double getTotal() {
		return total;
	}

	public void setTotal(Double total) {
		this.total = total;
	}

	public String getEstado() {
		return estado;
	}

	public void setEstado(String estado) {
		this.estado = estado;
	}

	public LocalDateTime getFecha() {
		return fecha;
	}

	public void setFecha(LocalDateTime fecha) {
		this.fecha = fecha;
	}

	public String getCanal() {
		return canal;
	}

	public void setCanal(String canal) {
		this.canal = canal;
	}

	public Usuario getVendedor() {
		return vendedor;
	}

	public void setVendedor(Usuario vendedor) {
		this.vendedor = vendedor;
	}

	public String getCodigoRecojo() {
		return codigoRecojo;
	}

	public void setCodigoRecojo(String codigoRecojo) {
		this.codigoRecojo = codigoRecojo;
	}

	public String getClienteNombre() {
		return clienteNombre;
	}

	public void setClienteNombre(String clienteNombre) {
		this.clienteNombre = clienteNombre;
	}
}
