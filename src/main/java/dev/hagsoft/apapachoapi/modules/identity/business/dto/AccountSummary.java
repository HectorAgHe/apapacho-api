package dev.hagsoft.apapachoapi.modules.identity.business.dto;

import java.util.UUID;

/** Lo mínimo que otros módulos necesitan saber de una cuenta. No incluye el correo a propósito. */
public record AccountSummary(UUID id, String name) {
}
