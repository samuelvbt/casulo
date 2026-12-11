# ADR 0002: PostgreSQL com um schema por módulo e Flyway

- **Status:** aceito
- **Data:** 2026-12-11

## Contexto

Precisamos de um banco relacional com transações, constraints e boas consultas agregadas para os relatórios. Também queremos que a fronteira entre módulos seja visível no banco.

## Decisão

PostgreSQL. Cada módulo cria seu schema (`identity`, `workspace`, ...). O schema é versionado por migrations do Flyway; o Hibernate só valida (`ddl-auto: validate`).

## Consequências

O histórico do banco fica no git e é aplicado igual em todo ambiente. FKs entre schemas são aceitas enquanto tudo roda num processo só; se um módulo virar serviço, elas saem.
