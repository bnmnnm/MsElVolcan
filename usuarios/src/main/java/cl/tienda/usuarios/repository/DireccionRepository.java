package cl.tienda.usuarios.repository;

import cl.tienda.usuarios.model.Direccion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DireccionRepository extends JpaRepository<Direccion, Long> {

    List<Direccion> findByUsuarioIdOrderByPrincipalDescIdAsc(Long usuarioId);

    long countByUsuarioId(Long usuarioId);
}
