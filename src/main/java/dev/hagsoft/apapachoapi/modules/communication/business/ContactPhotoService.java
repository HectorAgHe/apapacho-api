package dev.hagsoft.apapachoapi.modules.communication.business;

import dev.hagsoft.apapachoapi.modules.carecircle.business.CareAccessService;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.ContactPhoto;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.ContactResponse;
import dev.hagsoft.apapachoapi.modules.communication.business.event.ContactPhotoDiscarded;
import dev.hagsoft.apapachoapi.modules.communication.data.Contact;
import dev.hagsoft.apapachoapi.modules.communication.data.ContactRepository;
import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Foto de un contacto. La base solo guarda el nombre del archivo; el archivo va en el storage. */
@Service
@RequiredArgsConstructor
public class ContactPhotoService {

    private final ContactRepository contactRepository;
    private final CareAccessService access;
    private final ContactPhotoStorage storage;
    private final ApplicationEventPublisher events;

    /** Cada foto usa un nombre nuevo, así la tablet detecta el cambio con solo comparar photoKey. */
    @Transactional
    public ContactResponse replace(UUID recipientId, UUID contactId, UUID accountId, byte[] content) {
        access.requireAdmin(recipientId, accountId);
        Contact contact = requireContact(recipientId, contactId);
        ImageType type = ImageType.detect(content)
                .orElseThrow(() -> new ApiException(ErrorCode.UNSUPPORTED_IMAGE, "La foto debe ser JPG o PNG."));

        String newKey = UUID.randomUUID() + type.extension();
        storage.save(newKey, content);
        discardCurrent(contact);
        contact.setPhotoKey(newKey);
        return ContactMapper.toResponse(contact);
    }

    @Transactional(readOnly = true)
    public ContactPhoto find(UUID recipientId, UUID contactId, UUID accountId) {
        access.requireMember(recipientId, accountId);
        String key = requireContact(recipientId, contactId).getPhotoKey();
        if (key == null) {
            throw photoNotFound();
        }
        byte[] content = storage.read(key).orElseThrow(ContactPhotoService::photoNotFound);
        return new ContactPhoto(content, ImageType.fromKey(key).contentType());
    }

    @Transactional
    public void remove(UUID recipientId, UUID contactId, UUID accountId) {
        access.requireAdmin(recipientId, accountId);
        Contact contact = requireContact(recipientId, contactId);
        discardCurrent(contact);
        contact.setPhotoKey(null);
    }

    private void discardCurrent(Contact contact) {
        if (contact.getPhotoKey() != null) {
            events.publishEvent(new ContactPhotoDiscarded(contact.getPhotoKey()));
        }
    }

    private Contact requireContact(UUID recipientId, UUID contactId) {
        return contactRepository.findByIdAndRecipientIdAndDeletedAtIsNull(contactId, recipientId)
                .orElseThrow(ContactService::contactNotFound);
    }

    private static ApiException photoNotFound() {
        return new ApiException(ErrorCode.PHOTO_NOT_FOUND, "Ese contacto no tiene foto.");
    }
}
