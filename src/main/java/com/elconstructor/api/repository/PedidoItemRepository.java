package com.elconstructor.api.repository;

import com.elconstructor.api.entity.PedidoItem;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PedidoItemRepository extends JpaRepository<PedidoItem, Long> {

	// Top de vendidos (sin CANCELADO): id, nombre, unidades e ingresos.
	@Query("""
			SELECT i.producto.id, i.producto.nombre,
				SUM(i.cantidad), SUM(i.cantidad * i.precio)
			FROM PedidoItem i JOIN i.pedido p
			WHERE p.estado <> 'CANCELADO'
			GROUP BY i.producto.id, i.producto.nombre
			ORDER BY SUM(i.cantidad) DESC
			""")
	List<Object[]> topProductos(Pageable pageable);
}
