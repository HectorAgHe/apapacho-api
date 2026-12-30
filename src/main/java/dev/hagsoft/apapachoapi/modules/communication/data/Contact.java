package dev.hagsoft.apapachoapi.modules.communication.data;

import dev.hagsoft.apapachoapi.shared.persistence.SyncableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Persona a la que el adulto mayor puede llamar tocando su foto. */
@Entity
@Getter
public class Contact extends SyncableEntity {

    @Column(updatable = false)
    private UUID recipientId;

    @Setter
    private String name;

    /** Formato internacional, ej. +525512345678: así lo necesita WhatsApp. */
    @Setter
    private String phone;

    /** Nombre del archivo de la foto. Cambia con cada foto nueva; null si no tiene. */
    @Setter
    private String photoKey;

    @Enumerated(EnumType.STRING)
    private VideoChannel videoChannel;

    private String meetUrl;

    @Setter
    private int sortOrder;

    protected Contact() {
    }

    public Contact(UUID id, UUID recipientId, String name, String phone, int sortOrder) {
        super(id);
        this.recipientId = recipientId;
        this.name = name;
        this.phone = phone;
        this.sortOrder = sortOrder;
    }

    /** Canal y enlace cambian juntos: el enlace solo existe si el canal es Meet. */
    public void callBy(VideoChannel channel, String meetUrl) {
        this.videoChannel = channel;
        this.meetUrl = channel == VideoChannel.MEET ? meetUrl : null;
    }
}
