package cl.tienda.resenas.dto;

import cl.tienda.resenas.model.Resena;

import java.util.List;

public record ResenasDeProducto(double promedio, long total, List<Resena> resenas) {
}
