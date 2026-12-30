package dev.hagsoft.apapachoapi.modules.agenda.business.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * occurrence es el día que se cumplió. completedAt es opcional: la tablet lo manda cuando la
 * confirmación se hizo sin internet; si falta, se usa la hora del servidor.
 */
public record CompleteOccurrenceRequest(
        @NotNull UUID id,
        @NotNull LocalDate occurrence,
        Instant completedAt
) {
}
