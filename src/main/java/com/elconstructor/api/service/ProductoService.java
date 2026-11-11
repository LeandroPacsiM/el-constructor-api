package com.elconstructor.api.service;

import com.elconstructor.api.entity.Producto;
import com.elconstructor.api.exception.RecursoNoEncontradoException;
import com.elconstructor.api.repository.ProductoRepository;
import java.util.List;
import org.springframework.stereotype.Service;

// Catálogo público con los filtros que usa el frontend: q y categoria.
@Service
public class ProductoService {

	private final ProductoRepository productos;

	public ProductoService(ProductoRepository productos) {
		this.productos = productos;
	}

	// Sin params devuelve el catálogo activo. "q" busca dentro del nombre,
	// "categoria" es exacta. Ambos ignoran mayúsculas/minúsculas.
	// Los descontinuados (activo=false) no salen aquí: van por listarTodos.
	public List<Producto> listar(String q, String categoria) {
		return filtrarActivos(buscar(q, categoria));
	}

	// Todo el catálogo para administración (activos e inactivos).
	public List<Producto> listarTodos(String q, String categoria) {
		return buscar(q, categoria);
	}

	private List<Producto> buscar(String q, String categoria) {
		boolean hayQ = q != null && !q.isBlank();
		boolean hayCategoria = categoria != null && !categoria.isBlank();
		if (hayQ && hayCategoria) {
			return productos.findByNombreContainingIgnoreCaseAndCategoriaIgnoreCase(q.trim(), categoria.trim());
		}
		if (hayQ) {
			return productos.findByNombreContainingIgnoreCase(q.trim());
		}
		if (hayCategoria) {
			return productos.findByCategoriaIgnoreCase(categoria.trim());
		}
		return productos.findAll();
	}

	private List<Producto> filtrarActivos(List<Producto> lista) {
		return lista.stream().filter(Producto::isActivo).toList();
	}

	// Un producto por id (lo vean o no en catálogo). Inexistente → 404.
	public Producto obtenerPorId(Long id) {
		return productos.findById(id).orElseThrow(
				() -> new RecursoNoEncontradoException("Producto no existe"));
	}

	// Crea el producto. Imagen vacía → null (la tarjeta muestra el icono).
	public Producto crear(String nombre, Double precio, Integer stock, String categoria, String imagen) {
		String img = (imagen == null || imagen.isBlank()) ? null : imagen.trim();
		return productos.save(new Producto(nombre.trim(), precio, stock, categoria.trim(), img));
	}

	// Reemplaza los datos editables (el estado se maneja aparte).
	public Producto actualizar(Long id, String nombre, Double precio, Integer stock, String categoria,
			String imagen) {
		Producto producto = obtenerPorId(id);
		producto.setNombre(nombre.trim());
		producto.setPrecio(precio);
		producto.setStock(stock);
		producto.setCategoria(categoria.trim());
		producto.setImagen((imagen == null || imagen.isBlank()) ? null : imagen.trim());
		return productos.save(producto);
	}

	// Descontinúa o restaura (borrado lógico). No rompe el historial de pedidos.
	public Producto cambiarEstado(Long id, boolean activo) {
		Producto producto = obtenerPorId(id);
		producto.setActivo(activo);
		return productos.save(producto);
	}
}
