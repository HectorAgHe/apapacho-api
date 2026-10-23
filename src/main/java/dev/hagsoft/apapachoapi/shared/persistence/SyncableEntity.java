package dev.hagsoft.apapachoapi.shared.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Base de las entidades que se sincronizan con la tablet (contactos, agenda, alertas...).
 *
 * <p>Su id lo genera el cliente (UUIDv7), por eso solo hay constructor con id.</p>
 */
@MappedSuperclass
@Getter
public abstract class SyncableEntity extends BaseEntity {

    /**
     * Número que asigna el trigger {@code assign_sync_version()} de PostgreSQL en cada INSERT/UPDATE.
     * Hibernate no lo escribe; con {@code @Generated} lo vuelve a leer después de guardar.
     * Es el cursor de GET /sync/pull. No confundir con rowVersion.
     */
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(insertable = false, updatable = false)
    private Long syncVersion;

    /** Borrado lógico: si tiene fecha, el registro se considera eliminado. Nunca se borra físicamente. */
    private Instant deletedAt;

    protected SyncableEntity() {
    }

    protected SyncableEntity(UUID id) {
        super(id);
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public void markDeleted(Instant when) {
        this.deletedAt = Objects.requireNonNull(when, "when");
    }
}
