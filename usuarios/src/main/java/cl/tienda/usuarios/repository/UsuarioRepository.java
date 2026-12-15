package cl.tienda.usuarios.repository;

import cl.tienda.usuarios.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    // Para no dejar la tienda sin ningún administrador activo.
    long countByRolAndActivoTrue(String rol);
}
