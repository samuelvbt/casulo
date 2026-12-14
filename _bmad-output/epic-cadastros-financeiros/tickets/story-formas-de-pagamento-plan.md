---
title: 'Formas de pagamento'
type: feature
ticket: '2'
created: '2026-12-14'
status: built
baseline_revision: '3b36ad98a53ce63ae6cc4e759dac5b418f893f3f'
route: full
route_source: auto
risk: medium
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context: [docs/architecture.md, docs/adr/0002-postgresql-schema-por-modulo.md, docs/adr/0010-comunicacao-entre-modulos.md, docs/adr/0011-problem-details.md, backend/src/main/java/dev/samuelvbt/casulo/workspace/api/WorkspaceAccess.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/domain/WorkspacePermission.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/application/WorkspaceService.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/api/WorkspaceCreated.java, _bmad-output/epic-cadastros-financeiros/tickets/story-categorias-padrao-com-cor-e-orcamento.md]
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** REQ-01..REQ-19, INV-1, INV-3

**Problem:** O espaço não tem formas de pagamento; o épico 3 precisa escolher uma em cada lançamento, compartilhada (sem dono) ou individual (do membro).

**Approach:** Entidade `PaymentMethod` em `finance` (escopo `SHARED`/`INDIVIDUAL`, dono só no individual, tipo fixo), CRUD com arquivamento seguindo o padrão de categorias, e um evento `MembershipEnded` em `workspace` que `finance` escuta na mesma transação para arquivar as formas individuais de quem sai.

## Boundaries & Constraints

**Always:** INV-1 (código em `finance`, tabela `finance.payment_methods`, `workspaceId`/`ownerUserId` como UUID simples, sem relacionamento JPA); INV-3 (não membro → 404 via `WorkspaceAccess`). Compartilhada: escrita exige `MANAGE_FAMILY_RECORDS`. Individual: criar exige `CREATE_ENTRIES` (não-VIEWER); editar/arquivar só o dono, qualquer papel (OWNER/ADMIN de outra pessoa → 403). `MembershipEnded` publicado com `@EventListener` síncrono, na saída e na remoção, antes de apagar o membro; falha desfaz a saída. Rotas e respostas de categorias e do épico 1 não mudam.

**Never:** apagar forma de pagamento; tipo `CREDIT_CARD` (história 3) ou benefício (história 7); "quem pagou" (épico 3); `@TransactionalEventListener`/async.

**Decisions (2026-12-14, aprovação):** o corpo do `PUT` de edição tem só `name`, sem campo `type` (substitui o 400 de REQ-15: o tipo é imutável por não existir no contrato); o evento chama-se `MembershipEnded` (cobre sair e ser removido; REQ-16 o chama `MemberLeft`).

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| REQ-03 | ADMIN cria compartilhada | "Pix conta conjunta", `PIX`, `SHARED` | 201 + Location; listada com `ownerUserId: null` | — |
| REQ-04, REQ-05 | MEMBER cria individual com outro dono no corpo | "Débito Nubank", `DEBIT`, `INDIVIDUAL`, `ownerUserId` de outro | 201; dono = MEMBER que chamou | — |
| REQ-06 | VIEWER lista | — | 200; ativas compartilhadas e individuais (`id,name,type,scope,ownerUserId`) | — |
| REQ-07, REQ-08, REQ-09 | OWNER renomeia compartilhada; MEMBER arquiva a própria | `PUT`; `POST .../archive` | 200; 204 e some da lista | — |
| REQ-10 | MEMBER/VIEWER escrevem compartilhada | criar/editar/arquivar | 403 `PERMISSION_DENIED`; nada muda | — |
| REQ-11 | OWNER arquiva/edita individual do MEMBER | — | 403 `NOT_PAYMENT_METHOD_OWNER`; continua ativa | — |
| REQ-12 | VIEWER cria individual | — | 403 `PERMISSION_DENIED` | — |
| REQ-13, INV-3 | Não membro | qualquer rota | 404 `WORKSPACE_NOT_FOUND` | — |
| REQ-01, REQ-02 | Tipo inválido | `CREDIT_CARD` | 400 Problem Details | — |
| REQ-15 | Edição envia `type` | `{name, type: CASH}` numa `PIX` | contrato de edição só tem `name`; `type` é ignorado, 200 e tipo continua `PIX` | — |
| REQ-14 | Nome repetido | "débito nubank" com "Débito Nubank" ativo do mesmo dono; outro MEMBER usa o mesmo nome | 409 `PAYMENT_METHOD_NAME_TAKEN`; 201 para o outro | — |
| REQ-16, REQ-17, REQ-19 | MEMBER com débito na família e Pix no pessoal sai | `DELETE .../members/{self}` | débito some da família; Pix pessoal e compartilhadas ficam | falha no listener desfaz a saída |
| REQ-16, REQ-17 | OWNER remove MEMBER | `DELETE .../members/{id}` | forma do MEMBER some da lista | — |
| REQ-18 | Após arquivamento automático | consulta por id no repositório | registro existe, `archivedAt` preenchido, mesmo id | — |

</frozen-after-approval>

## Code Map

- `finance/domain/Category.java`, `CategoryRepository.java`, `application/CategoryService.java`, `CategoryView.java`, `web/CategoryController.java`, `CategoryRequests.java` -- padrão a copiar (entidade com `archive(Instant)`, `updated_at` em `@PrePersist/@PreUpdate`, `findActive` → 404, `ensureNameFree`, `categories.flush()` no update). Não alterar.
- `finance/application/DefaultCategoriesSeeder.java` -- modelo de listener `@EventListener` síncrono.
- `workspace/application/WorkspaceService.removeMember` -- único caminho de saída e remoção; publicar `MembershipEnded(workspaceId, userId)` com o `events` já injetado, depois de `revokeGrantsInvolving` e antes de `members.delete`.
- `workspace/api/WorkspaceCreated.java` -- modelo de record de evento público.
- `WorkspacePermission` -- reusar `MANAGE_FAMILY_RECORDS` e `CREATE_ENTRIES`; não adicionar permissão.
- `shared/error/DomainException` (`badRequest/forbidden/notFound/conflict`); `GlobalExceptionHandler` estende `ResponseEntityExceptionHandler`, então enum inválido no JSON já vira 400 Problem Details. Campos desconhecidos (`ownerUserId`) são ignorados pelo Jackson.
- `db/migration/V3__create_finance_schema.sql` -- estilo; nova `V4`. Postgres 17 (aceita `NULLS NOT DISTINCT`).
- Testes: `finance/CategoryFlowIT.java` (helpers `create`, `idOf`, `personalWorkspaceOf`), `workspace/WorkspaceIntegrationTest` (`createFamily`, `joinByLink`), `IntegrationTest` (`registerVerifiedUser`, `as`, `json`).

## Tasks & Acceptance

**Execution:**
- [x] `backend/src/main/resources/db/migration/V4__create_payment_methods.sql` -- tabela `finance.payment_methods` (id, version, workspace_id FK `workspace.workspaces` ON DELETE CASCADE, owner_user_id UUID NULL FK `identity.users`, name VARCHAR(60), type VARCHAR(20) CHECK IN (PIX,DEBIT,CASH,TRANSFER), scope VARCHAR(20) CHECK, CHECK `(scope='SHARED') = (owner_user_id IS NULL)`, archived_at, created_at, updated_at); índice único `(workspace_id, owner_user_id, lower(name)) NULLS NOT DISTINCT WHERE archived_at IS NULL` -- REQ-14, REQ-18
- [x] `finance/domain/PaymentMethodType.java`, `PaymentMethodScope.java`, `PaymentMethod.java`, `PaymentMethodRepository.java` -- enums; entidade com fábricas `shared(...)`/`individual(..., owner)`, `rename`, `archive`, `isOwnedBy`; queries de ativas por espaço (ordenadas por nome), ativa por id+espaço, por nome+escopo+dono, e ativas individuais por espaço+dono -- INV-1
- [x] `finance/application/PaymentMethodService.java`, `PaymentMethodView.java` -- list/create/update/archive com as regras de autorização acima; `archiveIndividualOf(workspaceId, userId)` -- REQ-03..REQ-15, REQ-17
- [x] `workspace/api/MembershipEnded.java` + `WorkspaceService.removeMember` -- publicar o evento -- REQ-16
- [x] `finance/application/MembershipEndedPaymentMethodsArchiver.java` -- `@EventListener` chama `archiveIndividualOf` -- REQ-17, REQ-19
- [x] `finance/web/PaymentMethodController.java`, `PaymentMethodRequests.java` -- `GET/POST /api/v1/workspaces/{id}/payment-methods`, `PUT .../{paymentMethodId}` (corpo `{name}`), `POST .../{paymentMethodId}/archive` (204); `name @NotBlank @Size(max=60)`, `type`/`scope @NotNull` na criação
- [x] `backend/src/test/java/dev/samuelvbt/casulo/finance/PaymentMethodFlowIT.java` -- uma prova por linha da matriz, mais saída de membro sem formas continuando a funcionar (200/204)

**Acceptance Criteria:**
- INV-1: The `PaymentMethod` entity shall guardar `workspaceId` e `ownerUserId` como `UUID`, sem `@ManyToOne`/`@OneToMany`.
- REQ-17: WHEN um membro sem formas de pagamento sai da família, the system shall concluir a saída normalmente.
- Os testes existentes de categorias e do épico 1 shall continuar verdes.

## Implementation Notes

## Plan Change Log

## Review Triage Log

Pass 1 (quick): high 0, medium 0, low 4, false 1, maybe-false 0. One patch applied.

| Finding | Verdict | Route | Evidence |
|---|---|---|---|
| Rollback test has a no-op assertion (`not(hasItem("x"))`), accepts any exception, proves membership only indirectly | low | patch | Replaced with `hasRootCauseMessage("falha simulada")` and a check that the member is still in `GET /workspaces/{id}`; full verify green. |
| `@MockitoSpyBean` creates a separate Spring context, slower verify | low | rejected | Same pattern as `CategoryFlowIT`; only build time, no behavior harm. |
| `create` calls `requirePermission` without `requireMember` first | false | rejected | `requirePermission` already throws 404 `WORKSPACE_NOT_FOUND` for non-members; test `naoMembroRecebe404EmTodasAsRotas` proves it. |
| Concurrent duplicate create returns generic 409 instead of `PAYMENT_METHOD_NAME_TAKEN` | low | rejected | Needs two identical simultaneous requests; still 409 and the index guarantees uniqueness; same decision as story 1. |
| `owner_user_id` FK to `identity.users` without `ON DELETE` | low | rejected | Plan asked for the FK; no account deletion exists today; the choice belongs to whichever story adds account deletion. |

## Design Notes

- Repetição com `CategoryService` (findActive, ensureNameFree, arquivar): manter repetida; duas ocorrências com regras diferentes (escopo/dono) não justificam abstração. Reavaliar quando a terceira (cartões, história 3) chegar.
- Edição: `PUT` só com `name`. Tipo, escopo e dono nunca mudam.
- Autorização de edição/arquivo: primeiro `requireMember` (404), depois carregar a forma (404 `PAYMENT_METHOD_NOT_FOUND`), depois `SHARED` → `requirePermission(MANAGE_FAMILY_RECORDS)`; `INDIVIDUAL` → dono ou 403.
- Unicidade checada no serviço (409 com código) e garantida pelo índice.

## Verification

**Commands:**
- `cd backend && .\mvnw.cmd verify` -- condição do Samuel na aprovação; expected: BUILD SUCCESS com Docker ligado; `PaymentMethodFlowIT` novo verde, `CategoryFlowIT`, `FinanceMigrationIT`, `FamilyFlowIT` e demais continuam verdes.
