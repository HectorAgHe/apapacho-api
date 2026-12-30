package dev.hagsoft.apapachoapi.modules.alerts.data;

/** Qué dice el aviso. */
public enum DeliveryType {
    /** "Necesita ayuda". */
    SOS,
    /** "Apagó la alerta desde su dispositivo". Tranquiliza a quienes ya habían recibido el SOS. */
    CANCELLATION
}
