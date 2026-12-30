package dev.hagsoft.apapachoapi.modules.communication.data;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** "DeletedAtIsNull" en el nombre deja fuera a los contactos eliminados. */
public interface ContactRepository extends JpaRepository<Contact, UUID> {

    List<Contact> findByRecipientIdAndDeletedAtIsNullOrderBySortOrderAscCreatedAtAsc(UUID recipientId);

    Optional<Contact> findByIdAndRecipientIdAndDeletedAtIsNull(UUID id, UUID recipientId);
}
