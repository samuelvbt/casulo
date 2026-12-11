-- Módulo identity: contas, verificação de e-mail e tokens de login.
CREATE SCHEMA IF NOT EXISTS identity;

CREATE TABLE identity.users (
    id                UUID         PRIMARY KEY,
    version           BIGINT       NOT NULL,
    name              VARCHAR(120) NOT NULL,
    email             VARCHAR(254) NOT NULL,
    password_hash     VARCHAR(100) NOT NULL,
    public_code       VARCHAR(6)   NOT NULL,
    email_verified_at TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL,
    updated_at        TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_public_code UNIQUE (public_code),
    CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email))
);

CREATE TABLE identity.email_verification_tokens (
    id         UUID        PRIMARY KEY,
    version    BIGINT      NOT NULL,
    user_id    UUID        NOT NULL REFERENCES identity.users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_email_verification_tokens_hash UNIQUE (token_hash)
);

CREATE INDEX ix_email_verification_tokens_user ON identity.email_verification_tokens (user_id);

CREATE TABLE identity.refresh_tokens (
    id             UUID        PRIMARY KEY,
    version        BIGINT      NOT NULL,
    user_id        UUID        NOT NULL REFERENCES identity.users (id) ON DELETE CASCADE,
    token_hash     VARCHAR(64) NOT NULL,
    family_id      UUID        NOT NULL,
    expires_at     TIMESTAMPTZ NOT NULL,
    revoked_at     TIMESTAMPTZ,
    replaced_by_id UUID,
    created_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash)
);

CREATE INDEX ix_refresh_tokens_family ON identity.refresh_tokens (family_id);
