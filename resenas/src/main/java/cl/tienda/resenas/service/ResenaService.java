package cl.tienda.resenas.service;

import cl.tienda.resenas.client.PedidoClient;
import cl.tienda.resenas.dto.ResenaRequest;
import cl.tienda.resenas.dto.ResenasDeProducto;
import cl.tienda.resenas.dto.ResumenProducto;
import cl.tienda.resenas.model.Resena;
import cl.tienda.resenas.repository.ResenaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ResenaService {

    private final ResenaRepository repository;
    private final PedidoClient pedidos;

    public ResenaService(ResenaRepository repository, PedidoClient pedidos) {
        this.repository = repository;
        this.pedidos = pedidos;
    }

    public ResenasDeProducto deProducto(Long productoId) {
        List<Resena> lista = repository.findByProductoIdOrderByFechaCreacionDesc(productoId);
        double promedio = lista.stream().mapToInt(Resena::getEstrellas).average().orElse(0);
        return new ResenasDeProducto(redondear(promedio), lista.size(), lista);
    }

    // Promedios de todos los productos (para mostrar estrellas en el catálogo con una sola llamada).
    public List<ResumenProducto> resumenes() {
        return repository.resumenPorProducto().stream()
                .map(fila -> new ResumenProducto(((Number) fila[0]).longValue(), redondear(((Number) fila[1]).doubleValue()), ((Number) fila[2]).longValue()))
                .toList();
    }

    // El cliente solo puede reseñar un producto que compró (en un pedido no cancelado) y una sola vez.
    public Resena crear(ResenaRequest datos, Long usuarioId, String nombre) {
        if (!haComprado(usuarioId, datos.productoId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes opinar sobre productos que compraste");
        }
        if (repository.existsByProductoIdAndUsuarioId(datos.productoId(), usuarioId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya dejaste una reseña para este producto");
        }
        Resena r = new Resena();
        r.setProductoId(datos.productoId());
        r.setUsuarioId(usuarioId);
        r.setUsuarioNombre(nombre);
        r.setEstrellas(datos.estrellas());
        r.setComentario(datos.comentario().trim());
        return repository.save(r);
    }

    // ¿El usuario compró este producto? (para mostrar u ocultar el formulario en React)
    public boolean haComprado(Long usuarioId, Long productoId) {
        return pedidos.pedidosDe(usuarioId).stream()
                .filter(p -> !"CANCELADO".equals(p.estado()))
                .anyMatch(p -> p.items() != null && p.items().stream().anyMatch(i -> productoId.equals(i.productoId())));
    }

    // Borra el autor o un administrador.
    public void eliminar(Long id, Long solicitanteId, boolean esAdmin) {
        Resena r = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reseña no encontrada"));
        if (!esAdmin && !r.getUsuarioId().equals(solicitanteId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes borrar tus propias reseñas");
        }
        repository.delete(r);
    }

    private double redondear(double valor) {
        return Math.round(valor * 10) / 10.0;
    }
}
