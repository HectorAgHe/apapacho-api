package dev.hagsoft.apapachoapi.modules.agenda.data;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AgendaItemRepository extends JpaRepository<AgendaItem, UUID> {

    /** Las que ya empezaron antes del límite; las que se repiten pueden haber empezado hace años. */
    List<AgendaItem> findByRecipientIdAndDeletedAtIsNullAndStartsAtBefore(UUID recipientId, LocalDateTime limit);

    Optional<AgendaItem> findByIdAndRecipientIdAndDeletedAtIsNull(UUID id, UUID recipientId);
}
