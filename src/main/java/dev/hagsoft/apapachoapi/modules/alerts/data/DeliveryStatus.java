package dev.hagsoft.apapachoapi.modules.alerts.data;

public enum DeliveryStatus {
    /** Registrado, todavía sin enviar. Hoy todos se quedan aquí: el envío llega con notifications. */
    PENDING,
    SENT,
    FAILED
}
