package cl.tienda.usuarios.service;

import cl.tienda.usuarios.dto.DireccionRequest;
import cl.tienda.usuarios.model.Direccion;
import cl.tienda.usuarios.repository.DireccionRepository;
import cl.tienda.usuarios.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Direcciones de entrega guardadas por cada cliente (máximo 5).
@Service
public class DireccionService {

    static final int MAXIMO = 5;

    private final DireccionRepository direcciones;
    private final UsuarioRepository usuarios;

    public DireccionService(DireccionRepository direcciones, UsuarioRepository usuarios) {
        this.direcciones = direcciones;
        this.usuarios = usuarios;
    }

    public List<Direccion> listar(Long usuarioId) {
        validarUsuario(usuarioId);
        return direcciones.findByUsuarioIdOrderByPrincipalDescIdAsc(usuarioId);
    }

    // La primera dirección que se guarda queda como principal.
    @Transactional
    public Direccion crear(Long usuarioId, DireccionRequest datos) {
        validarUsuario(usuarioId);
        long cantidad = direcciones.countByUsuarioId(usuarioId);
        if (cantidad >= MAXIMO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo puedes guardar hasta " + MAXIMO + " direcciones");
        }
        Direccion d = new Direccion();
        d.setUsuarioId(usuarioId);
        d.setEtiqueta(datos.etiqueta().trim());
        d.setDireccion(datos.direccion().trim());
        d.setPrincipal(cantidad == 0);
        return direcciones.save(d);
    }

    // Deja una sola dirección principal por usuario.
    @Transactional
    public Direccion marcarPrincipal(Long usuarioId, Long id) {
        Direccion elegida = buscar(usuarioId, id);
        direcciones.findByUsuarioIdOrderByPrincipalDescIdAsc(usuarioId).forEach(d -> {
            d.setPrincipal(d.getId().equals(elegida.getId()));
            direcciones.save(d);
        });
        elegida.setPrincipal(true);
        return elegida;
    }

    // Si se borra la principal, otra pasa a ser la principal.
    @Transactional
    public void eliminar(Long usuarioId, Long id) {
        Direccion d = buscar(usuarioId, id);
        direcciones.delete(d);
        if (d.isPrincipal()) {
            direcciones.findByUsuarioIdOrderByPrincipalDescIdAsc(usuarioId).stream()
                    .filter(otra -> !otra.getId().equals(id))
                    .findFirst()
                    .ifPresent(otra -> {
                        otra.setPrincipal(true);
                        direcciones.save(otra);
                    });
        }
    }

    private Direccion buscar(Long usuarioId, Long id) {
        return direcciones.findById(id)
                .filter(d -> d.getUsuarioId().equals(usuarioId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dirección no encontrada"));
    }

    private void validarUsuario(Long usuarioId) {
        if (!usuarios.existsById(usuarioId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
        }
    }
}
