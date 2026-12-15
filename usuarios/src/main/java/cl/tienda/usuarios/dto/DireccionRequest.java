package cl.tienda.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DireccionRequest(
        @NotBlank(message = "La etiqueta es obligatoria (ej: Casa)")
        @Size(max = 40, message = "La etiqueta puede tener hasta 40 caracteres")
        String etiqueta,

        @NotBlank(message = "La dirección es obligatoria")
        @Size(min = 5, max = 200, message = "La dirección debe tener entre 5 y 200 caracteres")
        String direccion
) {
}
