package dev.hagsoft.apapachoapi.modules.agenda.business;

import dev.hagsoft.apapachoapi.modules.agenda.business.dto.CompleteOccurrenceRequest;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.CompletionResponse;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.OccurrenceResponse;
import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaCompletion;
import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaCompletionRepository;
import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaItem;
import dev.hagsoft.apapachoapi.modules.agenda.data.AgendaItemRepository;
import dev.hagsoft.apapachoapi.modules.carecircle.business.CareAccessService;
import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** La agenda día por día: qué toca en un rango de fechas y qué ya se cumplió. */
@Service
@RequiredArgsConstructor
public class AgendaService {

    static final int MAX_RANGE_DAYS = 92;

    private final AgendaItemRepository itemRepository;
    private final AgendaCompletionRepository completionRepository;
    private final AgendaItemService items;
    private final CareAccessService access;
    private final Clock clock;

    /**
     * Las repeticiones no están guardadas: se calculan aquí para los días pedidos. Por eso el rango
     * tiene un máximo.
     */
    @Transactional(readOnly = true)
    public List<OccurrenceResponse> findBetween(UUID recipientId, UUID accountId, LocalDate from, LocalDate to) {
        access.requireMember(recipientId, accountId);
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= MAX_RANGE_DAYS) {
            throw new ApiException(ErrorCode.INVALID_DATE_RANGE,
                    "El rango debe ir de from a to y abarcar máximo " + MAX_RANGE_DAYS + " días.");
        }

        List<AgendaItem> candidates = itemRepository.findByRecipientIdAndDeletedAtIsNullAndStartsAtBefore(
                recipientId, to.plusDays(1).atStartOfDay());
        Map<OccurrenceKey, AgendaCompletion> completions = completionRepository
                .findByAgendaItemIdInAndOccurrenceBetween(
                        candidates.stream().map(AgendaItem::getId).toList(), from, to).stream()
                .collect(Collectors.toMap(
                        completion -> new OccurrenceKey(completion.getAgendaItemId(), completion.getOccurrence()),
                        Function.identity()));

        return candidates.stream()
                .flatMap(item -> daysOf(item, from, to).map(day -> AgendaMapper.toOccurrence(
                        item, day, completions.get(new OccurrenceKey(item.getId(), day)))))
                .sorted(Comparator.comparing(OccurrenceResponse::startsAt).thenComparing(OccurrenceResponse::title))
                .toList();
    }

    /** Cualquier miembro puede confirmar. Si ese día ya estaba cumplido, devuelve la confirmación existente. */
    @Transactional
    public CompletionResponse complete(UUID recipientId, UUID itemId, UUID accountId,
                                       CompleteOccurrenceRequest request) {
        access.requireMember(recipientId, accountId);
        AgendaItem item = items.requireItem(recipientId, itemId);
        if (!occursOn(item).test(request.occurrence())) {
            throw new ApiException(ErrorCode.NOT_AN_OCCURRENCE, "Esa actividad no toca ese día.");
        }
        return completionRepository.findByAgendaItemIdAndOccurrence(itemId, request.occurrence())
                .map(AgendaMapper::toResponse)
                .orElseGet(() -> save(itemId, request));
    }

    private CompletionResponse save(UUID itemId, CompleteOccurrenceRequest request) {
        if (completionRepository.existsById(request.id())) {
            throw new ApiException(ErrorCode.ID_CONFLICT, "Ese id ya se usó. Genera uno nuevo.");
        }
        return AgendaMapper.toResponse(completionRepository.save(new AgendaCompletion(
                request.id(), itemId, request.occurrence(), completedAt(request.completedAt()))));
    }

    /** Si el reloj de la tablet está adelantado, no guardamos una fecha futura. */
    private Instant completedAt(Instant reported) {
        Instant now = Instant.now(clock);
        Instant completedAt = reported == null || reported.isAfter(now) ? now : reported;
        return completedAt.truncatedTo(ChronoUnit.SECONDS);
    }

    private static Stream<LocalDate> daysOf(AgendaItem item, LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1)).filter(occursOn(item));
    }

    private static Predicate<LocalDate> occursOn(AgendaItem item) {
        if (item.getRrule() == null) {
            return item.getStartsAt().toLocalDate()::equals;
        }
        return RecurrenceRule.parse(item.getRrule(), item.getStartsAt())::occursOn;
    }

    private record OccurrenceKey(UUID agendaItemId, LocalDate day) {
    }
}
