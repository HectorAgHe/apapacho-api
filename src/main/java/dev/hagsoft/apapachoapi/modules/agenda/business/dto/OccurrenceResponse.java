package dev.hagsoft.apapachoapi.modules.agenda.business.dto;

import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaItemType;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/** Una actividad en un día concreto. completedAt es null si todavía no se cumple. */
public record OccurrenceResponse(
        UUID agendaItemId,
        AgendaItemType type,
        String title,
        LocalDateTime startsAt,
        boolean recurring,
        Integer reminderMinutesBefore,
        Instant completedAt
) {
}
