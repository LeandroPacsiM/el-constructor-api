package com.elconstructor.api.repository;

import com.elconstructor.api.entity.Pedido;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

	List<Pedido> findByUsuarioIdOrderByFechaDesc(Long usuarioId);

	List<Pedido> findAllByOrderByFechaDesc();
}
