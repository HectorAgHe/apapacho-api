package dev.hagsoft.apapachoapi.modules.agenda.business.dto;

import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaItemType;

import java.time.LocalDateTime;

/** Campos que comparten las peticiones de crear y editar. */
public interface AgendaItemData {

    AgendaItemType type();

    String title();

    LocalDateTime startsAt();

    String rrule();

    Integer reminderMinutesBefore();
}
