package dev.hagsoft.apapachoapi.modules.carecircle.data;

import dev.hagsoft.apapachoapi.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Adulto mayor. Aquí nunca van datos de salud. */
@Entity
@Getter
public class CareRecipient extends BaseEntity {

    @Setter
    private String name;

    /** Zona horaria IANA, ej. "America/Mexico_City". */
    @Setter
    private String timeZone;

    @Setter
    private String referenceAddress;

    /** Id de la cuenta que lo dio de alta. Es un UUID y no una relación porque Account es de otro módulo. */
    @Column(updatable = false)
    private UUID createdBy;

    protected CareRecipient() {
    }

    public CareRecipient(UUID id, String name, String timeZone, String referenceAddress, UUID createdBy) {
        super(id);
        this.name = name;
        this.timeZone = timeZone;
        this.referenceAddress = referenceAddress;
        this.createdBy = createdBy;
    }
}
