package dev.hagsoft.apapachoapi.shared.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/**
 * Códigos de error estables que recibe el cliente en la propiedad "code" de la respuesta.
 * El cliente Flutter decide qué hacer según este código, nunca según el texto del mensaje.
 *
 * <p>Cada módulo agrega aquí los suyos (ej. RECIPIENT_NOT_FOUND, PAIRING_CODE_EXPIRED).
 * Una vez publicado un código, no se renombra.</p>
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Genéricos
    BAD_REQUEST(HttpStatus.BAD_REQUEST),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    FORBIDDEN(HttpStatus.FORBIDDEN),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED),
    PAYLOAD_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE),
    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),

    // Sincronización / identificadores generados por el cliente
    ID_CONFLICT(HttpStatus.CONFLICT),

    // identity
    ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND),

    // carecircle
    RECIPIENT_NOT_FOUND(HttpStatus.NOT_FOUND),
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND),
    INVALID_TIME_ZONE(HttpStatus.BAD_REQUEST),
    ALREADY_MEMBER(HttpStatus.CONFLICT),
    LAST_ADMIN(HttpStatus.CONFLICT),
    LAST_EMERGENCY_CONTACT(HttpStatus.CONFLICT),

    // communication
    CONTACT_NOT_FOUND(HttpStatus.NOT_FOUND),
    PHOTO_NOT_FOUND(HttpStatus.NOT_FOUND),
    MEET_URL_REQUIRED(HttpStatus.BAD_REQUEST),
    UNSUPPORTED_IMAGE(HttpStatus.UNSUPPORTED_MEDIA_TYPE),

    // agenda
    AGENDA_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND),
    INVALID_RECURRENCE(HttpStatus.BAD_REQUEST),
    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST),
    NOT_AN_OCCURRENCE(HttpStatus.BAD_REQUEST),

    // alerts
    ALERT_NOT_FOUND(HttpStatus.NOT_FOUND),
    ALERT_ALREADY_CLOSED(HttpStatus.CONFLICT);

    private final HttpStatus status;

    /** Código genérico para errores que lanza el propio Spring (404 de ruta, 405, JSON mal formado...). */
    public static ErrorCode fromStatus(HttpStatusCode status) {
        return switch (status.value()) {
            case 401 -> UNAUTHORIZED;
            case 403 -> FORBIDDEN;
            case 404 -> NOT_FOUND;
            case 405 -> METHOD_NOT_ALLOWED;
            case 413 -> PAYLOAD_TOO_LARGE;
            default -> status.is5xxServerError() ? INTERNAL_ERROR : BAD_REQUEST;
        };
    }
}
