package dev.hagsoft.apapachoapi.modules.agenda.business.dto;

import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaItemType;

import java.time.LocalDateTime;
import java.util.UUID;

public record AgendaItemResponse(
        UUID id,
        AgendaItemType type,
        String title,
        LocalDateTime startsAt,
        String rrule,
        Integer reminderMinutesBefore
) {
}
