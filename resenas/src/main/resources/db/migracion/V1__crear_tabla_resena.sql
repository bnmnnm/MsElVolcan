-- Reseñas de productos: una por usuario y producto.
CREATE TABLE resena (
    id BIGINT NOT NULL AUTO_INCREMENT,
    producto_id BIGINT NOT NULL,                -- Producto reseñado (microservicio de productos).
    usuario_id BIGINT NOT NULL,                 -- Autor (viene del token JWT, no del cuerpo).
    usuario_nombre VARCHAR(100) NOT NULL,       -- Nombre del autor, para mostrarlo sin consultar a usuarios.
    estrellas INT NOT NULL,                     -- 1 a 5.
    comentario VARCHAR(500) NOT NULL,
    fecha_creacion DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_resena_producto_usuario (producto_id, usuario_id),
    KEY idx_resena_producto (producto_id)
);
