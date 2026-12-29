package dev.hagsoft.apapachoapi.modules.carecircle.data;

import dev.hagsoft.apapachoapi.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Une una cuenta con un adulto mayor: "Ana es ADMIN en el círculo de Rosa". */
@Entity
@Getter
public class CareMembership extends BaseEntity {

    /** LAZY: el adulto mayor no se trae de la base hasta que se usa. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", updatable = false)
    private CareRecipient recipient;

    @Column(updatable = false)
    private UUID accountId;

    @Setter
    @Enumerated(EnumType.STRING)
    private CareRole role;

    @Column(name = "is_emergency_contact")
    private boolean emergencyContact;

    /** 1 = primero en recibir el SOS. Null si no es contacto de emergencia. */
    private Integer escalationOrder;

    protected CareMembership() {
    }

    public CareMembership(UUID id, CareRecipient recipient, UUID accountId, CareRole role) {
        super(id);
        this.recipient = recipient;
        this.accountId = accountId;
        this.role = role;
    }

    public boolean isAdmin() {
        return role == CareRole.ADMIN;
    }

    /** Los dos campos cambian siempre juntos; por eso no tienen setter propio. */
    public void makeEmergencyContact(int order) {
        this.emergencyContact = true;
        this.escalationOrder = order;
    }

    public void removeFromEmergencyContacts() {
        this.emergencyContact = false;
        this.escalationOrder = null;
    }
}
