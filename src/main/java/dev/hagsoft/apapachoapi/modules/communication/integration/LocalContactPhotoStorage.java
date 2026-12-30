package dev.hagsoft.apapachoapi.modules.communication.integration;

import dev.hagsoft.apapachoapi.modules.communication.business.ContactPhotoStorage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Optional;

/** Guarda las fotos en una carpeta del servidor (propiedad apapacho.photos.dir). */
@Component
public class LocalContactPhotoStorage implements ContactPhotoStorage {

    private final Path directory;

    public LocalContactPhotoStorage(@Value("${apapacho.photos.dir}") Path directory) {
        this.directory = directory;
    }

    @Override
    public void save(String key, byte[] content) {
        try {
            Files.createDirectories(directory);
            Files.write(directory.resolve(key), content);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Override
    public Optional<byte[]> read(String key) {
        try {
            return Optional.of(Files.readAllBytes(directory.resolve(key)));
        } catch (NoSuchFileException ex) {
            return Optional.empty();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(directory.resolve(key));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
