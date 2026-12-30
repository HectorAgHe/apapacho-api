package dev.hagsoft.apapachoapi.modules.alerts.data;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlertRepository extends JpaRepository<Alert, UUID> {

    Optional<Alert> findByIdAndRecipientId(UUID id, UUID recipientId);

    Page<Alert> findByRecipientId(UUID recipientId, Pageable pageable);

    /**
     * Lee la alerta y bloquea su fila hasta terminar la transacción. "Yo atiendo", cerrar y escalar pasan
     * de uno en uno: así no se escala una alerta que alguien está atendiendo en ese instante.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Alert a where a.id = :id")
    Optional<Alert> findByIdForUpdate(UUID id);

    @Query("select a.id from Alert a where a.nextEscalationAt <= :now order by a.nextEscalationAt")
    List<UUID> findIdsToEscalate(Instant now);
}
