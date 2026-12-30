package dev.hagsoft.apapachoapi.modules.alerts.data;

/** Avanza en un solo sentido: ACTIVE, luego ACKNOWLEDGED, y termina en RESOLVED o CANCELLED. */
public enum AlertStatus {
    /** Nadie ha respondido. Es el único estado que escala. */
    ACTIVE,
    /** Al menos un familiar dijo "yo atiendo". */
    ACKNOWLEDGED,
    /** La familia confirmó que ya pasó. */
    RESOLVED,
    /** El adulto mayor la apagó desde su dispositivo: fue un error o ya está bien. */
    CANCELLED
}
