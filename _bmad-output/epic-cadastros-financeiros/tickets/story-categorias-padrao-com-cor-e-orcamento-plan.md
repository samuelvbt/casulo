---
title: 'Categorias padrão com cor e orçamento'
type: feature
ticket: '1'
created: '2026-12-11'
status: built
baseline_revision: 'df3cbfb1aca6a09a7189e5fdc0f4cc9ef9f8f2eb'
route: full
route_source: auto
risk: high
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context: [docs/architecture.md, docs/adr/0002-postgresql-schema-por-modulo.md, docs/adr/0006-dinheiro-bigdecimal.md, docs/adr/0010-comunicacao-entre-modulos.md, docs/adr/0011-problem-details.md, backend/src/main/java/dev/samuelvbt/casulo/workspace/api/WorkspaceAccess.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/domain/WorkspacePermission.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/application/WorkspaceService.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/application/PersonalWorkspaceCreator.java]
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** REQ-01..REQ-15, INV-1, INV-2, INV-3

**Problem:** Não existe módulo `finance`, nem `Money`, nem categorias; os épicos 3 e 4 precisam de categorias com cor e orçamento em todo espaço.

**Approach:** Criar `Money` em `shared`, o evento `WorkspaceCreated` em `workspace`, e o módulo `finance` (schema, entidade `Category`, listener que copia as 16 padrão na mesma transação, CRUD com arquivamento) protegido por uma nova permissão OWNER/ADMIN.

## Boundaries & Constraints

**Always:** INV-1 (código em `finance`, tabelas no schema `finance`, espaço guardado só como `workspace_id` UUID, sem relacionamento JPA com outro módulo); INV-2 (orçamento é `Money`, `NUMERIC(19,2)` + moeda); INV-3 (não membro → 404 via `WorkspaceAccess`). Listener síncrono `@EventListener` na transação de criação do espaço (REQ-05). `CREATE_ENTRIES` continua só para lançamentos; rotas e respostas do épico 1 não mudam.

**Never:** apagar categoria (só arquivar); formas de pagamento, cartões, contas fixas, rendas (histórias 2–7); `@TransactionalEventListener`/async para a cópia; `float`/`double` para dinheiro.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| REQ-03, REQ-04 | Conta nova e família nova | cadastro; `POST /workspaces` | cada espaço lista 16 categorias, orçamento 0.00 BRL | — |
| REQ-05 | Cópia falha | exceção no listener | criação do espaço desfeita | rollback da transação |
| REQ-06 | Espaços do épico 1 | migration V3 sobre banco em V2 com espaços | cada espaço tem as 16 | — |
| REQ-08 | ADMIN cria | "Escola", `#123ABC`, 450.00 BRL | 201 + Location; aparece na lista | — |
| REQ-09, REQ-10 | OWNER edita e arquiva | orçamento 500.00; depois arquivar | 200; depois some da lista | — |
| REQ-11 | MEMBER/VIEWER escrevem | criar/editar/arquivar | 403 `PERMISSION_DENIED`; nada muda | — |
| REQ-12, INV-3 | Não membro | qualquer rota de categorias | 404 `WORKSPACE_NOT_FOUND` | — |
| REQ-02 | Moeda | `currency: "USD"` | 400 Problem Details | — |
| REQ-13 | Cor | `"azul"` | 400 `VALIDATION_FAILED` | — |
| REQ-14 | Orçamento | -1.00 ou 10.001 | 400 Problem Details | — |
| REQ-15 | Nome repetido | "mercado" com "Mercado" ativo | 409 `CATEGORY_NAME_TAKEN` | — |
| REQ-01 | Money | 0.10 + 0.20; BRL + USD | 0.30 exato; moedas diferentes recusadas | `IllegalArgumentException` |

</frozen-after-approval>

## Code Map

- `backend/src/main/java/dev/samuelvbt/casulo/shared/domain/` -- `BaseEntity` (id UUIDv7, version, created_at); `Money` vai aqui.
- `backend/src/main/java/dev/samuelvbt/casulo/shared/error/DomainException.java` + `GlobalExceptionHandler` -- reusar `badRequest/notFound/conflict`; validação de bean já vira 400 `VALIDATION_FAILED` com `errors`.
- `workspace/application/WorkspaceService.java` -- `createPersonalWorkspace` e `createFamily`: publicar `WorkspaceCreated` após salvar o OWNER (padrão `ApplicationEventPublisher` de `InvitationService`).
- `workspace/api/` -- eventos públicos do módulo (ex.: `InvitationCreated`); `WorkspaceAccess.requireMember/requirePermission` lançam 404/403.
- `workspace/domain/WorkspacePermission.java` -- adicionar a nova permissão; não tocar `CREATE_ENTRIES`.
- `backend/src/main/resources/db/migration/V2__create_workspace_schema.sql` -- estilo das migrations (version BIGINT, created_at TIMESTAMPTZ, constraints nomeadas).
- `backend/src/test/java/dev/samuelvbt/casulo/IntegrationTest.java`, `workspace/WorkspaceIntegrationTest.java` -- `registerVerifiedUser`, `createFamily`, `joinByLink`, `as(...)`, `json(...)`.
- `TestcontainersConfiguration` -- postgres:17-alpine (tem `gen_random_uuid()`).

## Tasks & Acceptance

**Execution:**
- [x] `backend/src/main/java/dev/samuelvbt/casulo/shared/domain/Money.java` -- record `(BigDecimal amount, Currency currency)`; recusa escala > 2 e normaliza para 2 casas; `plus` recusa moedas diferentes; `brl(...)`, `zero(Currency)` -- REQ-01
- [x] `backend/src/main/java/dev/samuelvbt/casulo/shared/web/MoneyPayload.java` -- record JSON `{amount, currency}` com `@NotNull`; `toMoney()` lança `badRequest("UNSUPPORTED_CURRENCY")` se ≠ BRL e `badRequest("INVALID_AMOUNT")` se > 2 casas; `from(Money)` para respostas -- REQ-02, REQ-14, reaproveitado pelas histórias seguintes
- [x] `workspace/api/WorkspaceCreated.java` + `WorkspaceService` -- record `(UUID workspaceId)`; publicar nos dois métodos de criação -- REQ-03
- [x] `workspace/domain/WorkspacePermission.java` -- `MANAGE_FAMILY_RECORDS` concedida a OWNER e ADMIN -- REQ-08..REQ-11
- [x] `backend/src/main/resources/db/migration/V3__create_finance_schema.sql` -- schema `finance`, tabela `categories` (id, version, workspace_id FK `workspace.workspaces` ON DELETE CASCADE, name VARCHAR(60), color CHAR(7), budget_amount NUMERIC(19,2) ≥ 0, budget_currency CHAR(3), archived_at, created_at, updated_at), índice único parcial `(workspace_id, lower(name)) WHERE archived_at IS NULL`; `INSERT ... SELECT` das 16 padrão para cada espaço existente -- REQ-06, REQ-15
- [x] `finance/domain/Category.java`, `CategoryRepository.java`, `DefaultCategories.java` -- entidade com `getMonthlyBudget(): Money`, `rename/recolor/changeBudget/archive`; orçamento negativo → `badRequest("NEGATIVE_BUDGET")`; lista das 16 (nome, cor) -- INV-1, INV-2
- [x] `finance/application/CategoryService.java`, `DefaultCategoriesSeeder.java` -- list (requireMember), create/update/archive (requirePermission); nome duplicado ativo (case-insensitive) → 409; categoria de outro espaço ou arquivada → 404 `CATEGORY_NOT_FOUND`; seeder `@EventListener` em `WorkspaceCreated` -- REQ-04, REQ-05, REQ-07..REQ-15
- [x] `finance/web/CategoryController.java`, `CategoryRequests.java` -- `GET/POST /api/v1/workspaces/{id}/categories`, `PUT .../{categoryId}`, `POST .../{categoryId}/archive` (204); cor `@Pattern("^#[0-9A-Fa-f]{6}$")`, nome `@NotBlank @Size(max=60)`, orçamento `@NotNull @Valid MoneyPayload`
- [x] Testes: `shared/MoneyTest.java` (unit); `finance/CategoryFlowIT.java` (linhas da matriz); `finance/FinanceMigrationIT.java` (Flyway em banco novo no mesmo container: migrate até V2, insere usuário+espaço, migrate total, 16 categorias)

**Acceptance Criteria:**
- REQ-07: WHEN um VIEWER pede a lista, the system shall devolver 200 com as categorias ativas (`id`, `name`, `color`, `monthlyBudget{amount,currency}`).
- INV-1: The `finance` entities shall ter `workspaceId` como `UUID` simples, sem `@ManyToOne`/`@OneToMany` para outro módulo.

## Implementation Notes

## Plan Change Log

## Review Triage Log

Pass 1 (quick): high 0, medium 0, low 3, false 2, maybe-false 0. Nothing to patch.

| Finding | Verdict | Route | Evidence |
|---|---|---|---|
| A 409 race between two simultaneous creates returns `DATA_CONFLICT` instead of `CATEGORY_NAME_TAKEN` | low | rejected | Real but needs two identical requests at the same instant; the status is still 409 and the DB index guarantees uniqueness. The fix would add mapping by constraint name (a new branch). |
| Rollback test is brittle / could get a 500 | low | rejected | In the real run MockMvc rethrew the exception and the test passed; rollback is proven by the family missing from the list. Improving it would add complexity with no gain. |
| `updated_at` uses `Instant.now()` instead of the `Clock` | false | rejected | Same pattern as `Workspace.touchUpdatedAt` from epic 1; it does not break the module's convention. |
| `FinanceMigrationIT` leaves an extra database behind | low | rejected | The Testcontainers container is thrown away at the end of the run; no persistent effect. |
| `WorkspaceIntegrationTest` became `public` | false | rejected | Test-only, no named harm; needed to reuse `createFamily`/`joinByLink`. |

## Design Notes

- Lista padrão duplicada em `DefaultCategories` (Java) e na V3 (SQL): migrations são imutáveis, então a V3 congela a lista daquele momento; o Java é a fonte para espaços novos. Comentário em ambos.
- Cópia síncrona: `RegistrationService` → `UserRegistered` → `PersonalWorkspaceCreator` → `WorkspaceCreated` → seeder, tudo numa transação; falha desfaz conta + espaço.
- Moeda é validada no `MoneyPayload` (borda da API), não no `Money`, para que multimoeda continue possível (ADR 0006).
- Edição é `PUT` com os três campos (sem semântica parcial); cor gravada em maiúsculas.
- Lista ordenada por nome.

## Verification

**Commands:**
- `cd backend && .\mvnw.cmd verify` -- expected: BUILD SUCCESS; os 32 testes do épico 1 continuam verdes, mais `MoneyTest`, `CategoryFlowIT` e `FinanceMigrationIT` (Docker ligado). Condição do Samuel na aprovação.
