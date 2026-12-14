---
id: 3
type: story
title: "Cartões com fechamento e vencimento"
parent: epic-cadastros-financeiros
invariants: [INV-1, INV-3, INV-4]
context: [docs/architecture.md, docs/adr/0007-datas.md, docs/adr/0011-problem-details.md, backend/src/main/java/dev/samuelvbt/casulo/workspace/api/WorkspaceAccess.java, _bmad-output/epic-cadastros-financeiros/tickets/story-formas-de-pagamento.md]
after: [2]
refined: true
hitl: false
risk: medium
---

# Cartões com fechamento e vencimento

## Description

Cada pessoa cadastra os próprios cartões de crédito como formas de pagamento individuais, com dia de fechamento e de vencimento. O backend responde em qual fatura cai uma compra feita numa data. O épico 3 usa essa resposta para contar a compra no mês da fatura.

## Requirements

- **REQ-01 — Tipo cartão:** A API shall aceitar o tipo `CREDIT_CARD` nas formas de pagamento.
- **REQ-02 — Só individual:** IF uma forma `CREDIT_CARD` é criada como compartilhada, THEN a API shall responder 400 em Problem Details.
- **REQ-03 — Criar cartão:** WHEN OWNER, ADMIN ou MEMBER cria um cartão com nome e dias, a API shall salvá-lo com quem chama como dono e responder 201.
- **REQ-04 — Dias obrigatórios:** IF um cartão é criado sem dia de fechamento ou sem dia de vencimento, THEN a API shall responder 400.
- **REQ-05 — Dias válidos:** IF o dia de fechamento ou de vencimento está fora de 1 a 31, THEN a API shall responder 400.
- **REQ-06 — Listar:** WHEN um membro pede as formas de pagamento do espaço, a API shall devolver os cartões ativos com dia de fechamento e dia de vencimento.
- **REQ-07 — Editar dias:** WHEN o dono altera o nome ou os dias do próprio cartão, a API shall salvar e responder 200.
- **REQ-08 — Edição de outra pessoa:** IF alguém que não é o dono tenta editar ou arquivar um cartão, THEN a API shall responder 403 sem alterar nada.
- **REQ-09 — Fatura da compra:** WHEN um membro consulta a fatura de uma compra num cartão numa data, a API shall responder fechamento, vencimento e mês da fatura.
- **REQ-10 — Antes do fechamento:** WHEN a data da compra é anterior ao dia de fechamento do mês, a API shall usar o fechamento desse mesmo mês.
- **REQ-11 — No dia do fechamento:** WHEN a data da compra é o dia de fechamento ou posterior, a API shall usar o fechamento do mês seguinte.
- **REQ-12 — Vencimento:** A API shall usar como vencimento a primeira data com o dia de vencimento posterior à data de fechamento.
- **REQ-13 — Mês da fatura:** A API shall responder como mês da fatura o mês do vencimento.
- **REQ-14 — Mês curto:** IF o dia de fechamento ou de vencimento não existe no mês, THEN a API shall usar o último dia desse mês.
- **REQ-15 — Fatura de outra forma:** IF a forma consultada não é um cartão, THEN a API shall responder 400.
- **REQ-16 — Forma inexistente:** IF o cartão consultado não existe no espaço ou está arquivado, THEN a API shall responder 404.
- **REQ-17 — Não membro:** IF quem chama não é membro do espaço, THEN a API shall responder 404.

## Invariants & Boundaries

- Binding invariants: `INV-1` (módulo e schema), `INV-3` (autorização), `INV-4` (nomes e datas)
- Must not change: as rotas e respostas de formas de pagamento da história 2 para os tipos `PIX`, `DEBIT`, `CASH` e `TRANSFER`.
- Herdado da história 2, sem mudança: nome único por dono (409), VIEWER não cria (403), arquivamento manual e o arquivamento automático por `MembershipEnded`.
- Out of scope: lançamentos e o mês da fatura aplicado a eles (épico 3); parcelamentos (história 5); limite do cartão; faturas pagas e valores de fatura (épicos 3 e 4).

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| REQ-01, REQ-03 | MEMBER cria "Nubank", `CREDIT_CARD`, individual, fecha 5, vence 15 | 201; listado com dono = MEMBER, fechamento 5, vencimento 15 | Teste de integração |
| REQ-02 | ADMIN cria `CREDIT_CARD` compartilhado | 400 em Problem Details | Teste negativo |
| REQ-04, REQ-05 | Cartão sem vencimento; cartão com fechamento 0; com vencimento 32 | 400 em cada caso | Teste negativo |
| REQ-06 | VIEWER lista | 200; vê o cartão com os dois dias | Teste de integração |
| REQ-07 | Dono muda o fechamento de 5 para 10 | 200; a fatura de uma compra em 07/03 passa a fechar em 10/03 | Teste de integração |
| REQ-08 | OWNER tenta editar o cartão do MEMBER | 403; dias inalterados | Teste negativo |
| REQ-09, REQ-10, REQ-12, REQ-13 | Fecha 5, vence 15; compra em 04/03/2027 | Fecha 05/03/2027, vence 15/03/2027, mês 2027-03 | Teste unitário da regra |
| REQ-11 | Mesmo cartão; compra em 05/03/2027 | Fecha 05/04/2027, vence 15/04/2027, mês 2027-04 | Teste unitário da regra |
| REQ-12, REQ-13 | Fecha 28, vence 5; compra em 10/03/2027 | Fecha 28/03/2027, vence 05/04/2027, mês 2027-04 | Teste unitário da regra |
| REQ-12, REQ-13 | Fecha 28, vence 5; compra em 29/12/2026 | Fecha 28/01/2027, vence 05/02/2027, mês 2027-02 | Teste unitário da regra |
| REQ-14 | Fecha 31, vence 10; compra em 15/02/2027 | Fecha 28/02/2027, vence 10/03/2027, mês 2027-03 | Teste unitário da regra |
| REQ-11, REQ-14 | Fecha 31, vence 10; compra em 28/02/2027 | Fecha 31/03/2027, vence 10/04/2027, mês 2027-04 | Teste unitário da regra |
| REQ-09 | Pela API: fecha 5, vence 15; compra em 04/03/2027 | 200 com fecha 05/03/2027, vence 15/03/2027, mês 2027-03 | Teste de integração |
| REQ-15 | Consulta de fatura numa forma `PIX` | 400 | Teste negativo |
| REQ-16 | Consulta num cartão arquivado | 404 | Teste negativo |
| REQ-17 | Pessoa de fora consulta a fatura | 404 | Teste negativo |

Verify: Pelo Swagger, um MEMBER cria o cartão "Nubank" que fecha dia 5 e vence dia 15. Uma compra em 04/03 cai na fatura de março, e uma em 05/03 cai na de abril.

## References

- parent — _bmad-output/epic-cadastros-financeiros/epic-cadastros-financeiros.md, section Notes
- sibling — _bmad-output/epic-cadastros-financeiros/tickets/story-formas-de-pagamento.md, section Requirements
- brief — docs/product-brief.md, section Addendum › Modelo de domínio da planilha atual
- architecture — docs/adr/0007-datas.md

## Notes

- Decision (2026-12-14): uma compra feita no próprio dia de fechamento cai na fatura seguinte (REQ-11).
- Decision (2026-12-14): o mês da fatura é o mês do vencimento (REQ-13); a fatura que fecha em 28/03 e vence em 05/04 é a de abril.
- Decision (2026-12-14): dias de 1 a 31; num mês sem esse dia, vale o último dia do mês (REQ-14).
- Decision (2026-12-14): todo cartão é individual, sem cartão compartilhado (REQ-02); o dono pode editar fechamento e vencimento (REQ-07).
- Decision (2026-12-14): numa forma que não é cartão, dias de fechamento e vencimento enviados são ignorados, como o dono em REQ-05 da história 2.
- Decision (2026-12-14): mudar os dias afeta só as consultas feitas depois; não há lançamentos para recalcular até o épico 3. Ver a decisão do épico sobre o mês da fatura gravado no lançamento.
- Decision (2026-12-14): a regra da fatura (REQ-10 a REQ-14) fica numa classe de domínio pura, sem Spring e sem banco, com teste unitário para cada caso de cálculo da verificação; os demais casos ficam em teste de integração.
- Risco médio: uma regra de fatura errada desloca gastos de mês em todos os relatórios dos épicos 3 e 4.
