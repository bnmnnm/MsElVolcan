package cl.tienda.usuarios.controller;

import cl.tienda.usuarios.dto.DireccionRequest;
import cl.tienda.usuarios.model.Direccion;
import cl.tienda.usuarios.service.DireccionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Direcciones", description = "Direcciones de entrega guardadas por cada cliente")
@RestController
@RequestMapping("/api/usuarios/{usuarioId}/direcciones")
@CrossOrigin(origins = "http://localhost:5173")
public class DireccionController {

    private final DireccionService service;

    public DireccionController(DireccionService service) {
        this.service = service;
    }

    @Operation(summary = "Listar direcciones", description = "Las del usuario, con la principal primero.")
    @GetMapping
    public List<Direccion> listar(@PathVariable("usuarioId") Long usuarioId) {
        return service.listar(usuarioId);
    }

    @Operation(summary = "Guardar dirección", description = "Máximo 5 por usuario (409 si ya tiene 5). La primera queda como principal.")
    @PostMapping
    public ResponseEntity<Direccion> crear(@PathVariable("usuarioId") Long usuarioId, @Valid @RequestBody DireccionRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(usuarioId, datos));
    }

    @Operation(summary = "Marcar como principal", description = "Deja esta dirección como la principal y quita la marca a las demás.")
    @PutMapping("/{id}/principal")
    public Direccion marcarPrincipal(@PathVariable("usuarioId") Long usuarioId, @PathVariable("id") Long id) {
        return service.marcarPrincipal(usuarioId, id);
    }

    @Operation(summary = "Eliminar dirección", description = "Si era la principal, otra pasa a serlo.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("usuarioId") Long usuarioId, @PathVariable("id") Long id) {
        service.eliminar(usuarioId, id);
        return ResponseEntity.noContent().build();
    }
}
