package com.elconstructor.api.repository;

import com.elconstructor.api.entity.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Consultas de usuarios. El login busca por documento (correo o DNI).
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	Optional<Usuario> findByDocumento(String documento);

	boolean existsByDocumento(String documento);
}
