package dev.hagsoft.apapachoapi.modules.communication.business;

import dev.hagsoft.apapachoapi.modules.communication.business.dto.ContactResponse;
import dev.hagsoft.apapachoapi.modules.communication.data.Contact;

final class ContactMapper {

    private ContactMapper() {
    }

    static ContactResponse toResponse(Contact contact) {
        return new ContactResponse(
                contact.getId(),
                contact.getName(),
                contact.getPhone(),
                contact.getVideoChannel(),
                contact.getMeetUrl(),
                contact.getPhotoKey(),
                contact.getSortOrder());
    }
}
