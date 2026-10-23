package dev.hagsoft.apapachoapi.shared.persistence;

import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import org.hibernate.Hibernate;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Base de todas las entidades JPA.
 *
 * <p>{@code @MappedSuperclass} indica que esta clase no es una tabla: sus columnas se copian
 * a cada tabla de las entidades que la extienden.</p>
 *
 * <p>Implementa {@link Persistable} porque el UUID lo asignamos nosotros (o la tablet) antes de
 * guardar. Sin esto, Spring Data vería un id ya lleno, pensaría que el registro existe y haría
 * un SELECT + UPDATE (merge) en lugar de un INSERT directo.</p>
 */
@MappedSuperclass
@Getter
public abstract class BaseEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    /** Bloqueo optimista: Hibernate lo incrementa en cada UPDATE y rechaza escrituras con versión vieja. */
    @Version
    private long rowVersion;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    /** No es columna: solo recuerda si la entidad ya existe en la base. */
    @Transient
    @Getter(AccessLevel.NONE)
    private boolean newEntity = true;

    /** Constructor vacío obligatorio para JPA (Hibernate crea los objetos con él al leer de la base). */
    protected BaseEntity() {
    }

    protected BaseEntity(UUID id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    /** Se ejecuta al cargar o al guardar por primera vez: a partir de ahí ya no es nueva. */
    @PostLoad
    @PostPersist
    void markNotNew() {
        this.newEntity = false;
    }

    /**
     * Dos entidades son iguales si son del mismo tipo y tienen el mismo id.
     * {@link Hibernate#getClass} obtiene la clase real aunque el objeto sea un proxy de Hibernate.
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BaseEntity that)) {
            return false;
        }
        if (Hibernate.getClass(this) != Hibernate.getClass(that)) {
            return false;
        }
        return id != null && id.equals(that.getId());
    }

    /** Constante por clase para que el hash no cambie durante la vida del objeto. */
    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
