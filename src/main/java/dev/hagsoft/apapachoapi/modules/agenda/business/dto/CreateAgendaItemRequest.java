package dev.hagsoft.apapachoapi.modules.agenda.business.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaItemType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * El id lo genera quien crea la actividad, para poder reintentar sin duplicarla.
 * startsAt es la hora local del adulto mayor y no lleva zona ("2027-01-05T10:00").
 * El aviso puede anticiparse hasta 7 días (10,080 minutos).
 */
public record CreateAgendaItemRequest(
        @NotNull UUID id,
        @NotNull AgendaItemType type,
        @NotBlank @Size(max = 120) String title,
        @NotNull @JsonFormat(lenient = OptBoolean.FALSE) LocalDateTime startsAt,
        @Size(max = 120) String rrule,
        @Min(1) @Max(10_080) Integer reminderMinutesBefore
) implements AgendaItemData {
}
