package cl.duoc.mensajeria.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.mensajeria.dto.RespuestaRequest;
import cl.duoc.mensajeria.model.Mensajeria;
import cl.duoc.mensajeria.service.MensajeriaService;
import jakarta.validation.Valid;

@Tag(name = "Mensajería", description = "Mensajes del formulario de contacto")
@RestController
@RequestMapping("/api/contactos")
// Igual que los demás microservicios: solo se permite React.
@CrossOrigin(origins = "http://localhost:5173")
public class MensajeriaController {

    private final MensajeriaService service;

    public MensajeriaController(MensajeriaService service) {
        this.service = service;
    }

    // POST: guarda un mensaje de contacto (valida nombre, correo y mensaje).
    @Operation(summary = "Enviar mensaje", description = "Guarda un mensaje del formulario de contacto con estado PENDIENTE. Valida nombre, correo y mensaje.")
    @PostMapping
    public ResponseEntity<Mensajeria> guardar(
            @Valid @RequestBody Mensajeria contacto) {

        Mensajeria guardado = service.guardar(contacto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(guardado);
    }

    // GET /api/contactos              -> todos (administrador)
    // GET /api/contactos?correo=x@y.cl -> solo los de ese cliente ("Mis mensajes")
    @Operation(summary = "Listar mensajes", description = "Sin parámetros devuelve todos los mensajes (administrador). Con ?correo= devuelve solo los mensajes de ese cliente, con sus respuestas.")
    @GetMapping
    public List<Mensajeria> listar(@RequestParam(name = "correo", required = false) String correo) {
        if (correo != null && !correo.isBlank()) {
            return service.listarPorCorreo(correo);
        }
        return service.listar();
    }

    // POST /api/contactos/{id}/responder  body: { "respuesta": "..." }
    @Operation(summary = "Responder mensaje", description = "Guarda la respuesta del administrador y marca el mensaje como RESPONDIDO. El cliente la ve en Mis mensajes.")
    @PostMapping("/{id}/responder")
    public Mensajeria responder(@PathVariable("id") Long id, @Valid @RequestBody RespuestaRequest cuerpo) {
        return service.responder(id, cuerpo.respuesta());
    }

    // PUT: cambia el estado. Ejemplo: /api/contactos/1/estado?estado=RESPONDIDO
    @Operation(summary = "Cambiar estado", description = "Marca un mensaje como PENDIENTE o RESPONDIDO.")
    @PutMapping("/{id}/estado")
    public Mensajeria cambiarEstado(@PathVariable("id") Long id, @RequestParam("estado") String estado) {
        return service.cambiarEstado(id, estado);
    }
}
