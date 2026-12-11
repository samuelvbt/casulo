# ADR 0006: Dinheiro como BigDecimal e NUMERIC

- **Status:** aceito
- **Data:** 2026-12-11

## Contexto

`float` e `double` não representam centavos com exatidão (0,1 + 0,2 ≠ 0,3).

## Decisão

Valores em `BigDecimal` no Java e `NUMERIC(19,2)` no banco, sempre acompanhados da moeda (BRL por enquanto).

## Consequências

Contas exatas. Multimoeda fica possível no futuro sem migração de dados.
