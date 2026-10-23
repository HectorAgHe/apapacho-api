package dev.hagsoft.apapachoapi.shared.error;

import lombok.Getter;

/**
 * Excepción que lanzan los servicios cuando una regla de negocio no se cumple.
 *
 * <p>Ejemplo: {@code throw new ApiException(ErrorCode.ID_CONFLICT, "El id ya pertenece a otro registro.");}</p>
 *
 * <p>El mensaje se envía al cliente: no debe contener datos personales ni detalles internos.</p>
 */
@Getter
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;

    public ApiException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
