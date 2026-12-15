package cl.tienda.resenas.dto;

import jakarta.validation.constraints.*;

// Lo que envía React. El autor NO viene aquí: se saca del token (cabeceras X-Usuario-* del Gateway).
public record ResenaRequest(
        @NotNull(message = "El producto es obligatorio")
        Long productoId,

        @NotNull(message = "Las estrellas son obligatorias")
        @Min(value = 1, message = "Las estrellas van de 1 a 5")
        @Max(value = 5, message = "Las estrellas van de 1 a 5")
        Integer estrellas,

        @NotBlank(message = "Escribe un comentario")
        @Size(max = 500, message = "El comentario puede tener hasta 500 caracteres")
        String comentario
) {
}
