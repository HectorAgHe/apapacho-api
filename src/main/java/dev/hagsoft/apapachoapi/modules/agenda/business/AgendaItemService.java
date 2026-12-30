package dev.hagsoft.apapachoapi.modules.agenda.business;

import dev.hagsoft.apapachoapi.modules.agenda.business.dto.AgendaItemData;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.AgendaItemResponse;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.CreateAgendaItemRequest;
import dev.hagsoft.apapachoapi.modules.agenda.business.dto.UpdateAgendaItemRequest;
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
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

/** Alta, edición y borrado de actividades. Todo el círculo las ve; solo un administrador las cambia. */
@Service
@RequiredArgsConstructor
public class AgendaItemService {

    private final AgendaItemRepository itemRepository;
    private final CareAccessService access;
    private final Clock clock;

    @Transactional(readOnly = true)
    public AgendaItemResponse findOne(UUID recipientId, UUID itemId, UUID accountId) {
        access.requireMember(recipientId, accountId);
        return AgendaMapper.toResponse(requireItem(recipientId, itemId));
    }

    /** Idempotente: repetir la petición con el mismo id devuelve la actividad que ya existe. */
    @Transactional
    public AgendaItemResponse create(UUID recipientId, UUID accountId, CreateAgendaItemRequest request) {
        access.requireAdmin(recipientId, accountId);

        Optional<AgendaItem> existing = itemRepository.findById(request.id());
        if (existing.isPresent()) {
            return AgendaMapper.toResponse(requireSameOwner(existing.get(), recipientId));
        }

        AgendaItem item = new AgendaItem(request.id(), recipientId, accountId);
        apply(item, request);
        return AgendaMapper.toResponse(itemRepository.save(item));
    }

    /** Si se repite, el cambio aplica a toda la serie, también a los días pasados. */
    @Transactional
    public AgendaItemResponse update(UUID recipientId, UUID itemId, UUID accountId,
                                     UpdateAgendaItemRequest request) {
        access.requireAdmin(recipientId, accountId);
        AgendaItem item = requireItem(recipientId, itemId);
        apply(item, request);
        return AgendaMapper.toResponse(item);
    }

    @Transactional
    public void delete(UUID recipientId, UUID itemId, UUID accountId) {
        access.requireAdmin(recipientId, accountId);
        requireItem(recipientId, itemId).markDeleted(Instant.now(clock));
    }

    AgendaItem requireItem(UUID recipientId, UUID itemId) {
        return itemRepository.findByIdAndRecipientIdAndDeletedAtIsNull(itemId, recipientId)
                .orElseThrow(() -> new ApiException(ErrorCode.AGENDA_ITEM_NOT_FOUND,
                        "No encontramos esa actividad."));
    }

    private static void apply(AgendaItem item, AgendaItemData data) {
        item.setType(data.type());
        item.setTitle(data.title().strip());
        item.setStartsAt(data.startsAt().truncatedTo(ChronoUnit.MINUTES));
        if (data.rrule() != null) {
            RecurrenceRule.parse(data.rrule(), item.getStartsAt());   // solo para validarla
        }
        item.setRrule(data.rrule());
        item.setReminderMinutesBefore(data.reminderMinutesBefore());
    }

    private static AgendaItem requireSameOwner(AgendaItem item, UUID recipientId) {
        if (!item.getRecipientId().equals(recipientId) || item.isDeleted()) {
            throw new ApiException(ErrorCode.ID_CONFLICT, "Ese id ya se usó. Genera uno nuevo.");
        }
        return item;
    }
}
