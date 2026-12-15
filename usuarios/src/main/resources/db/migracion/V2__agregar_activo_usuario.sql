-- Permite desactivar cuentas sin borrarlas (un usuario desactivado no puede iniciar sesión).
ALTER TABLE usuario ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE;
