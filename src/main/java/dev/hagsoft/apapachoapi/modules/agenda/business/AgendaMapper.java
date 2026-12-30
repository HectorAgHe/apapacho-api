package dev.hagsoft.apapachoapi.modules.agenda.business;

import dev.hagsoft.apapachoapi.modules.agenda.business.dto.AgendaItemResponse;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.CompletionResponse;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.OccurrenceResponse;
import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaCompletion;
import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaItem;

import java.time.LocalDate;

final class AgendaMapper {

    private AgendaMapper() {
    }

    static AgendaItemResponse toResponse(AgendaItem item) {
        return new AgendaItemResponse(
                item.getId(),
                item.getType(),
                item.getTitle(),
                item.getStartsAt(),
                item.getRrule(),
                item.getReminderMinutesBefore());
    }

    /** completion es null si ese día todavía no se cumple. */
    static OccurrenceResponse toOccurrence(AgendaItem item, LocalDate day, AgendaCompletion completion) {
        return new OccurrenceResponse(
                item.getId(),
                item.getType(),
                item.getTitle(),
                day.atTime(item.getStartsAt().toLocalTime()),
                item.getRrule() != null,
                item.getReminderMinutesBefore(),
                completion == null ? null : completion.getCompletedAt());
    }

    static CompletionResponse toResponse(AgendaCompletion completion) {
        return new CompletionResponse(
                completion.getId(),
                completion.getAgendaItemId(),
                completion.getOccurrence(),
                completion.getCompletedAt());
    }
}
