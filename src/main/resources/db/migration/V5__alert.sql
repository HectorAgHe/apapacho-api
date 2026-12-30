-- V5: alertas SOS. Solo guarda quién, cuándo y de dónde salió: nunca datos de salud.

CREATE TABLE alert (
    id                   uuid        PRIMARY KEY,   -- lo genera la tablet, para poder reintentar
    row_version          bigint      NOT NULL,
    created_at           timestamptz NOT NULL,
    updated_at           timestamptz NOT NULL,
    sync_version         bigint      NOT NULL,
    deleted_at           timestamptz,
    recipient_id         uuid        NOT NULL REFERENCES care_recipient (id),
    source               varchar(20) NOT NULL,
    created_on_device_at timestamptz NOT NULL,      -- cuándo pidió ayuda
    received_at          timestamptz NOT NULL,      -- cuándo llegó al servidor (después, si no había internet)
    status               varchar(20) NOT NULL,
    round                integer     NOT NULL,      -- ronda de avisos en curso, desde 1
    next_escalation_at   timestamptz,               -- cuándo toca el siguiente aviso; null = ya no se avisa
    resolved_at          timestamptz,
    resolved_by          uuid        REFERENCES account (id),
    cancelled_at         timestamptz,               -- el propio adulto mayor la apagó

    -- Una forma nueva de pedir ayuda (pulsera, caída) se agrega aquí con otra migración y en AlertSource.
    CONSTRAINT ck_alert_source CHECK (source IN ('BUTTON', 'VOICE')),
    CONSTRAINT ck_alert_status CHECK (status IN ('ACTIVE', 'ACKNOWLEDGED', 'RESOLVED', 'CANCELLED')),
    -- Una alerta sin respuesta siempre tiene un siguiente aviso programado: no puede quedarse olvidada.
    CONSTRAINT ck_alert_escalation CHECK ((status = 'ACTIVE') = (next_escalation_at IS NOT NULL)),
    CONSTRAINT ck_alert_cancelled CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL)),
    CONSTRAINT ck_alert_resolved
        CHECK ((status = 'RESOLVED') = (resolved_at IS NOT NULL)
           AND (resolved_at IS NULL) = (resolved_by IS NULL))
);

CREATE INDEX ix_alert_recipient_received ON alert (recipient_id, received_at DESC);
CREATE INDEX ix_alert_resolved_by ON alert (resolved_by);
-- Índice parcial: solo contiene las alertas que esperan escalar, que casi siempre son cero.
CREATE INDEX ix_alert_next_escalation ON alert (next_escalation_at) WHERE next_escalation_at IS NOT NULL;

CREATE TRIGGER trg_alert_sync_version
    BEFORE INSERT OR UPDATE ON alert
    FOR EACH ROW EXECUTE FUNCTION assign_sync_version();

-- A quién hay que avisar, de qué y por qué medio. Una fila por persona, medio y ronda.
CREATE TABLE alert_delivery (
    id          uuid        PRIMARY KEY,
    row_version bigint      NOT NULL,
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL,
    alert_id    uuid        NOT NULL REFERENCES alert (id),
    account_id  uuid        NOT NULL REFERENCES account (id),
    type        varchar(20) NOT NULL,
    channel     varchar(20) NOT NULL,
    round       integer     NOT NULL,
    status      varchar(20) NOT NULL,
    sent_at     timestamptz,

    CONSTRAINT ck_alert_delivery_type CHECK (type IN ('SOS', 'CANCELLATION')),
    CONSTRAINT ck_alert_delivery_channel CHECK (channel IN ('PUSH', 'SMS')),
    CONSTRAINT ck_alert_delivery_status CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    -- Nadie recibe dos veces el mismo aviso por el mismo medio en una ronda.
    CONSTRAINT uq_alert_delivery UNIQUE (alert_id, account_id, type, channel, round)
);

CREATE INDEX ix_alert_delivery_account ON alert_delivery (account_id);

-- "Yo atiendo". Puede responder más de una persona, cada una una sola vez.
CREATE TABLE alert_ack (
    id          uuid        PRIMARY KEY,
    row_version bigint      NOT NULL,
    created_at  timestamptz NOT NULL,
    updated_at  timestamptz NOT NULL,
    alert_id    uuid        NOT NULL REFERENCES alert (id),
    account_id  uuid        NOT NULL REFERENCES account (id),
    ack_at      timestamptz NOT NULL,

    CONSTRAINT uq_alert_ack UNIQUE (alert_id, account_id)
);

CREATE INDEX ix_alert_ack_account ON alert_ack (account_id);
