package dev.hagsoft.apapachoapi.modules.communication.business;

import java.util.Optional;

/**
 * Dónde se guardan las fotos. Es una interfaz para poder pasar de una carpeta local a un servicio en
 * la nube (S3) sin tocar los servicios.
 */
public interface ContactPhotoStorage {

    void save(String key, byte[] content);

    /** Vacío si el archivo no existe. */
    Optional<byte[]> read(String key);

    void delete(String key);
}
