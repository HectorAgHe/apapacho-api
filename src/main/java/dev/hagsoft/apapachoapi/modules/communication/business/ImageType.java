package dev.hagsoft.apapachoapi.modules.communication.business;

import java.util.Arrays;
import java.util.Optional;

/**
 * Tipos de imagen aceptados. Se reconocen por sus primeros bytes, no por el nombre ni por lo que diga el
 * cliente: cualquiera puede renombrar un archivo a "foto.jpg".
 */
enum ImageType {

    JPEG(".jpg", "image/jpeg", 0xFF, 0xD8, 0xFF),
    PNG(".png", "image/png", 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);

    private final String extension;
    private final String contentType;
    private final int[] signature;

    ImageType(String extension, String contentType, int... signature) {
        this.extension = extension;
        this.contentType = contentType;
        this.signature = signature;
    }

    String extension() {
        return extension;
    }

    String contentType() {
        return contentType;
    }

    static Optional<ImageType> detect(byte[] content) {
        return Arrays.stream(values()).filter(type -> type.matches(content)).findFirst();
    }

    static ImageType fromKey(String key) {
        return key.endsWith(PNG.extension) ? PNG : JPEG;
    }

    private boolean matches(byte[] content) {
        if (content.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((content[i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
