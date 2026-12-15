package cl.tienda.usuarios.model;

import jakarta.persistence.*;
import lombok.Data;

// Dirección de entrega guardada por un cliente.
@Data
@Entity
@Table(name = "direccion")
public class Direccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 40)
    private String etiqueta;

    @Column(nullable = false, length = 200)
    private String direccion;

    @Column(nullable = false)
    private boolean principal;
}
