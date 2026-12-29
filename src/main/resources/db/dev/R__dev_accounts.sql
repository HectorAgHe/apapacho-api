-- Cuentas ficticias para desarrollo. Esta carpeta solo se carga en el perfil dev
-- (ver spring.flyway.locations en application-dev.yml).
-- Se usan con el encabezado X-Dev-Account-Id.
INSERT INTO account (id, row_version, created_at, updated_at, email, name)
VALUES ('00000000-0000-7000-8000-000000000001', 0, now(), now(), 'ana@example.com', 'Ana (dev)'),
       ('00000000-0000-7000-8000-000000000002', 0, now(), now(), 'luis@example.com', 'Luis (dev)')
ON CONFLICT DO NOTHING;
