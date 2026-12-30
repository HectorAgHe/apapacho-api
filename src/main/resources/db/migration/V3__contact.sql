-- V3: contactos a los que el adulto mayor puede llamar desde la tablet.
-- Primera tabla sincronizable: su id lo genera el cliente, sync_version lo pone el trigger y el
-- borrado es lógico (deleted_at) para que la tablet se entere de que debe quitarlo.

CREATE TABLE contact (
    id            uuid         PRIMARY KEY,
    row_version   bigint       NOT NULL,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    sync_version  bigint       NOT NULL,
    deleted_at    timestamptz,                -- null = activo
    recipient_id  uuid         NOT NULL REFERENCES care_recipient (id),
    name          varchar(120) NOT NULL,
    phone         varchar(16)  NOT NULL,      -- formato internacional: +525512345678
    photo_key     varchar(64),                -- null = sin foto. El archivo vive fuera de la base
    video_channel varchar(20)  NOT NULL,
    meet_url      varchar(200),               -- solo si el canal es MEET
    sort_order    integer      NOT NULL,

    CONSTRAINT ck_contact_video_channel CHECK (video_channel IN ('WHATSAPP', 'MEET')),
    CONSTRAINT ck_contact_meet_url CHECK ((video_channel = 'MEET') = (meet_url IS NOT NULL))
);

CREATE INDEX ix_contact_recipient_sort ON contact (recipient_id, sort_order);

CREATE TRIGGER trg_contact_sync_version
    BEFORE INSERT OR UPDATE ON contact
    FOR EACH ROW EXECUTE FUNCTION assign_sync_version();
