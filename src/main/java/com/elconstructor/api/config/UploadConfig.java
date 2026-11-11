package com.elconstructor.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Sirve las fotos de perfil subidas en caliente. Se guardan FUERA del jar
// (carpeta uploads/, que sí se puede escribir en ejecución) pero con la misma
// URL pública que las fotos de productos: /api/img/usuarios/{id}.jpg
// (la URL lleva el context-path /api igual que el resto).
@Configuration
public class UploadConfig implements WebMvcConfigurer {

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler("/img/usuarios/**")
				.addResourceLocations("file:uploads/img/usuarios/");
	}
}
