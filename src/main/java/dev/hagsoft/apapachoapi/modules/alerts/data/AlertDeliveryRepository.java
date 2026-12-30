package dev.hagsoft.apapachoapi.modules.alerts.data;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface AlertDeliveryRepository extends JpaRepository<AlertDelivery, UUID> {

    /**
     * Solo el último aviso de cada persona por cada medio. Una alerta sin respuesta acumula avisos en cada
     * ronda, y devolverlos todos haría crecer la respuesta sin límite.
     */
    @Query("""
            select d from AlertDelivery d
            where d.alertId in :alertIds
              and d.round = (select max(o.round) from AlertDelivery o
                             where o.alertId = d.alertId and o.accountId = d.accountId
                               and o.type = d.type and o.channel = d.channel)
            order by d.createdAt
            """)
    List<AlertDelivery> findLatest(Collection<UUID> alertIds);

    /** A quién ya se le mandó SMS en esta ronda. */
    @Query("""
            select d.accountId from AlertDelivery d
            where d.alertId = :alertId and d.round = :round and d.type = DeliveryType.SOS
              and d.channel = DeliveryChannel.SMS
            """)
    Set<UUID> findAccountIdsWithSms(UUID alertId, int round);

    @Query("select distinct d.accountId from AlertDelivery d where d.alertId = :alertId")
    Set<UUID> findNotifiedAccountIds(UUID alertId);
}
