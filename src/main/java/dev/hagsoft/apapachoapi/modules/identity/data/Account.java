package dev.hagsoft.apapachoapi.modules.identity.data;

import dev.hagsoft.apapachoapi.shared.persistence.BaseEntity;
import jakarta.persistence.Entity;
import lombok.Getter;

import java.util.UUID;

/** Cuenta de un familiar. Versión mínima: sin contraseña ni OTP hasta construir el login. */
@Entity
@Getter
public class Account extends BaseEntity {

    private String email;

    private String name;

    protected Account() {
    }

    public Account(UUID id, String email, String name) {
        super(id);
        this.email = email;
        this.name = name;
    }
}
