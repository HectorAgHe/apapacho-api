package dev.hagsoft.apapachoapi.modules.alerts.data;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AlertAckRepository extends JpaRepository<AlertAck, UUID> {

    boolean existsByAlertIdAndAccountId(UUID alertId, UUID accountId);

    List<AlertAck> findByAlertIdInOrderByAckAt(Collection<UUID> alertIds);
}
