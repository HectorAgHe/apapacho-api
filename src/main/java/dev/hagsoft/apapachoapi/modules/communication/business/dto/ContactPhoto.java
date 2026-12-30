package dev.hagsoft.apapachoapi.modules.communication.business.dto;

/** Contenido de una foto y su tipo (image/jpeg o image/png). */
public record ContactPhoto(byte[] content, String contentType) {
}
