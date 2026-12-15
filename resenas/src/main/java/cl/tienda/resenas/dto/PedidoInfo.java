package cl.tienda.resenas.dto;

import java.util.List;

// Solo los campos de un pedido que necesita este servicio (los demás se ignoran).
public record PedidoInfo(Long id, String estado, List<ItemInfo> items) {

    public record ItemInfo(Long productoId) {
    }
}
