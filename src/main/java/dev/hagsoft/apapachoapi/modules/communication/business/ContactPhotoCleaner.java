package dev.hagsoft.apapachoapi.modules.communication.business;

import dev.hagsoft.apapachoapi.modules.communication.business.event.ContactPhotoDiscarded;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Borra del disco las fotos que ya nadie usa.
 *
 * <p>AFTER_COMMIT: solo cuando la base confirmó el cambio. Si la transacción falla, el contacto sigue
 * apuntando a su foto anterior y esta no debe haberse borrado.</p>
 */
@Component
@RequiredArgsConstructor
class ContactPhotoCleaner {

    private final ContactPhotoStorage storage;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onDiscarded(ContactPhotoDiscarded event) {
        storage.delete(event.photoKey());
    }
}
