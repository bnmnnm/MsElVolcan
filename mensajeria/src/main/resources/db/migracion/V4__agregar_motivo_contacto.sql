-- Motivo de la consulta (lista desplegable del formulario de contacto)
ALTER TABLE contacto
    ADD COLUMN motivo VARCHAR(40) NOT NULL DEFAULT 'CONSULTA_GENERAL';
