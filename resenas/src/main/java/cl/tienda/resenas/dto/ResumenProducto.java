package cl.tienda.resenas.dto;

// Promedio de estrellas y cantidad de reseñas de un producto.
public record ResumenProducto(Long productoId, double promedio, long total) {
}
