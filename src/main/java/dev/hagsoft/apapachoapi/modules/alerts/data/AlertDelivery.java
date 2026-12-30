package dev.hagsoft.apapachoapi.modules.alerts.data;

import dev.hagsoft.apapachoapi.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/** Un aviso a una persona por un medio: "avisar a Ana por SMS, ronda 2". */
@Entity
@Getter
public class AlertDelivery extends BaseEntity {

    @Column(updatable = false)
    private UUID alertId;

    @Column(updatable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(updatable = false)
    private DeliveryType type;

    @Enumerated(EnumType.STRING)
    @Column(updatable = false)
    private DeliveryChannel channel;

    @Column(updatable = false)
    private int round;

    @Enumerated(EnumType.STRING)
    private DeliveryStatus status;

    private Instant sentAt;

    protected AlertDelivery() {
    }

    public AlertDelivery(UUID id, UUID alertId, UUID accountId, DeliveryType type, DeliveryChannel channel,
                         int round) {
        super(id);
        this.alertId = alertId;
        this.accountId = accountId;
        this.type = type;
        this.channel = channel;
        this.round = round;
        this.status = DeliveryStatus.PENDING;
    }
}
