package dev.hagsoft.apapachoapi.modules.agenda.data;

import dev.hagsoft.apapachoapi.shared.persistence.SyncableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Constancia de que una actividad se cumplió cierto día. Solo se agrega, nunca se edita. */
@Entity
@Getter
public class AgendaCompletion extends SyncableEntity {

    @Column(updatable = false)
    private UUID agendaItemId;

    /** Día de la actividad que se cumplió. */
    @Column(updatable = false)
    @JdbcTypeCode(SqlTypes.LOCAL_DATE)
    private LocalDate occurrence;

    /** Momento real en que se confirmó. */
    @Column(updatable = false)
    private Instant completedAt;

    protected AgendaCompletion() {
    }

    public AgendaCompletion(UUID id, UUID agendaItemId, LocalDate occurrence, Instant completedAt) {
        super(id);
        this.agendaItemId = agendaItemId;
        this.occurrence = occurrence;
        this.completedAt = completedAt;
    }
}
