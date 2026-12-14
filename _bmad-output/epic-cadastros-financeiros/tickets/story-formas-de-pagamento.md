---
id: 2
type: story
title: "Formas de pagamento"
parent: epic-cadastros-financeiros
invariants: [INV-1, INV-3]
context: [docs/architecture.md, docs/adr/0002-postgresql-schema-por-modulo.md, docs/adr/0010-comunicacao-entre-modulos.md, docs/adr/0011-problem-details.md, backend/src/main/java/dev/samuelvbt/casulo/workspace/api/WorkspaceAccess.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/domain/WorkspacePermission.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/application/WorkspaceService.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/api/WorkspaceCreated.java, _bmad-output/epic-cadastros-financeiros/tickets/story-categorias-padrao-com-cor-e-orcamento.md]
after: [1]
refined: true
hitl: false
risk: medium
---

# Formas de pagamento

## Description

Um espaço tem formas de pagamento compartilhadas, sem dono, mantidas por OWNER e ADMIN, e formas individuais, cujo dono é quem as cadastrou e que só ele mantém. Os tipos são Pix, débito, dinheiro e transferência/boleto; cartão de crédito chega na história 3 e benefício na 7.

## Requirements

- **REQ-01 — Tipos:** A API shall aceitar os tipos `PIX`, `DEBIT`, `CASH` e `TRANSFER` nesta história.
- **REQ-02 — Tipo inválido:** IF o tipo enviado não é um dos aceitos, THEN a API shall responder 400 em Problem Details.
- **REQ-03 — Criar compartilhada:** WHEN OWNER ou ADMIN cria uma forma compartilhada com nome e tipo, a API shall salvá-la sem dono e responder 201.
- **REQ-04 — Criar individual:** WHEN OWNER, ADMIN ou MEMBER cria uma forma individual com nome e tipo, a API shall salvá-la com quem chama como dono e responder 201.
- **REQ-05 — Dono não informado:** IF a requisição de criação traz um dono, THEN a API shall ignorá-lo e usar a regra de REQ-03 ou REQ-04.
- **REQ-06 — Listar:** WHEN um membro de qualquer papel pede as formas de pagamento do espaço, a API shall devolver as ativas com nome, tipo, escopo e dono.
- **REQ-07 — Editar compartilhada:** WHEN OWNER ou ADMIN altera o nome de uma forma compartilhada, a API shall salvar e responder 200.
- **REQ-08 — Editar individual:** WHEN o dono altera o nome da própria forma individual, a API shall salvar e responder 200.
- **REQ-09 — Arquivar:** WHEN quem pode editar uma forma a arquiva, a API shall deixar de listá-la entre as ativas, sem apagá-la.
- **REQ-10 — Compartilhada sem papel:** IF MEMBER ou VIEWER tenta criar, editar ou arquivar uma forma compartilhada, THEN a API shall responder 403 sem alterar nada.
- **REQ-11 — Individual de outra pessoa:** IF alguém que não é o dono tenta editar ou arquivar uma forma individual, THEN a API shall responder 403 sem alterar nada.
- **REQ-12 — VIEWER:** IF um VIEWER tenta criar uma forma individual, THEN a API shall responder 403.
- **REQ-13 — Não membro:** IF quem chama não é membro do espaço, THEN a API shall responder 404.
- **REQ-14 — Nome repetido:** IF já existe forma ativa com o mesmo nome no mesmo escopo e dono, sem diferença de maiúsculas, THEN a API shall responder 409.
- **REQ-15 — Tipo fixo:** IF uma edição envia um `type`, THEN a API shall ignorá-lo, manter o tipo original e responder 200.
- **REQ-16 — Evento de saída:** WHEN um membro sai ou é removido de um espaço, `workspace` shall publicar `MembershipEnded` com os ids do espaço e da pessoa.
- **REQ-17 — Arquivamento automático:** WHEN `finance` recebe `MembershipEnded`, ele shall arquivar as formas individuais ativas daquela pessoa naquele espaço.
- **REQ-18 — Registro preservado:** O arquivamento automático shall manter o registro da forma, com o mesmo id, para que lançamentos antigos continuem apontando para ela.
- **REQ-19 — Outros espaços:** WHEN `finance` arquiva por `MembershipEnded`, ele shall manter ativas as formas da pessoa em outros espaços e as compartilhadas.

## Invariants & Boundaries

- Binding invariants: `INV-1` (módulo e schema), `INV-3` (autorização)
- Must not change: as rotas e respostas de categorias (história 1) e do épico 1.
- Touch point: `workspace` ganha o evento `MembershipEnded`, publicado tanto na saída quanto na remoção; owner: épico 1.
- Out of scope: cartão de crédito com fechamento e vencimento (história 3), benefício VA/VR (história 7), "quem pagou" no lançamento (épico 3).

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| REQ-03 | ADMIN cria "Pix conta conjunta", `PIX`, compartilhada | 201; listada sem dono | Teste de integração |
| REQ-04, REQ-05 | MEMBER cria "Débito Nubank", `DEBIT`, individual, enviando outro membro como dono | 201; dono é o MEMBER que chamou | Teste de integração |
| REQ-06 | VIEWER pede a lista | 200; vê compartilhadas e individuais ativas | Teste de integração |
| REQ-07, REQ-08, REQ-09 | OWNER renomeia a compartilhada; MEMBER arquiva a própria | 200; a arquivada some da lista | Teste de integração |
| REQ-10 | MEMBER tenta criar compartilhada | 403; lista inalterada | Teste negativo |
| REQ-11 | OWNER tenta arquivar a individual do MEMBER | 403; continua ativa | Teste negativo |
| REQ-12 | VIEWER cria individual | 403 | Teste negativo |
| REQ-13 | Pessoa de fora pede a lista | 404 | Teste negativo |
| REQ-02 | Tipo `CREDIT_CARD` | 400 em Problem Details | Teste negativo |
| REQ-15 | Edição de uma `PIX` enviando `type: CASH` | 200; o tipo continua `PIX` | Teste de integração |
| REQ-14 | MEMBER cria "débito nubank" já tendo "Débito Nubank"; outro MEMBER cria o mesmo nome | 409 para o primeiro; 201 para o segundo | Teste negativo |
| REQ-16, REQ-17, REQ-19 | MEMBER com "Débito Nubank" na família e um Pix no espaço pessoal sai da família | Na família, o débito some da lista de ativas; o Pix pessoal e as compartilhadas continuam | Teste de integração |
| REQ-16, REQ-17 | OWNER remove um MEMBER que tem uma forma individual | A forma do MEMBER some da lista de ativas | Teste de integração |
| REQ-18 | Depois do arquivamento automático, consultar a forma pelo id no banco | Registro existe, arquivado, mesmo id | Teste de integração |

Verify: Pelo Swagger, numa família, o OWNER cria um Pix compartilhado, um MEMBER cria o próprio débito, e o OWNER recebe 403 ao tentar arquivar o débito do MEMBER.

## References

- parent — _bmad-output/epic-cadastros-financeiros/epic-cadastros-financeiros.md, section Notes (decisões de 2026-12-11 e 2026-12-14)
- brief — docs/product-brief.md, section Addendum › Modelo de domínio da planilha atual
- architecture — docs/adr/0011-problem-details.md

## Notes

- Decision (2026-12-14): forma compartilhada não tem dono; o "quem pagou" é escolhido em cada lançamento (épico 3). Muda a descrição original da entrada, que previa dono para todas.
- Decision (2026-12-14): OWNER e ADMIN não editam nem arquivam formas individuais de outras pessoas; só o dono.
- Decision (2026-12-14): tipos desta história: Pix, débito, dinheiro e transferência/boleto.
- Decision (2026-12-14): VIEWER não cadastra formas de pagamento; só consulta.
- Decision (2026-12-14): risco médio, porque a história altera o fluxo de saída do épico 1.
- Check além dos critérios: confirmar que sair ou ser removido de uma família continua funcionando quando o membro não tem formas de pagamento.
- Decision (2026-12-14): quando um membro sai da família ou é removido, as formas individuais dele naquele espaço são arquivadas automaticamente; os lançamentos antigos continuam apontando para elas (REQ-16 a REQ-19).
- Decision (2026-12-14): o arquivamento automático roda na mesma transação da saída, como a cópia das categorias na história 1; se falhar, a saída é desfeita.
- Decision (2026-12-14): todos os membros, VIEWER inclusive, veem todas as formas ativas do espaço, compartilhadas e individuais (REQ-06), porque o lançamento do épico 3 precisa escolhê-las.
- Decision (2026-12-14): o nome é único entre as ativas do mesmo escopo e dono (REQ-14); duas pessoas podem ter "Pix" cada uma.
- Decision (2026-12-14): o tipo não muda depois de criado (REQ-15); para trocar, arquiva-se e cria-se outra.
- Decision (2026-12-14): o `PUT` de edição só tem `name`; um `type` enviado é ignorado e a resposta é 200 (REQ-15 deixa de pedir 400), como aprovado no plano da história.
- Decision (2026-12-14): o evento de saída chama-se `MembershipEnded` (REQ-16), porque cobre tanto sair quanto ser removido.
