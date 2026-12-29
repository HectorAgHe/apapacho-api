-- V2: cuenta mínima y círculo de cuidado.

-- Cuenta de un familiar. Por ahora solo correo y nombre: contraseña, OTP y tokens llegan con el
-- módulo identity completo, en otra migración.
CREATE TABLE account (
    id          uuid         PRIMARY KEY,
    row_version bigint       NOT NULL,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL,
    email       varchar(254) NOT NULL,
    name        varchar(120) NOT NULL
);

-- Un correo = una cuenta, sin importar mayúsculas.
CREATE UNIQUE INDEX uq_account_email ON account (lower(email));

-- Adulto mayor. Sin datos de salud (esos viven solo en la tablet).
CREATE TABLE care_recipient (
    id                uuid         PRIMARY KEY,
    row_version       bigint       NOT NULL,
    created_at        timestamptz  NOT NULL,
    updated_at        timestamptz  NOT NULL,
    name              varchar(120) NOT NULL,
    time_zone         varchar(64)  NOT NULL,
    reference_address varchar(300),            -- opcional: la familia puede no querer darla
    created_by        uuid         NOT NULL REFERENCES account (id)
);

CREATE INDEX ix_care_recipient_created_by ON care_recipient (created_by);

-- Qué cuenta pertenece al círculo de qué adulto mayor, y con qué rol.
CREATE TABLE care_membership (
    id                   uuid        PRIMARY KEY,
    row_version          bigint      NOT NULL,
    created_at           timestamptz NOT NULL,
    updated_at           timestamptz NOT NULL,
    recipient_id         uuid        NOT NULL REFERENCES care_recipient (id),
    account_id           uuid        NOT NULL REFERENCES account (id),
    role                 varchar(20) NOT NULL,
    is_emergency_contact boolean     NOT NULL,
    escalation_order     integer,               -- solo lo tienen los contactos de emergencia

    CONSTRAINT ck_care_membership_role CHECK (role IN ('ADMIN', 'FAMILY')),
    CONSTRAINT ck_care_membership_escalation
        CHECK (is_emergency_contact = (escalation_order IS NOT NULL)),
    CONSTRAINT uq_care_membership_recipient_account UNIQUE (recipient_id, account_id),
    -- DEFERRABLE: se revisa al final de la transacción. Al reordenar, por un instante dos
    -- personas comparten el mismo número y eso no debe fallar.
    CONSTRAINT uq_care_membership_escalation UNIQUE (recipient_id, escalation_order)
        DEFERRABLE INITIALLY DEFERRED
);

-- recipient_id ya queda cubierto por los UNIQUE de arriba.
CREATE INDEX ix_care_membership_account ON care_membership (account_id);
