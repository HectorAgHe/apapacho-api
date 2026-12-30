package dev.hagsoft.apapachoapi.modules.communication.business;

import dev.hagsoft.apapachoapi.modules.carecircle.business.CareAccessService;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.ContactOrderRequest;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.ContactResponse;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.CreateContactRequest;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.UpdateContactRequest;
import dev.hagsoft.apapachoapi.modules.communication.business.event.ContactPhotoDiscarded;
import dev.hagsoft.apapachoapi.modules.communication.data.Contact;
import dev.hagsoft.apapachoapi.modules.communication.data.ContactRepository;
import dev.hagsoft.apapachoapi.modules.communication.data.VideoChannel;
import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Contactos de un adulto mayor. Todo el círculo los ve; solo un administrador los cambia. */
@Service
@RequiredArgsConstructor
public class ContactService {

    private final ContactRepository contactRepository;
    private final CareAccessService access;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<ContactResponse> findAll(UUID recipientId, UUID accountId) {
        access.requireMember(recipientId, accountId);
        return activeContacts(recipientId).stream().map(ContactMapper::toResponse).toList();
    }

    /** Idempotente: repetir la petición con el mismo id devuelve el contacto que ya existe. */
    @Transactional
    public ContactResponse create(UUID recipientId, UUID accountId, CreateContactRequest request) {
        access.requireAdmin(recipientId, accountId);
        requireMeetUrl(request.videoChannel(), request.meetUrl());

        Optional<Contact> existing = contactRepository.findById(request.id());
        if (existing.isPresent()) {
            return ContactMapper.toResponse(requireSameOwner(existing.get(), recipientId));
        }

        List<Contact> current = activeContacts(recipientId);
        int nextPosition = current.isEmpty() ? 1 : current.getLast().getSortOrder() + 1;
        Contact contact = new Contact(
                request.id(), recipientId, request.name().strip(), request.phone(), nextPosition);
        contact.callBy(request.videoChannel(), request.meetUrl());
        return ContactMapper.toResponse(contactRepository.save(contact));
    }

    @Transactional
    public ContactResponse update(UUID recipientId, UUID contactId, UUID accountId, UpdateContactRequest request) {
        access.requireAdmin(recipientId, accountId);
        requireMeetUrl(request.videoChannel(), request.meetUrl());

        Contact contact = requireContact(recipientId, contactId);
        contact.setName(request.name().strip());
        contact.setPhone(request.phone());
        contact.callBy(request.videoChannel(), request.meetUrl());
        return ContactMapper.toResponse(contact);
    }

    /** Borrado lógico: la fila se queda para que la tablet se entere, pero la foto sí se elimina. */
    @Transactional
    public void delete(UUID recipientId, UUID contactId, UUID accountId) {
        access.requireAdmin(recipientId, accountId);
        Contact contact = requireContact(recipientId, contactId);
        contact.markDeleted(Instant.now(clock));
        if (contact.getPhotoKey() != null) {
            events.publishEvent(new ContactPhotoDiscarded(contact.getPhotoKey()));
            contact.setPhotoKey(null);
        }
    }

    /** Pide la lista completa para que no queden dos contactos con la misma posición. */
    @Transactional
    public List<ContactResponse> reorder(UUID recipientId, UUID accountId, ContactOrderRequest request) {
        access.requireAdmin(recipientId, accountId);

        Map<UUID, Contact> contacts = activeContacts(recipientId).stream()
                .collect(Collectors.toMap(Contact::getId, Function.identity()));
        List<UUID> ids = request.contactIds();
        if (ids.size() != contacts.size() || !contacts.keySet().equals(Set.copyOf(ids))) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED,
                    "La lista debe incluir a todos los contactos, una sola vez cada uno.");
        }
        for (int i = 0; i < ids.size(); i++) {
            contacts.get(ids.get(i)).setSortOrder(i + 1);
        }
        return ids.stream().map(contacts::get).map(ContactMapper::toResponse).toList();
    }

    private List<Contact> activeContacts(UUID recipientId) {
        return contactRepository.findByRecipientIdAndDeletedAtIsNullOrderBySortOrderAscCreatedAtAsc(recipientId);
    }

    private Contact requireContact(UUID recipientId, UUID contactId) {
        return contactRepository.findByIdAndRecipientIdAndDeletedAtIsNull(contactId, recipientId)
                .orElseThrow(ContactService::contactNotFound);
    }

    static ApiException contactNotFound() {
        return new ApiException(ErrorCode.CONTACT_NOT_FOUND, "No encontramos ese contacto.");
    }

    private static Contact requireSameOwner(Contact contact, UUID recipientId) {
        if (!contact.getRecipientId().equals(recipientId) || contact.isDeleted()) {
            throw new ApiException(ErrorCode.ID_CONFLICT, "Ese id ya se usó. Genera uno nuevo.");
        }
        return contact;
    }

    private static void requireMeetUrl(VideoChannel channel, String meetUrl) {
        if (channel == VideoChannel.MEET && meetUrl == null) {
            throw new ApiException(ErrorCode.MEET_URL_REQUIRED, "Para usar Meet falta el enlace de la reunión.");
        }
    }
}
