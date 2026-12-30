-- V4: agenda del adulto mayor.

CREATE TABLE agenda_item (
    id                      uuid         PRIMARY KEY,
    row_version             bigint       NOT NULL,
    created_at              timestamptz  NOT NULL,
    updated_at              timestamptz  NOT NULL,
    sync_version            bigint       NOT NULL,
    deleted_at              timestamptz,             -- null = activo
    recipient_id            uuid         NOT NULL REFERENCES care_recipient (id),
    type                    varchar(20)  NOT NULL,
    title                   varchar(120) NOT NULL,   -- sin más detalle: no guardar datos de salud
    -- SIN zona horaria a propósito: es la hora del reloj de pared del adulto mayor. "Todos los días a
    -- las 8:00" debe seguir siendo a las 8:00 aunque cambie el horario de verano.
    starts_at               timestamp(0) NOT NULL,
    rrule                   varchar(120),            -- null = no se repite
    reminder_minutes_before integer,                 -- null = avisar solo a la hora
    created_by              uuid         NOT NULL REFERENCES account (id),

    CONSTRAINT ck_agenda_item_type CHECK (type IN ('APPOINTMENT', 'IMPORTANT_DATE', 'TASK')),
    CONSTRAINT ck_agenda_item_reminder CHECK (reminder_minutes_before > 0)
);

CREATE INDEX ix_agenda_item_recipient_starts ON agenda_item (recipient_id, starts_at);
CREATE INDEX ix_agenda_item_created_by ON agenda_item (created_by);

CREATE TRIGGER trg_agenda_item_sync_version
    BEFORE INSERT OR UPDATE ON agenda_item
    FOR EACH ROW EXECUTE FUNCTION assign_sync_version();

-- "Ya lo hice". Una fila por cada día cumplido de una actividad.
CREATE TABLE agenda_completion (
    id             uuid        PRIMARY KEY,
    row_version    bigint      NOT NULL,
    created_at     timestamptz NOT NULL,
    updated_at     timestamptz NOT NULL,
    sync_version   bigint      NOT NULL,
    deleted_at     timestamptz,
    agenda_item_id uuid        NOT NULL REFERENCES agenda_item (id),
    occurrence     date        NOT NULL,
    completed_at   timestamptz NOT NULL,

    CONSTRAINT uq_agenda_completion_item_occurrence UNIQUE (agenda_item_id, occurrence)
);

CREATE TRIGGER trg_agenda_completion_sync_version
    BEFORE INSERT OR UPDATE ON agenda_completion
    FOR EACH ROW EXECUTE FUNCTION assign_sync_version();
