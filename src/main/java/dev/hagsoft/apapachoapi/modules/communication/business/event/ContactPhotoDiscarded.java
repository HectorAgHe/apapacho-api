package dev.hagsoft.apapachoapi.modules.communication.business.event;

/** Un contacto dejó de usar esta foto (se reemplazó, se quitó o se eliminó el contacto). */
public record ContactPhotoDiscarded(String photoKey) {
}
