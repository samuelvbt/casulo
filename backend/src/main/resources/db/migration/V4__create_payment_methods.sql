-- Formas de pagamento de cada espaço: compartilhadas (sem dono) ou individuais (de um membro).
CREATE TABLE finance.payment_methods (
    id            UUID         PRIMARY KEY,
    version       BIGINT       NOT NULL,
    workspace_id  UUID         NOT NULL REFERENCES workspace.workspaces (id) ON DELETE CASCADE,
    owner_user_id UUID         REFERENCES identity.users (id),
    name          VARCHAR(60)  NOT NULL,
    type          VARCHAR(20)  NOT NULL,
    scope         VARCHAR(20)  NOT NULL,
    archived_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_payment_methods_type CHECK (type IN ('PIX', 'DEBIT', 'CASH', 'TRANSFER')),
    CONSTRAINT ck_payment_methods_scope CHECK (scope IN ('SHARED', 'INDIVIDUAL')),
    CONSTRAINT ck_payment_methods_owner CHECK ((scope = 'SHARED') = (owner_user_id IS NULL))
);

-- Nome único (sem diferenciar maiúsculas) entre as formas ativas do mesmo dono (ou das compartilhadas).
CREATE UNIQUE INDEX uk_payment_methods_active_name
    ON finance.payment_methods (workspace_id, owner_user_id, lower(name)) NULLS NOT DISTINCT
    WHERE archived_at IS NULL;
