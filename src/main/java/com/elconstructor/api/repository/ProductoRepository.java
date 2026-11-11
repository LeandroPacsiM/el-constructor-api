package com.elconstructor.api.repository;

import com.elconstructor.api.entity.Producto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// Filtros del catálogo: q = contiene en el nombre (sin importar mayúsculas),
// categoria = coincidencia exacta (sin importar mayúsculas).
public interface ProductoRepository extends JpaRepository<Producto, Long> {

	List<Producto> findByNombreContainingIgnoreCase(String nombre);

	List<Producto> findByCategoriaIgnoreCase(String categoria);

	List<Producto> findByNombreContainingIgnoreCaseAndCategoriaIgnoreCase(String nombre, String categoria);
}
