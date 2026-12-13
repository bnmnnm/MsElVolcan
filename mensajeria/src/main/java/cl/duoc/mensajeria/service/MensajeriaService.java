package cl.duoc.mensajeria.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.mensajeria.model.Mensajeria;
import cl.duoc.mensajeria.repository.MensajeriaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class MensajeriaService {

    private static final Set<String> ESTADOS_VALIDOS = Set.of("PENDIENTE", "RESPONDIDO");

    private final MensajeriaRepository repository;

    public MensajeriaService(MensajeriaRepository repository) {
        this.repository = repository;
    }

    public Mensajeria guardar(Mensajeria contacto) {
        contacto.setId(null);
        contacto.setEstado("PENDIENTE");
        if (contacto.getMotivo() == null || contacto.getMotivo().isBlank()) {
            contacto.setMotivo("CONSULTA_GENERAL");
        }
        // El cliente no puede mandar una respuesta "ya hecha"
        contacto.setRespuesta(null);
        contacto.setFechaRespuesta(null);
        return repository.save(contacto);
    }

    public List<Mensajeria> listar() {
        return repository.findAll();
    }

    // Mensajes de un cliente, del más nuevo al más antiguo
    public List<Mensajeria> listarPorCorreo(String correo) {
        return repository.findByCorreoIgnoreCaseOrderByFechaCreacionDesc(correo.trim());
    }

    // Cambia el estado del mensaje (por ejemplo, de PENDIENTE a RESPONDIDO).
    public Mensajeria cambiarEstado(Long id, String estado) {
        if (!ESTADOS_VALIDOS.contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado no válido");
        }
        Mensajeria contacto = buscar(id);
        contacto.setEstado(estado);
        return repository.save(contacto);
    }

    // El administrador responde: se guarda la respuesta y el mensaje pasa a RESPONDIDO.
    public Mensajeria responder(Long id, String respuesta) {
        Mensajeria contacto = buscar(id);
        contacto.setRespuesta(respuesta.trim());
        contacto.setFechaRespuesta(LocalDateTime.now());
        contacto.setEstado("RESPONDIDO");
        return repository.save(contacto);
    }

    private Mensajeria buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mensaje no encontrado"));
    }
}
