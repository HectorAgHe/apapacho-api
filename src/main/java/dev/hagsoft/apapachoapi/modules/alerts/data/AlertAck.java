package dev.hagsoft.apapachoapi.modules.alerts.data;

import dev.hagsoft.apapachoapi.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/** "Yo atiendo". Solo se agrega, nunca se edita. */
@Entity
@Getter
public class AlertAck extends BaseEntity {

    @Column(updatable = false)
    private UUID alertId;

    @Column(updatable = false)
    private UUID accountId;

    @Column(updatable = false)
    private Instant ackAt;

    protected AlertAck() {
    }

    public AlertAck(UUID id, UUID alertId, UUID accountId, Instant ackAt) {
        super(id);
        this.alertId = alertId;
        this.accountId = accountId;
        this.ackAt = ackAt;
    }
}
