package dev.hagsoft.apapachoapi.modules.agenda.data;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AgendaCompletionRepository extends JpaRepository<AgendaCompletion, UUID> {

    Optional<AgendaCompletion> findByAgendaItemIdAndOccurrence(UUID agendaItemId, LocalDate occurrence);

    List<AgendaCompletion> findByAgendaItemIdInAndOccurrenceBetween(
            Collection<UUID> agendaItemIds, LocalDate from, LocalDate to);
}
