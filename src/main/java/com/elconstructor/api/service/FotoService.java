package com.elconstructor.api.service;

import com.elconstructor.api.entity.Usuario;
import com.elconstructor.api.exception.RecursoNoEncontradoException;
import com.elconstructor.api.exception.SolicitudInvalidaException;
import com.elconstructor.api.repository.UsuarioRepository;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

// Guarda la foto de perfil: valida tipo (JPG/PNG/WEBP) y tamaño (máx. 2 MB),
// convierte a JPG y la deja en uploads/img/usuarios/{id}.jpg, servida como
// /api/img/usuarios/** (ver config/UploadConfig). Guarda la URL en el usuario.
@Service
public class FotoService {

	private static final long MAX_BYTES = 2 * 1024 * 1024; // 2 MB
	private static final Set<String> TIPOS = Set.of("image/jpeg", "image/png", "image/webp");

	private final UsuarioRepository usuarios;
	private final String baseUrl; // http://IP_LAPTOP:8080/api/img

	public FotoService(UsuarioRepository usuarios, @Value("${app.img.base-url}") String baseUrl) {
		this.usuarios = usuarios;
		this.baseUrl = baseUrl;
	}

	public String guardarFoto(Long usuarioId, MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new SolicitudInvalidaException("Debes enviar un archivo en el campo file");
		}
		if (file.getSize() > MAX_BYTES) {
			throw new SolicitudInvalidaException("La imagen no debe superar 2 MB");
		}
		String tipo = file.getContentType();
		if (tipo == null || !TIPOS.contains(tipo.toLowerCase())) {
			throw new SolicitudInvalidaException("Formato inválido: usa JPG, PNG o WEBP");
		}
		BufferedImage imagen;
		try {
			imagen = ImageIO.read(file.getInputStream());
		} catch (IOException e) {
			throw new SolicitudInvalidaException("No se pudo leer la imagen");
		}
		if (imagen == null) {
			throw new SolicitudInvalidaException("Archivo inválido: usa JPG, PNG o WEBP");
		}
		try {
			Path carpeta = Path.of("uploads", "img", "usuarios");
			Files.createDirectories(carpeta);
			ImageIO.write(imagen, "jpg", carpeta.resolve(usuarioId + ".jpg").toFile());
		} catch (IOException e) {
			throw new SolicitudInvalidaException("No se pudo guardar la imagen");
		}
		Usuario usuario = usuarios.findById(usuarioId)
				.orElseThrow(() -> new RecursoNoEncontradoException("Usuario no existe"));
		String url = baseUrl + "/usuarios/" + usuarioId + ".jpg";
		usuario.setFoto(url);
		usuarios.save(usuario);
		return url;
	}
}
