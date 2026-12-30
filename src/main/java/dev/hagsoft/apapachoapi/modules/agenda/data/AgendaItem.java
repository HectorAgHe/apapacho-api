package dev.hagsoft.apapachoapi.modules.agenda.data;

import dev.hagsoft.apapachoapi.shared.persistence.SyncableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

/** Actividad de la agenda. Si se repite, es una sola fila con su regla, no una fila por día. */
@Entity
@Getter
public class AgendaItem extends SyncableEntity {

    @Column(updatable = false)
    private UUID recipientId;

    @Setter
    @Enumerated(EnumType.STRING)
    private AgendaItemType type;

    @Setter
    private String title;

    /**
     * Fecha y hora del reloj de pared del adulto mayor (la primera vez, si se repite).
     * LOCAL_DATE_TIME la guarda tal cual, sin convertirla entre zonas horarias.
     */
    @Setter
    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    private LocalDateTime startsAt;

    /** Regla de repetición (ver RecurrenceRule); null si ocurre una sola vez. */
    @Setter
    private String rrule;

    /** Null = avisar solo a la hora. */
    @Setter
    private Integer reminderMinutesBefore;

    @Column(updatable = false)
    private UUID createdBy;

    protected AgendaItem() {
    }

    public AgendaItem(UUID id, UUID recipientId, UUID createdBy) {
        super(id);
        this.recipientId = recipientId;
        this.createdBy = createdBy;
    }
}
