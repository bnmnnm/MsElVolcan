package cl.duoc.mensajeria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Cuerpo de POST /api/contactos/{id}/responder  ->  { "respuesta": "..." }
public record RespuestaRequest(
        @NotBlank(message = "La respuesta no puede estar vacía")
        @Size(max = 2000, message = "La respuesta no puede pasar de 2000 caracteres")
        String respuesta) {
}
