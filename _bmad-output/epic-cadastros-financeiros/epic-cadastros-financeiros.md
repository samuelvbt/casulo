---
type: epic
title: "Cadastros financeiros: tudo que o mês precisa para ser previsto"
covers: []
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources: [docs/product-brief.md, docs/architecture.md, docs/adr/0005-entry-em-vez-de-transaction.md, docs/adr/0006-dinheiro-bigdecimal.md, docs/adr/0007-datas.md]
companions: []
after: []
refined: false
risk: medium
---

# Cadastros financeiros

## Description

Épico 2 da [arquitetura](../../docs/architecture.md#épicos-e-histórias): pela API, cada espaço (pessoal ou família) cadastra categorias, formas de pagamento, cartões, contas fixas, parcelamentos, rendas, descontos e benefícios (VA/VR). Com isso o mês e o ano passam a ser previsíveis para os épicos 3 e 4.

## Outcome

Uma família cadastra pela API tudo o que compõe o seu mês previsto, e o backend responde o que está previsto para qualquer mês.

## Invariants

- **INV-1 — Módulo e schema:** O código do épico shall viver no módulo `finance`, com tabelas no schema `finance`, sem relacionamentos JPA com outros módulos (ADR 0002, 0010).
- **INV-2 — Dinheiro:** Todo valor monetário shall ser `Money` (`BigDecimal` + moeda) em `NUMERIC(19,2)`, nunca `float` ou `double` (ADR 0006).
- **INV-3 — Autorização:** IF quem chama não é membro do espaço, THEN a API shall responder 404 via `WorkspaceAccess`.
- **INV-4 — Nomes e datas:** O lançamento shall chamar-se `Entry`; datas e meses de negócio shall ser `LocalDate`/`YearMonth` (ADR 0005, 0007).

## Done when

- Todas as histórias passam nos testes de integração (Testcontainers) e aparecem no Swagger.
- Para um espaço com cadastros completos, a API lista contas fixas, parcelas e rendas previstas de qualquer mês.
- Nenhum valor monetário trafega fora de `Money`.

## Boundaries

- Non-goal: lançamentos, "Paguei", confirmações, "a receber" e saldo do VA/VR (épico 3).
- Non-goal: resumo do mês, acerto e visão anual (épico 4); telas e onboarding (épico 5).
- Touch point: `WorkspaceAccess` / `WorkspacePermission` — permissão de cadastro; owner: épico 1 (`workspace`).
- Touch point: `shared` — nova classe `Money`.

## References

- architecture — docs/architecture.md, sections Módulos e responsabilidades; Épicos e histórias
- brief — docs/product-brief.md, section Addendum › Modelo de domínio da planilha atual

## Notes

- Decision (2026-12-11): fatiado em 7 histórias pequenas, uma por cadastro, cada uma de ponta a ponta (migration, domínio, API, permissão, teste), a pedido do Samuel para caber numa sessão de implementação e revisão.
- Decision (2026-12-11): a história 1 abre o caminho (módulo, schema, `Money`, permissão); 4 e 6 podem correr em paralelo ao ramo de cartões (2 → 3 → 5, 7).
- Decision (2026-12-11): cadastros da família (categorias, contas fixas da casa, formas de pagamento compartilhadas) são editados por OWNER e ADMIN; cadastros individuais (cartões, rendas, contas fixas individuais) só pela própria pessoa. MEMBER lança e cuida dos próprios cadastros; VIEWER só consulta.
- Decision (2026-12-11): as categorias padrão são copiadas para cada espaço quando ele é criado; `workspace` publica o evento `WorkspaceCreated` e `finance` o escuta. Lista na história 1.
- Decision (2026-12-11): conta fixa tem um responsável (quem paga) e uma divisão em percentuais entre membros escolhidos; padrão: igual entre todos. Na confirmação (épico 3), o centavo que sobra fica com o responsável.
- Decision (2026-12-11): no parcelamento, o centavo que sobra vai na primeira parcela (100,00 em 3x = 33,34 + 33,33 + 33,33).
- Decision (2026-12-11): rendas e descontos individuais são privados desde o cadastro: só a própria pessoa vê, ou quem tem compartilhamento ACTIVE (`WorkspaceAccess.canSeeIndividualDataOf`).
- Decision (2026-12-11): `Money` (value object `BigDecimal` + moeda) é criado em `shared` na história 1; a arquitetura foi corrigida para "Money: a criar no Épico 2". Resolve o conflito com o código do épico 1.
- Decision (2026-12-14): para o épico 3, cada lançamento no cartão guarda o mês da fatura calculado quando é criado; mudar os dias do cartão nunca move compras antigas (história 3, REQ-07).
