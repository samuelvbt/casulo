-- Módulo finance: cadastros financeiros de cada espaço. Começa pelas categorias.
CREATE SCHEMA IF NOT EXISTS finance;

CREATE TABLE finance.categories (
    id              UUID          PRIMARY KEY,
    version         BIGINT        NOT NULL,
    workspace_id    UUID          NOT NULL REFERENCES workspace.workspaces (id) ON DELETE CASCADE,
    name            VARCHAR(60)   NOT NULL,
    color           CHAR(7)       NOT NULL,
    budget_amount   NUMERIC(19,2) NOT NULL,
    budget_currency CHAR(3)       NOT NULL,
    archived_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ   NOT NULL,
    updated_at      TIMESTAMPTZ   NOT NULL,
    CONSTRAINT ck_categories_color CHECK (color ~ '^#[0-9A-F]{6}$'),
    CONSTRAINT ck_categories_budget_not_negative CHECK (budget_amount >= 0)
);

-- Nome único (sem diferenciar maiúsculas) entre as categorias ativas de cada espaço.
CREATE UNIQUE INDEX uk_categories_active_name
    ON finance.categories (workspace_id, lower(name)) WHERE archived_at IS NULL;

-- Categorias padrão para os espaços que já existiam antes deste módulo.
-- Esta lista é uma foto do momento da migration (migrations são imutáveis);
-- para espaços novos, a fonte é dev.samuelvbt.casulo.finance.domain.DefaultCategories.
INSERT INTO finance.categories
    (id, version, workspace_id, name, color, budget_amount, budget_currency, archived_at, created_at, updated_at)
SELECT gen_random_uuid(), 0, w.id, d.name, d.color, 0.00, 'BRL', NULL, now(), now()
FROM workspace.workspaces w
CROSS JOIN (VALUES
    ('Moradia', '#3E8E4A'),
    ('Contas da casa', '#2E7D8C'),
    ('Mercado', '#B5651D'),
    ('Alimentação fora/Delivery', '#C0563A'),
    ('Combustível', '#C9A227'),
    ('Transporte (outros)', '#8A7A2E'),
    ('Saúde/Farmácia', '#4F8FD6'),
    ('Casa & Manutenção', '#6B4FB8'),
    ('Lazer', '#A8457A'),
    ('Vestuário', '#7A5C9E'),
    ('Cuidados pessoais', '#D07A9E'),
    ('Assinaturas', '#5B7FA6'),
    ('Presentes', '#B84A4A'),
    ('Pets', '#7C9A3E'),
    ('Outros', '#7A7A7A'),
    ('Telefone/Celular', '#3FA7A0')
) AS d (name, color);
