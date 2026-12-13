package cl.duoc.mensajeria.model;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "contacto")
public class Mensajeria{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 150)
    @Column(name = "nombre_completo", nullable = false, length = 150)
    private String nombreCompleto;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es válido")
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String correo;

    @NotBlank(message = "El mensaje es obligatorio")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensaje;

    // Por qué escribe el cliente. Si el front no lo manda, queda CONSULTA_GENERAL.
    @Pattern(regexp = "CONSULTA_GENERAL|ERROR_ENVIO|PRODUCTO_MAL_ESTADO|PROBLEMA_PAGO|RECLAMO|SUGERENCIA|OTRO",
            message = "El motivo no es válido")
    @Column(name = "motivo", nullable = false, length = 40)
    private String motivo = "CONSULTA_GENERAL";

    // PENDIENTE o RESPONDIDO
    @Column(name = "estado", nullable = false, length= 20)
    private String estado = "PENDIENTE";

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    // Respuesta que escribe el administrador (null mientras no se responda)
    @Column(columnDefinition = "TEXT")
    private String respuesta;

    @Column(name = "fecha_respuesta")
    private LocalDateTime fechaRespuesta;

    @PrePersist
    protected void asignarFechaCreacion() {
        this.fechaCreacion = LocalDateTime.now();
    }
}
