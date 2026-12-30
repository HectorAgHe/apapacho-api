package dev.hagsoft.apapachoapi.modules.communication.business;

import dev.hagsoft.apapachoapi.modules.carecircle.business.CareAccessService;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.ContactOrderRequest;
import dev.hagsoft.apapachoapi.modules.communication.business.dto.CreateContactRequest;
import dev.hagsoft.apapachoapi.modules.communication.business.event.ContactPhotoDiscarded;
import dev.hagsoft.apapachoapi.modules.communication.data.Contact;
import dev.hagsoft.apapachoapi.modules.communication.data.ContactRepository;
import dev.hagsoft.apapachoapi.modules.communication.data.VideoChannel;
import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContactServiceTest {

    private static final UUID ACCOUNT = UUID.randomUUID();
    private static final UUID RECIPIENT = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-29T18:00:00Z");

    @Mock
    private ContactRepository repository;
    @Mock
    private CareAccessService access;
    @Mock
    private ApplicationEventPublisher events;

    private ContactService service;

    @BeforeEach
    void setUp() {
        service = new ContactService(repository, access, events, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void create_siNoEsAdministrador_noTocaLosContactos() {
        doThrow(new ApiException(ErrorCode.FORBIDDEN, "no")).when(access).requireAdmin(RECIPIENT, ACCOUNT);
        assertFails(ErrorCode.FORBIDDEN, () -> service.create(RECIPIENT, ACCOUNT, whatsapp(UUID.randomUUID())));
        verifyNoInteractions(repository);
    }

    @Test
    void create_conIdRepetidoDelMismoDueno_devuelveElExistenteSinGuardar() {
        Contact existing = contact(RECIPIENT, 1);
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));
        assertThat(service.create(RECIPIENT, ACCOUNT, whatsapp(existing.getId())).name()).isEqualTo("Original");
        verify(repository, never()).save(any());
    }

    @Test
    void create_conIdDeOtroAdultoMayor_respondeIdConflict() {
        Contact foreign = contact(UUID.randomUUID(), 1);
        when(repository.findById(foreign.getId())).thenReturn(Optional.of(foreign));
        assertFails(ErrorCode.ID_CONFLICT, () -> service.create(RECIPIENT, ACCOUNT, whatsapp(foreign.getId())));
    }

    @Test
    void create_conMeetSinEnlace_respondeMeetUrlRequired() {
        assertFails(ErrorCode.MEET_URL_REQUIRED, () -> service.create(RECIPIENT, ACCOUNT,
                new CreateContactRequest(UUID.randomUUID(), "Sofía", "+525512345678", VideoChannel.MEET, null)));
    }

    @Test
    void delete_conFoto_marcaFechaYDescartaLaFoto() {
        Contact contact = contact(RECIPIENT, 1);
        contact.setPhotoKey("vieja.jpg");
        when(repository.findByIdAndRecipientIdAndDeletedAtIsNull(contact.getId(), RECIPIENT))
                .thenReturn(Optional.of(contact));

        service.delete(RECIPIENT, contact.getId(), ACCOUNT);

        assertThat(contact.getDeletedAt()).isEqualTo(NOW);
        assertThat(contact.getPhotoKey()).isNull();
        verify(events).publishEvent(new ContactPhotoDiscarded("vieja.jpg"));
    }

    @Test
    void reorder_conListaIncompletaORepetida_respondeValidationFailed() {
        Contact a = contact(RECIPIENT, 1);
        Contact b = contact(RECIPIENT, 2);
        when(repository.findByRecipientIdAndDeletedAtIsNullOrderBySortOrderAscCreatedAtAsc(RECIPIENT))
                .thenReturn(List.of(a, b));
        for (List<UUID> ids : List.of(List.of(a.getId()), List.of(a.getId(), a.getId()),
                List.of(a.getId(), UUID.randomUUID()), List.of(a.getId(), b.getId(), a.getId()))) {
            assertFails(ErrorCode.VALIDATION_FAILED,
                    () -> service.reorder(RECIPIENT, ACCOUNT, new ContactOrderRequest(ids)));
        }
    }

    private static CreateContactRequest whatsapp(UUID id) {
        return new CreateContactRequest(id, "Sofía", "+525512345678", VideoChannel.WHATSAPP, null);
    }

    private static Contact contact(UUID recipientId, int order) {
        Contact contact = new Contact(UUID.randomUUID(), recipientId, "Original", "+525512345678", order);
        contact.callBy(VideoChannel.WHATSAPP, null);
        return contact;
    }

    private static void assertFails(ErrorCode expected, ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(ApiException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(expected));
    }
}
