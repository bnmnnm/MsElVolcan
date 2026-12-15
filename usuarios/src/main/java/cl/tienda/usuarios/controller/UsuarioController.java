package cl.tienda.usuarios.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import cl.tienda.usuarios.dto.LoginRequest;
import cl.tienda.usuarios.dto.LoginRespuesta;
import cl.tienda.usuarios.dto.RegistroRequest;
import cl.tienda.usuarios.dto.UsuarioRespuesta;
import cl.tienda.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Usuarios", description = "Registro, login y administración de usuarios")
@RestController
@RequestMapping("/api/usuarios")
@CrossOrigin(origins = "http://localhost:5173")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    // POST /api/usuarios/registro  -> crea un cliente nuevo.
    @Operation(summary = "Registrar cliente", description = "Crea un usuario con rol CLIENTE. La contraseña se guarda con hash BCrypt. 409 si el correo ya existe.")
    @PostMapping("/registro")
    public ResponseEntity<UsuarioRespuesta> registrar(@Valid @RequestBody RegistroRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrar(datos));
    }

    // POST /api/usuarios/login  -> devuelve id, nombre, correo y rol si los datos son correctos (401 si no).
    @Operation(summary = "Iniciar sesión", description = "Compara la contraseña con el hash guardado. Devuelve id, nombre, correo, rol y el token JWT (nunca la contraseña). 401 si es incorrecta, 403 si la cuenta está desactivada.")
    @PostMapping("/login")
    public LoginRespuesta login(@Valid @RequestBody LoginRequest datos) {
        return service.login(datos);
    }

    // GET /api/usuarios  -> lista para el panel de administrador.
    @Operation(summary = "Listar usuarios", description = "Lista todos los usuarios (para el panel del administrador).")
    @GetMapping
    public List<UsuarioRespuesta> listar() {
        return service.listar();
    }

    @Operation(summary = "Obtener usuario", description = "Devuelve un usuario por su id. 404 si no existe.")
    @GetMapping("/{id}")
    public UsuarioRespuesta obtener(@PathVariable("id") Long id) {
        return service.obtener(id);
    }

    // PUT /api/usuarios/2/rol?rol=ADMIN
    // El Gateway verifica el token y manda el id de quien hace la petición en X-Usuario-Id.
    @Operation(summary = "Cambiar rol", description = "Asigna ADMIN o CLIENTE. 400 si el rol no es válido o es el propio usuario; 409 si es el último admin activo.")
    @PutMapping("/{id}/rol")
    public UsuarioRespuesta cambiarRol(@PathVariable("id") Long id, @RequestParam("rol") String rol,
                                       @RequestHeader(value = "X-Usuario-Id", required = false) Long solicitanteId) {
        return service.cambiarRol(id, rol, solicitanteId);
    }

    // PUT /api/usuarios/2/activo?activo=false
    @Operation(summary = "Activar o desactivar cuenta", description = "Una cuenta desactivada no puede iniciar sesión. No se puede desactivar la propia ni al último admin activo.")
    @PutMapping("/{id}/activo")
    public UsuarioRespuesta cambiarActivo(@PathVariable("id") Long id, @RequestParam("activo") boolean activo,
                                          @RequestHeader(value = "X-Usuario-Id", required = false) Long solicitanteId) {
        return service.cambiarActivo(id, activo, solicitanteId);
    }

    @Operation(summary = "Eliminar usuario", description = "Elimina un usuario por su id (no el propio ni al último admin activo).")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id,
                                         @RequestHeader(value = "X-Usuario-Id", required = false) Long solicitanteId) {
        service.eliminar(id, solicitanteId);
        return ResponseEntity.noContent().build();
    }
}
