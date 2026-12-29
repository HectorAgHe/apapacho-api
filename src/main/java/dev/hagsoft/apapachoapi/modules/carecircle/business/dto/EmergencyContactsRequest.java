package dev.hagsoft.apapachoapi.modules.carecircle.business.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Lista completa de contactos de emergencia; la posición en la lista es el orden de escalamiento.
 * Quien no aparezca deja de serlo.
 */
public record EmergencyContactsRequest(@NotEmpty List<@NotNull UUID> memberIds) {
}
