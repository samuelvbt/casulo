---
id: 1
type: story
title: "Categorias padrão com cor e orçamento"
parent: epic-cadastros-financeiros
invariants: [INV-1, INV-2, INV-3]
context: [docs/architecture.md, docs/adr/0002-postgresql-schema-por-modulo.md, docs/adr/0006-dinheiro-bigdecimal.md, docs/adr/0010-comunicacao-entre-modulos.md, docs/adr/0011-problem-details.md, backend/src/main/java/dev/samuelvbt/casulo/workspace/api/WorkspaceAccess.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/domain/WorkspacePermission.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/application/WorkspaceService.java, backend/src/main/java/dev/samuelvbt/casulo/workspace/application/PersonalWorkspaceCreator.java]
after: []
refined: true
hitl: false
risk: high
---

# Categorias padrão com cor e orçamento

## Description

Todo espaço, pessoal ou família, nasce com as 16 categorias padrão, e OWNER e ADMIN mantêm as categorias com cor e orçamento mensal. É a primeira fatia do módulo `finance`: cria o schema, o `Money` e a permissão de cadastro que as próximas histórias reaproveitam.

## Requirements

- **REQ-01 — Money:** O módulo `shared` shall oferecer o value object `Money`, com valor `BigDecimal` de 2 casas e moeda.
- **REQ-02 — Moeda única:** IF uma requisição traz moeda diferente de BRL, THEN a API shall responder 400 em Problem Details.
- **REQ-03 — Evento:** WHEN um espaço pessoal ou família é criado, o módulo `workspace` shall publicar o evento `WorkspaceCreated` com o id do espaço.
- **REQ-04 — Cópia das padrão:** WHEN `finance` recebe `WorkspaceCreated`, ele shall criar no espaço as 16 categorias padrão da tabela abaixo, com orçamento R$ 0,00.
- **REQ-05 — Atomicidade:** IF a cópia das categorias falha, THEN a criação do espaço shall ser desfeita.
- **REQ-06 — Espaços existentes:** A migration do schema `finance` shall criar as categorias padrão nos espaços que já existem.
- **REQ-07 — Listar:** WHEN um membro de qualquer papel pede as categorias do espaço, a API shall devolver as ativas com nome, cor e orçamento mensal.
- **REQ-08 — Criar:** WHEN OWNER ou ADMIN envia nome, cor e orçamento mensal, a API shall criar a categoria e responder 201.
- **REQ-09 — Editar:** WHEN OWNER ou ADMIN altera nome, cor ou orçamento de uma categoria, a API shall salvar e responder 200.
- **REQ-10 — Arquivar:** WHEN OWNER ou ADMIN arquiva uma categoria, a API shall deixar de listá-la entre as ativas, sem apagá-la.
- **REQ-11 — Papel insuficiente:** IF MEMBER ou VIEWER tenta criar, editar ou arquivar, THEN a API shall responder 403 sem alterar nada.
- **REQ-12 — Não membro:** IF quem chama não é membro do espaço, THEN a API shall responder 404.
- **REQ-13 — Cor:** IF a cor não está no formato `#RRGGBB`, THEN a API shall responder 400.
- **REQ-14 — Orçamento:** IF o orçamento mensal é negativo ou tem mais de 2 casas decimais, THEN a API shall responder 400.
- **REQ-15 — Nome repetido:** IF já existe categoria ativa com o mesmo nome no espaço, sem diferença de maiúsculas, THEN a API shall responder 409.

### Categorias padrão

| Nome | Cor |
| --- | --- |
| Moradia | #3E8E4A |
| Contas da casa | #2E7D8C |
| Mercado | #B5651D |
| Alimentação fora/Delivery | #C0563A |
| Combustível | #C9A227 |
| Transporte (outros) | #8A7A2E |
| Saúde/Farmácia | #4F8FD6 |
| Casa & Manutenção | #6B4FB8 |
| Lazer | #A8457A |
| Vestuário | #7A5C9E |
| Cuidados pessoais | #D07A9E |
| Assinaturas | #5B7FA6 |
| Presentes | #B84A4A |
| Pets | #7C9A3E |
| Outros | #7A7A7A |
| Telefone/Celular | #3FA7A0 |

## Invariants & Boundaries

- Binding invariants: `INV-1` (módulo e schema), `INV-2` (dinheiro), `INV-3` (autorização)
- Must not change: as rotas e respostas do épico 1; a permissão `CREATE_ENTRIES` continua valendo só para lançamentos.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| REQ-03, REQ-04 | Cadastro de conta nova; depois criar uma família | Os dois espaços listam 16 categorias, orçamento 0,00 BRL | Teste de integração |
| REQ-06 | Banco com espaços do épico 1, aplicar a migration | Cada espaço existente tem as 16 categorias | Teste de integração |
| REQ-08 | ADMIN cria "Escola", `#123ABC`, 450,00 BRL | 201; aparece na lista | Teste de integração |
| REQ-09, REQ-10 | OWNER muda orçamento para 500,00 e depois arquiva | 200; some da lista de ativas | Teste de integração |
| REQ-11 | MEMBER e VIEWER tentam criar | 403; lista inalterada | Teste negativo |
| REQ-12 | Pessoa de fora pede a lista | 404 | Teste negativo |
| REQ-02, REQ-13, REQ-14 | Moeda USD; cor `azul`; orçamento -1,00 e 10,001 | 400 em Problem Details | Teste negativo |
| REQ-15 | Criar "mercado" num espaço que já tem "Mercado" | 409 | Teste negativo |
| REQ-01 | `Money` 0,10 + 0,20 | 0,30 exato; moedas diferentes recusadas | Teste unitário |

Verify: Pelo Swagger, uma conta nova vê as 16 categorias no seu espaço pessoal, cria uma família, e lá OWNER cria uma categoria com cor e orçamento enquanto um MEMBER recebe 403.

## References

- parent — _bmad-output/epic-cadastros-financeiros/epic-cadastros-financeiros.md, section Notes (decisões de 2026-12-11)
- architecture — docs/architecture.md, section Módulos e responsabilidades
- architecture — docs/adr/0006-dinheiro-bigdecimal.md
- architecture — docs/adr/0010-comunicacao-entre-modulos.md
- architecture — docs/adr/0011-problem-details.md

## Notes

- Decision (2026-12-11): OWNER e ADMIN editam cadastros da família; lista e cores das categorias padrão dadas pelo Samuel.
- Decision (2026-12-11): a cópia roda na mesma transação da criação do espaço (`@EventListener` síncrono, como `PersonalWorkspaceCreator`), por isso REQ-05.
- Decision (2026-12-11): espaços já criados no épico 1 recebem as categorias pela migration (REQ-06).
- Decision (2026-12-11): arquivar em vez de apagar, porque os lançamentos do épico 3 vão apontar para categorias.
- Decision (2026-12-11): nome de categoria único por espaço entre as ativas, sem diferença de maiúsculas (REQ-15).
- Decision (2026-12-11): no espaço pessoal, o dono é OWNER, então pode editar tudo.
- Check além dos critérios (risco alto): confirmar que nenhuma entidade de `finance` tem relacionamento JPA com outro módulo; o espaço é guardado só como `workspace_id`.
