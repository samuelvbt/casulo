# ADR 0003: Workspace como conceito central

- **Status:** aceito
- **Data:** 2026-12-11

## Contexto

O app atende pessoa sozinha, casal e família. Amarrar o modelo à palavra "família" quebraria o uso individual e futuros grupos.

## Decisão

Todo dado pertence a um Workspace (PERSONAL ou FAMILY). Cada pessoa ganha um espaço pessoal no cadastro e pode participar de várias famílias, com um papel em cada uma (OWNER, ADMIN, MEMBER, VIEWER).

## Consequências

Autorização sempre por recurso: estar logado não basta, é preciso ser membro do espaço com o papel certo. Quem não é membro recebe 404.
