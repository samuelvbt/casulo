# ADR 0007: Datas de negócio em LocalDate, auditoria em Instant

- **Status:** aceito
- **Data:** 2026-12-11

## Contexto

O mês de competência de um lançamento não pode mudar conforme o fuso de quem consulta.

## Decisão

Datas de negócio (data do gasto, vencimento) são `LocalDate`/`DATE`. Momentos técnicos (criação, aceite, expiração) são `Instant`/`TIMESTAMPTZ` em UTC.

## Consequências

Relatórios mensais estáveis. O app converte instantes para o fuso local só na exibição.
