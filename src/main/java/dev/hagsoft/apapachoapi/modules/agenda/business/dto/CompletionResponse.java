package dev.hagsoft.apapachoapi.modules.agenda.business.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record CompletionResponse(UUID id, UUID agendaItemId, LocalDate occurrence, Instant completedAt) {
}
