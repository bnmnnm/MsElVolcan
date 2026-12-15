-- Direcciones de entrega guardadas por cada cliente.
CREATE TABLE direccion (
    id BIGINT NOT NULL AUTO_INCREMENT,
    usuario_id BIGINT NOT NULL,                 -- Dueño de la dirección.
    etiqueta VARCHAR(40) NOT NULL,              -- Ej: Casa, Trabajo.
    direccion VARCHAR(200) NOT NULL,            -- Ej: Av. Grecia 2450, Ñuñoa.
    principal BOOLEAN NOT NULL DEFAULT FALSE,   -- La dirección que se sugiere primero al comprar.
    PRIMARY KEY (id),
    KEY idx_direccion_usuario (usuario_id),
    CONSTRAINT fk_direccion_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE
);
