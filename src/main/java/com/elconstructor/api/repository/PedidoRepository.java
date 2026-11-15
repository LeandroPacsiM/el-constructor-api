package com.elconstructor.api.repository;

import com.elconstructor.api.entity.Pedido;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

	List<Pedido> findByUsuarioIdOrderByFechaDesc(Long usuarioId);

	List<Pedido> findAllByOrderByFechaDesc();

	List<Pedido> findByCanalOrderByFechaDesc(String canal);

	Optional<Pedido> findByCodigoRecojo(String codigo);

	boolean existsByCodigoRecojo(String codigo);
}
