package cl.tienda.usuarios.dto;

// Respuesta del login: los datos del usuario + el token JWT que React manda en cada petición.
public record LoginRespuesta(Long id, String nombre, String correo, String rol, String token) {
}
