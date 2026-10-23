-- V1: infraestructura de sincronización para clientes offline.
--
-- sync_seq es un contador global. Cada vez que se inserta o modifica una fila de una tabla
-- sincronizable, recibe el siguiente número en su columna sync_version.
-- La tablet pide "dame todo lo que tenga sync_version mayor a mi cursor" (GET /sync/pull).

CREATE SEQUENCE sync_seq AS bigint START WITH 1 INCREMENT BY 1;

-- Función que usan los triggers de las tablas sincronizables.
-- Cada tabla nueva la conecta con:
--   CREATE TRIGGER trg_<tabla>_sync_version
--       BEFORE INSERT OR UPDATE ON <tabla>
--       FOR EACH ROW EXECUTE FUNCTION assign_sync_version();
CREATE FUNCTION assign_sync_version() RETURNS trigger
    LANGUAGE plpgsql
AS
$$
BEGIN
    NEW.sync_version := nextval('sync_seq');
    RETURN NEW;
END;
$$;
