-- Módulo workspace: espaços pessoais, famílias, membros, convites e compartilhamento de dados.
CREATE SCHEMA IF NOT EXISTS workspace;

CREATE TABLE workspace.workspaces (
    id            UUID         PRIMARY KEY,
    version       BIGINT       NOT NULL,
    name          VARCHAR(80)  NOT NULL,
    type          VARCHAR(20)  NOT NULL,
    owner_user_id UUID         NOT NULL REFERENCES identity.users (id),
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_workspaces_type CHECK (type IN ('PERSONAL', 'FAMILY'))
);

-- Cada pessoa tem exatamente um espaço pessoal.
CREATE UNIQUE INDEX uk_workspaces_one_personal_per_user
    ON workspace.workspaces (owner_user_id) WHERE type = 'PERSONAL';

CREATE TABLE workspace.workspace_members (
    id           UUID        PRIMARY KEY,
    version      BIGINT      NOT NULL,
    workspace_id UUID        NOT NULL REFERENCES workspace.workspaces (id) ON DELETE CASCADE,
    user_id      UUID        NOT NULL REFERENCES identity.users (id),
    role         VARCHAR(20) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_workspace_members UNIQUE (workspace_id, user_id),
    CONSTRAINT ck_workspace_members_role CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER', 'VIEWER'))
);

CREATE INDEX ix_workspace_members_user ON workspace.workspace_members (user_id);

-- Exatamente um OWNER por espaço.
CREATE UNIQUE INDEX uk_workspace_members_one_owner
    ON workspace.workspace_members (workspace_id) WHERE role = 'OWNER';

CREATE TABLE workspace.invitations (
    id                 UUID        PRIMARY KEY,
    version            BIGINT      NOT NULL,
    workspace_id       UUID        NOT NULL REFERENCES workspace.workspaces (id) ON DELETE CASCADE,
    invited_by_user_id UUID        NOT NULL REFERENCES identity.users (id),
    invitee_user_id    UUID        REFERENCES identity.users (id),
    token_hash         VARCHAR(64),
    role               VARCHAR(20) NOT NULL,
    status             VARCHAR(20) NOT NULL,
    expires_at         TIMESTAMPTZ NOT NULL,
    responded_at       TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_invitations_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_invitations_role CHECK (role IN ('ADMIN', 'MEMBER', 'VIEWER')),
    CONSTRAINT ck_invitations_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'REVOKED')),
    CONSTRAINT ck_invitations_target CHECK (invitee_user_id IS NOT NULL OR token_hash IS NOT NULL)
);

CREATE INDEX ix_invitations_invitee ON workspace.invitations (invitee_user_id) WHERE status = 'PENDING';

CREATE TABLE workspace.visibility_grants (
    id                   UUID        PRIMARY KEY,
    version              BIGINT      NOT NULL,
    workspace_id         UUID        NOT NULL REFERENCES workspace.workspaces (id) ON DELETE CASCADE,
    data_owner_user_id   UUID        NOT NULL REFERENCES identity.users (id),
    viewer_user_id       UUID        NOT NULL REFERENCES identity.users (id),
    requested_by_user_id UUID        NOT NULL REFERENCES identity.users (id),
    status               VARCHAR(20) NOT NULL,
    terms_version        VARCHAR(20),
    consented_at         TIMESTAMPTZ,
    revoked_at           TIMESTAMPTZ,
    responded_at         TIMESTAMPTZ,
    created_at           TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_visibility_grants_status CHECK (status IN ('PENDING_CONSENT', 'ACTIVE', 'DECLINED', 'REVOKED')),
    CONSTRAINT ck_visibility_grants_distinct_people CHECK (data_owner_user_id <> viewer_user_id),
    CONSTRAINT ck_visibility_grants_consent CHECK (status <> 'ACTIVE' OR (consented_at IS NOT NULL AND terms_version IS NOT NULL))
);

-- No máximo um pedido aberto (aguardando aceite ou ativo) por par de pessoas em cada família.
CREATE UNIQUE INDEX uk_visibility_grants_open_pair
    ON workspace.visibility_grants (workspace_id, data_owner_user_id, viewer_user_id)
    WHERE status IN ('PENDING_CONSENT', 'ACTIVE');
