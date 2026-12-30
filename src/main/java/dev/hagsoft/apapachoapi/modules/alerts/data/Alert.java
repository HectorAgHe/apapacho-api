package dev.hagsoft.apapachoapi.modules.alerts.data;

import dev.hagsoft.apapachoapi.shared.persistence.SyncableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/** Una petición de ayuda. Sin datos de salud: solo quién, cuándo y desde dónde. */
@Entity
@Getter
public class Alert extends SyncableEntity {

    @Column(updatable = false)
    private UUID recipientId;

    @Enumerated(EnumType.STRING)
    @Column(updatable = false)
    private AlertSource source;

    /** Cuándo pidió ayuda, según la tablet. */
    @Column(updatable = false)
    private Instant createdOnDeviceAt;

    /** Cuándo llegó aquí. Si no había internet, puede ser bastante después. */
    @Column(updatable = false)
    private Instant receivedAt;

    @Enumerated(EnumType.STRING)
    private AlertStatus status;

    /** Ronda de avisos en curso. Empieza en 1 al enviar los primeros. */
    private int round;

    /** Cuándo toca el siguiente aviso. Solo es null cuando la alerta deja de estar ACTIVE. */
    private Instant nextEscalationAt;

    private Instant resolvedAt;

    private UUID resolvedBy;

    private Instant cancelledAt;

    protected Alert() {
    }

    public Alert(UUID id, UUID recipientId, AlertSource source, Instant createdOnDeviceAt, Instant receivedAt) {
        super(id);
        this.recipientId = recipientId;
        this.source = source;
        this.createdOnDeviceAt = createdOnDeviceAt;
        this.receivedAt = receivedAt;
        this.status = AlertStatus.ACTIVE;
        this.nextEscalationAt = receivedAt;      // el primer aviso toca de inmediato
    }

    public boolean isClosed() {
        return status == AlertStatus.RESOLVED || status == AlertStatus.CANCELLED;
    }

    public void startNextRound() {
        this.round++;
    }

    public void scheduleNextNotice(Instant when) {
        this.nextEscalationAt = when;
    }

    /** Cambiar de estado siempre detiene los avisos; por eso no hay setter de status. */
    public void acknowledge() {
        this.status = AlertStatus.ACKNOWLEDGED;
        this.nextEscalationAt = null;
    }

    public void resolve(UUID accountId, Instant when) {
        this.status = AlertStatus.RESOLVED;
        this.nextEscalationAt = null;
        this.resolvedBy = accountId;
        this.resolvedAt = when;
    }

    public void cancel(Instant when) {
        this.status = AlertStatus.CANCELLED;
        this.nextEscalationAt = null;
        this.cancelledAt = when;
    }
}
