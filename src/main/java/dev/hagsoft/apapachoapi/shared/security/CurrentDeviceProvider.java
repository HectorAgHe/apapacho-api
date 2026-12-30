package dev.hagsoft.apapachoapi.shared.security;

import java.util.UUID;

/**
 * Responde "¿de quién es el dispositivo que hace esta petición?".
 *
 * <p>La tablet (y a futuro una pulsera o reloj) no inicia sesión como una persona: está vinculada a un adulto
 * mayor. Hoy la vinculación es simulada; cuando exista el token de dispositivo se agrega otra implementación
 * y los módulos no cambian.</p>
 */
public interface CurrentDeviceProvider {

    /**
     * @return id del adulto mayor al que pertenece el dispositivo
     * @throws dev.hagsoft.apapachoapi.shared.error.ApiException con UNAUTHORIZED si no está vinculado
     */
    UUID currentRecipientId();
}
