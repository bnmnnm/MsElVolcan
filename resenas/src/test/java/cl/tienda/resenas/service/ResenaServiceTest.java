package cl.tienda.resenas.service;

import cl.tienda.resenas.client.PedidoClient;
import cl.tienda.resenas.dto.PedidoInfo;
import cl.tienda.resenas.dto.ResenaRequest;
import cl.tienda.resenas.model.Resena;
import cl.tienda.resenas.repository.ResenaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ResenaServiceTest {

    private ResenaRepository repository;
    private PedidoClient pedidos;
    private ResenaService service;

    @BeforeEach
    void preparar() {
        repository = mock(ResenaRepository.class);
        pedidos = mock(PedidoClient.class);
        service = new ResenaService(repository, pedidos);
        when(repository.save(any(Resena.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private PedidoInfo pedido(String estado, Long... productos) {
        return new PedidoInfo(1L, estado, java.util.Arrays.stream(productos).map(PedidoInfo.ItemInfo::new).toList());
    }

    @Test
    void quienComproPuedeDejarResena() {
        when(pedidos.pedidosDe(5L)).thenReturn(List.of(pedido("ENTREGADO", 2L, 3L)));

        Resena r = service.crear(new ResenaRequest(2L, 5, " Muy bueno "), 5L, "Ana");

        assertEquals("Muy bueno", r.getComentario());
        assertEquals("Ana", r.getUsuarioNombre());
        assertEquals(5L, r.getUsuarioId());
    }

    @Test
    void quienNoComproRecibe403() {
        when(pedidos.pedidosDe(5L)).thenReturn(List.of(pedido("PAGADO", 9L)));

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.crear(new ResenaRequest(2L, 4, "ok"), 5L, "Ana"));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
    }

    @Test
    void unPedidoCanceladoNoCuentaComoCompra() {
        when(pedidos.pedidosDe(5L)).thenReturn(List.of(pedido("CANCELADO", 2L)));

        assertFalse(service.haComprado(5L, 2L));
    }

    @Test
    void noSePuedeReseñarDosVeces() {
        when(pedidos.pedidosDe(5L)).thenReturn(List.of(pedido("PAGADO", 2L)));
        when(repository.existsByProductoIdAndUsuarioId(2L, 5L)).thenReturn(true);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.crear(new ResenaRequest(2L, 4, "otra"), 5L, "Ana"));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
    }

    @Test
    void elPromedioSeRedondeaAUnDecimal() {
        Resena a = new Resena(); a.setEstrellas(5);
        Resena b = new Resena(); b.setEstrellas(4);
        Resena c = new Resena(); c.setEstrellas(4);
        when(repository.findByProductoIdOrderByFechaCreacionDesc(2L)).thenReturn(List.of(a, b, c));

        var r = service.deProducto(2L);

        assertEquals(4.3, r.promedio());
        assertEquals(3, r.total());
    }

    @Test
    void soloElAutorOUnAdminPuedeBorrar() {
        Resena r = new Resena();
        r.setUsuarioId(5L);
        when(repository.findById(1L)).thenReturn(Optional.of(r));

        assertThrows(ResponseStatusException.class, () -> service.eliminar(1L, 6L, false));
        service.eliminar(1L, 6L, true);
        service.eliminar(1L, 5L, false);
        verify(repository, times(2)).delete(r);
    }
}
