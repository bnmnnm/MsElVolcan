package cl.tienda.usuarios.service;

import cl.tienda.usuarios.config.JwtService;
import cl.tienda.usuarios.dto.LoginRequest;
import cl.tienda.usuarios.dto.LoginRespuesta;
import cl.tienda.usuarios.dto.RegistroRequest;
import cl.tienda.usuarios.dto.UsuarioRespuesta;
import cl.tienda.usuarios.model.Usuario;
import cl.tienda.usuarios.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
public class UsuarioService {

    private static final Set<String> ROLES_VALIDOS = Set.of("ADMIN", "CLIENTE");

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public UsuarioService(UsuarioRepository repository, PasswordEncoder encoder, JwtService jwt) {
        this.repository = repository;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    // Registra un cliente nuevo. El rol siempre es CLIENTE: un usuario no puede registrarse como ADMIN.
    public UsuarioRespuesta registrar(RegistroRequest datos) {
        String correo = datos.correo().trim().toLowerCase();
        if (repository.existsByCorreoIgnoreCase(correo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(datos.nombre().trim());
        usuario.setCorreo(correo);
        usuario.setPassword(encoder.encode(datos.password()));
        usuario.setRol("CLIENTE");
        return UsuarioRespuesta.desde(repository.save(usuario));
    }

    // Comprueba correo y contraseña. Mismo mensaje en ambos casos para no revelar qué correos existen.
    // Si todo está bien devuelve los datos del usuario y su token JWT.
    public LoginRespuesta login(LoginRequest datos) {
        Usuario usuario = repository.findByCorreoIgnoreCase(datos.correo().trim())
                .filter(u -> encoder.matches(datos.password(), u.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        if (!usuario.isActivo()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu cuenta está desactivada. Contacta al administrador");
        }
        return new LoginRespuesta(usuario.getId(), usuario.getNombre(), usuario.getCorreo(), usuario.getRol(), jwt.generar(usuario));
    }

    public List<UsuarioRespuesta> listar() {
        return repository.findAll().stream().map(UsuarioRespuesta::desde).toList();
    }

    public UsuarioRespuesta obtener(Long id) {
        return UsuarioRespuesta.desde(buscar(id));
    }

    // El administrador puede cambiar el rol de un usuario (no el suyo, y siempre debe quedar un admin activo).
    public UsuarioRespuesta cambiarRol(Long id, String rol, Long solicitanteId) {
        if (rol == null || !ROLES_VALIDOS.contains(rol)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol no válido");
        }
        Usuario usuario = buscar(id);
        validarNoEsUnoMismo(id, solicitanteId, "cambiar tu propio rol");
        if (!"ADMIN".equals(rol)) {
            validarQuedaOtroAdmin(usuario);
        }
        usuario.setRol(rol);
        return UsuarioRespuesta.desde(repository.save(usuario));
    }

    // Activa o desactiva una cuenta (una cuenta desactivada no puede iniciar sesión).
    public UsuarioRespuesta cambiarActivo(Long id, boolean activo, Long solicitanteId) {
        Usuario usuario = buscar(id);
        if (!activo) {
            validarNoEsUnoMismo(id, solicitanteId, "desactivar tu propia cuenta");
            validarQuedaOtroAdmin(usuario);
        }
        usuario.setActivo(activo);
        return UsuarioRespuesta.desde(repository.save(usuario));
    }

    public void eliminar(Long id, Long solicitanteId) {
        Usuario usuario = buscar(id);
        validarNoEsUnoMismo(id, solicitanteId, "eliminar tu propia cuenta");
        validarQuedaOtroAdmin(usuario);
        repository.delete(usuario);
    }

    private void validarNoEsUnoMismo(Long id, Long solicitanteId, String accion) {
        if (id.equals(solicitanteId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes " + accion);
        }
    }

    // Si el usuario es un admin activo, tiene que existir otro admin activo para poder quitarlo.
    private void validarQuedaOtroAdmin(Usuario usuario) {
        if ("ADMIN".equals(usuario.getRol()) && usuario.isActivo()
                && repository.countByRolAndActivoTrue("ADMIN") <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Debe quedar al menos un administrador activo");
        }
    }

    private Usuario buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }
}
