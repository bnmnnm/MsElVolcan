package cl.tienda.resenas.controller;

import cl.tienda.resenas.dto.ResenaRequest;
import cl.tienda.resenas.dto.ResenasDeProducto;
import cl.tienda.resenas.dto.ResumenProducto;
import cl.tienda.resenas.model.Resena;
import cl.tienda.resenas.service.ResenaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

// Quién hace la petición lo sabe el Gateway (verifica el token JWT) y lo manda en las cabeceras X-Usuario-*.
@Tag(name = "Reseñas", description = "Opiniones de los clientes sobre los productos que compraron")
@RestController
@RequestMapping("/api/resenas")
@CrossOrigin(origins = "http://localhost:5173")
public class ResenaController {

    private final ResenaService service;

    public ResenaController(ResenaService service) {
        this.service = service;
    }

    @Operation(summary = "Reseñas de un producto", description = "Promedio de estrellas, cantidad y lista (la más nueva primero). Es público.")
    @GetMapping("/producto/{productoId}")
    public ResenasDeProducto deProducto(@PathVariable("productoId") Long productoId) {
        return service.deProducto(productoId);
    }

    @Operation(summary = "Promedios de todos los productos", description = "Una fila por producto con reseñas: {productoId, promedio, total}. Se usa en el catálogo.")
    @GetMapping("/resumen")
    public List<ResumenProducto> resumenes() {
        return service.resumenes();
    }

    @Operation(summary = "¿Puedo opinar?", description = "Dice si el usuario con sesión compró este producto (pedido no cancelado).")
    @GetMapping("/puede-opinar/{productoId}")
    public Map<String, Boolean> puedeOpinar(@PathVariable("productoId") Long productoId,
                                            @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId) {
        return Map.of("puede", usuarioId != null && service.haComprado(usuarioId, productoId));
    }

    @Operation(summary = "Dejar una reseña", description = "Requiere sesión. 403 si no compraste el producto, 409 si ya lo reseñaste, 400 si faltan datos.")
    @PostMapping
    public ResponseEntity<Resena> crear(@Valid @RequestBody ResenaRequest datos,
                                        @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
                                        @RequestHeader(value = "X-Usuario-Nombre", required = false) String nombre) {
        if (usuarioId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String autor = nombre == null ? "Cliente" : URLDecoder.decode(nombre, StandardCharsets.UTF_8);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(datos, usuarioId, autor));
    }

    @Operation(summary = "Borrar una reseña", description = "La puede borrar su autor o un administrador.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id,
                                         @RequestHeader(value = "X-Usuario-Id", required = false) Long usuarioId,
                                         @RequestHeader(value = "X-Usuario-Rol", required = false) String rol) {
        service.eliminar(id, usuarioId, "ADMIN".equals(rol));
        return ResponseEntity.noContent().build();
    }
}
