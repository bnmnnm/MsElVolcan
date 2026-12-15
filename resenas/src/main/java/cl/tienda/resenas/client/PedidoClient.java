package cl.tienda.resenas.client;

import cl.tienda.resenas.dto.PedidoInfo;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Consulta al microservicio de pedidos (comunicación entre microservicios vía Eureka).
@Component
public class PedidoClient {

    private final RestClient restClient;

    public PedidoClient(@LoadBalanced RestClient.Builder builder) {
        this.restClient = builder.baseUrl("http://pedidos").build();
    }

    public List<PedidoInfo> pedidosDe(Long usuarioId) {
        try {
            List<PedidoInfo> pedidos = restClient.get()
                    .uri("/api/pedidos?usuarioId={id}", usuarioId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<PedidoInfo>>() { });
            return pedidos == null ? List.of() : pedidos;
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo verificar tu compra: el microservicio de pedidos no responde");
        }
    }
}
