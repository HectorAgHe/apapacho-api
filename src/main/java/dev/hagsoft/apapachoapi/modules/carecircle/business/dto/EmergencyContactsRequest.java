package dev.hagsoft.apapachoapi.modules.carecircle.business.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * Lista completa de contactos de emergencia; la posición en la lista es el orden de escalamiento.
 * Quien no aparezca deja de serlo. Hay un máximo porque cada contacto agrega SMS, que tienen costo, a cada SOS.
 */
public record EmergencyContactsRequest(
        @NotEmpty @Size(max = MAX_CONTACTS) List<@NotNull UUID> memberIds
) {

    static final int MAX_CONTACTS = 5;
}
