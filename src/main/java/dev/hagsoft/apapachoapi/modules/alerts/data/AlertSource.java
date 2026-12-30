package dev.hagsoft.apapachoapi.modules.alerts.data;

/**
 * Qué activó la alerta.
 *
 * <p>Para agregar otra forma (caída detectada por una pulsera, patrón de clics en un reloj) basta un valor
 * aquí y una migración que lo permita en {@code ck_alert_source}: avisos, rondas y respuestas no dependen
 * de este dato.</p>
 */
public enum AlertSource {
    /** Pulsación larga del botón. */
    BUTTON,
    /** Orden de voz "ayuda". */
    VOICE
}
