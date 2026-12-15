package cl.tienda.resenas.repository;

import cl.tienda.resenas.model.Resena;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ResenaRepository extends JpaRepository<Resena, Long> {

    List<Resena> findByProductoIdOrderByFechaCreacionDesc(Long productoId);

    boolean existsByProductoIdAndUsuarioId(Long productoId, Long usuarioId);

    // [productoId, promedio, cantidad] por cada producto que tiene reseñas.
    @Query("select r.productoId, avg(r.estrellas), count(r) from Resena r group by r.productoId")
    List<Object[]> resumenPorProducto();
}
