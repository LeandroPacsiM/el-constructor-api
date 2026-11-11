package com.elconstructor.api.config;

import com.elconstructor.api.entity.Producto;
import com.elconstructor.api.entity.Usuario;
import com.elconstructor.api.repository.ProductoRepository;
import com.elconstructor.api.repository.UsuarioRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Datos semilla al arrancar (respaldo del script db/init.sql).
// Es idempotente: solo inserta si las tablas están vacías.
@Component
public class DataLoader implements CommandLineRunner {

	private final UsuarioRepository usuarios;
	private final ProductoRepository productos;

	public DataLoader(UsuarioRepository usuarios, ProductoRepository productos) {
		this.usuarios = usuarios;
		this.productos = productos;
	}

	@Override
	@Transactional
	public void run(String... args) {
		if (usuarios.count() == 0) {
			usuarios.saveAll(List.of(
					new Usuario("Cliente Demo", "cliente@test.com", "123456", "CLIENTE"),
					new Usuario("Administrador", "admin@test.com", "admin123", "ADMIN")));
		}
		// Los 8 productos son los EXACTOS de src/data/mockProducts.js del frontend.
		// La foto se sirve desde static/img (ver CREDITS.md en esa carpeta).
		if (productos.count() == 0) {
			String base = "http://192.168.18.228:8080/api/img/";
			productos.saveAll(List.of(
					new Producto("Cemento Andino 42.5kg", 28.5, 120, "Cemento", base + "cemento-andino.jpg"),
					new Producto("Fierro corrugado 1/2\" x 9m", 42.0, 80, "Fierro", base + "fierro-corrugado.jpg"),
					new Producto("Ladrillo pandereta (millar)", 650.0, 15, "Ladrillos", base + "ladrillo-pandereta.jpg"),
					new Producto("Pintura látex blanco 1gl", 68.9, 45, "Pintura", base + "pintura-latex.jpg"),
					new Producto("Tubo PVC 4\" x 3m", 32.5, 60, "Tuberías", base + "tubo-pvc.jpg"),
					new Producto("Codo PVC 4\" x 90°", 6.5, 200, "Tuberías", base + "codo-pvc.jpg"),
					new Producto("Martillo mango fibra 16oz", 35.0, 30, "Herramientas", base + "martillo.jpg"),
					new Producto("Taladro percutor 750W", 289.0, 12, "Herramientas", base + "taladro.jpg")));
		}
	}
}
