package com.elconstructor.api.repository;

import com.elconstructor.api.entity.Producto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Filtros del catálogo: q = contiene en el nombre (sin importar mayúsculas),
// categoria = coincidencia exacta (sin importar mayúsculas).
public interface ProductoRepository extends JpaRepository<Producto, Long> {

	// Para el seed idempotente: no duplicar los 8 productos base.
	Optional<Producto> findFirstByNombre(String nombre);

	List<Producto> findByNombreContainingIgnoreCase(String nombre);

	List<Producto> findByCategoriaIgnoreCase(String categoria);

	List<Producto> findByNombreContainingIgnoreCaseAndCategoriaIgnoreCase(String nombre, String categoria);
}
