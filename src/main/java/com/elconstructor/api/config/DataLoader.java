package com.elconstructor.api.config;

import com.elconstructor.api.entity.Producto;
import com.elconstructor.api.entity.Usuario;
import com.elconstructor.api.repository.ProductoRepository;
import com.elconstructor.api.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Datos semilla en cada arranque, DESPUÉS de que Flyway cree el esquema.
// Es idempotente: inserta solo lo que falta, nunca duplica ni pisa datos
// editados (precio/stock se respetan si el producto ya existe).
@Component
public class DataLoader implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

	// Los 8 productos son los EXACTOS de src/data/mockProducts.js del frontend.
	// La foto se sirve desde static/img (ver CREDITS.md en esa carpeta).
	private record SeedProducto(String nombre, double precio, int stock, String categoria, String archivo) {
	}

	private static final List<SeedProducto> PRODUCTOS_BASE = List.of(
			new SeedProducto("Cemento Andino 42.5kg", 28.5, 120, "Cemento", "cemento-andino.jpg"),
			new SeedProducto("Fierro corrugado 1/2\" x 9m", 42.0, 80, "Fierro", "fierro-corrugado.jpg"),
			new SeedProducto("Ladrillo pandereta (millar)", 650.0, 15, "Ladrillos", "ladrillo-pandereta.jpg"),
			new SeedProducto("Pintura látex blanco 1gl", 68.9, 45, "Pintura", "pintura-latex.jpg"),
			new SeedProducto("Tubo PVC 4\" x 3m", 32.5, 60, "Tuberías", "tubo-pvc.jpg"),
			new SeedProducto("Codo PVC 4\" x 90°", 6.5, 200, "Tuberías", "codo-pvc.jpg"),
			new SeedProducto("Martillo mango fibra 16oz", 35.0, 30, "Herramientas", "martillo.jpg"),
			new SeedProducto("Taladro percutor 750W", 289.0, 12, "Herramientas", "taladro.jpg"));

	private final UsuarioRepository usuarios;
	private final ProductoRepository productos;
	private final String imgBaseUrl;

	public DataLoader(UsuarioRepository usuarios, ProductoRepository productos,
			@Value("${app.img.base-url}") String imgBaseUrl) {
		this.usuarios = usuarios;
		this.productos = productos;
		this.imgBaseUrl = imgBaseUrl.endsWith("/") ? imgBaseUrl.substring(0, imgBaseUrl.length() - 1) : imgBaseUrl;
	}

	@Override
	@Transactional
	public void run(String... args) {
		sembrarUsuarios();
		sembrarProductos();
	}

	private void sembrarUsuarios() {
		if (!usuarios.existsByDocumento("cliente@test.com")) {
			usuarios.save(new Usuario("Cliente Demo", "cliente@test.com", "123456", "CLIENTE"));
			log.info("Seed: creado cliente@test.com");
		}
		if (!usuarios.existsByDocumento("admin@test.com")) {
			usuarios.save(new Usuario("Administrador", "admin@test.com", "admin123", "ADMIN"));
			log.info("Seed: creado admin@test.com");
		}
		if (!usuarios.existsByDocumento("staff@test.com")) {
			usuarios.save(new Usuario("Vendedor Mostrador", "staff@test.com", "123456", "STAFF"));
			log.info("Seed: creado staff@test.com");
		}
	}

	private void sembrarProductos() {
		int creados = 0;
		int urlsCorregidas = 0;
		for (SeedProducto seed : PRODUCTOS_BASE) {
			String url = imgBaseUrl + "/" + seed.archivo();
			Optional<Producto> existente = productos.findFirstByNombre(seed.nombre());
			if (existente.isEmpty()) {
				productos.save(new Producto(seed.nombre(), seed.precio(), seed.stock(),
						seed.categoria(), url));
				creados++;
				continue;
			}
			// Si la IP LAN cambió, la foto base queda apuntando a un host viejo.
			// Solo se reescribe si el archivo sigue siendo el de fábrica.
			Producto producto = existente.get();
			if (esFotoBase(producto.getImagen(), seed.archivo()) && !url.equals(producto.getImagen())) {
				producto.setImagen(url);
				urlsCorregidas++;
			}
		}
		if (creados > 0) {
			log.info("Seed: creados {} producto(s)", creados);
		}
		if (urlsCorregidas > 0) {
			log.info("Seed: actualizadas {} URL(s) de foto a {}", urlsCorregidas, imgBaseUrl);
		}
	}

	// true si la imagen guardada es la foto de fábrica de ese producto
	// (mismo nombre de archivo), sin importar el host/puerto viejo.
	private boolean esFotoBase(String imagen, String archivo) {
		if (imagen == null || imagen.isBlank()) {
			return false;
		}
		int slash = imagen.lastIndexOf('/');
		return slash >= 0 && archivo.equals(imagen.substring(slash + 1));
	}
}
