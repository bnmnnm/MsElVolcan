package cl.tienda.usuarios.service;

import cl.tienda.usuarios.config.JwtService;
import cl.tienda.usuarios.dto.LoginRequest;
import cl.tienda.usuarios.dto.LoginRespuesta;
import cl.tienda.usuarios.dto.RegistroRequest;
import cl.tienda.usuarios.dto.UsuarioRespuesta;
import cl.tienda.usuarios.model.Usuario;
import cl.tienda.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Pruebas unitarias del servicio (sin base de datos: el repositorio es un mock).
class UsuarioServiceTest {

    private UsuarioRepository repository;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwt = new JwtService("clave-de-prueba-para-los-tests-1234567890", 1);
    private UsuarioService service;

    @BeforeEach
    void preparar() {
        repository = mock(UsuarioRepository.class);
        service = new UsuarioService(repository, encoder, jwt);
        when(repository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(7L);
            return u;
        });
    }

    @Test
    void registrarCifraLaContraseñaYAsignaRolCliente() {
        UsuarioRespuesta r = service.registrar(new RegistroRequest("Ana", " Ana@Correo.cl ", "secreta"));

        assertEquals(7L, r.id());
        assertEquals("ana@correo.cl", r.correo());
        assertEquals("CLIENTE", r.rol());
        verify(repository).save(argThat(u -> !u.getPassword().equals("secreta")
                && encoder.matches("secreta", u.getPassword())));
    }

    @Test
    void registrarConCorreoRepetidoDevuelve409() {
        when(repository.existsByCorreoIgnoreCase("ana@correo.cl")).thenReturn(true);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.registrar(new RegistroRequest("Ana", "ana@correo.cl", "secreta")));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
    }

    @Test
    void loginCorrectoDevuelveElUsuarioYUnTokenJwt() {
        when(repository.findByCorreoIgnoreCase("admin@demo.com")).thenReturn(Optional.of(usuario("1234")));

        LoginRespuesta r = service.login(new LoginRequest("admin@demo.com", "1234"));

        assertEquals("ADMIN", r.rol());
        assertEquals(3, r.token().split("\\.").length); // cabecera.contenido.firma
    }

    @Test
    void loginDeCuentaDesactivadaDevuelve403() {
        Usuario u = usuario("1234");
        u.setActivo(false);
        when(repository.findByCorreoIgnoreCase("admin@demo.com")).thenReturn(Optional.of(u));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("admin@demo.com", "1234")));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
    }

    @Test
    void noSePuedeDesactivarAlUltimoAdminActivo() {
        when(repository.findById(1L)).thenReturn(Optional.of(usuario("1234")));
        when(repository.countByRolAndActivoTrue("ADMIN")).thenReturn(1L);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.cambiarActivo(1L, false, 99L));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
    }

    @Test
    void unAdminNoPuedeCambiarSuPropioRol() {
        when(repository.findById(1L)).thenReturn(Optional.of(usuario("1234")));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.cambiarRol(1L, "CLIENTE", 1L));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @Test
    void desactivarUnClienteFunciona() {
        Usuario cliente = usuario("abcd");
        cliente.setId(5L);
        cliente.setRol("CLIENTE");
        when(repository.findById(5L)).thenReturn(Optional.of(cliente));

        UsuarioRespuesta r = service.cambiarActivo(5L, false, 1L);

        assertFalse(r.activo());
    }

    @Test
    void loginConPasswordIncorrectaDevuelve401() {
        when(repository.findByCorreoIgnoreCase("admin@demo.com")).thenReturn(Optional.of(usuario("1234")));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("admin@demo.com", "mala")));
        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatusCode());
    }

    @Test
    void cambiarRolInvalidoDevuelve400() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.cambiarRol(1L, "SUPERUSUARIO", 2L));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    private Usuario usuario(String password) {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Administrador");
        u.setCorreo("admin@demo.com");
        u.setPassword(encoder.encode(password));
        u.setRol("ADMIN");
        return u;
    }
}
