# ADR 0008: Token de acesso JWT curto e refresh token com rotação

- **Status:** aceito
- **Data:** 2026-12-11

## Contexto

O app roda em Android, iOS e Web. Celulares não usam cookies como o navegador, e precisamos poder encerrar sessões.

## Decisão

Token de acesso JWT assinado (HS256), válido por 15 minutos, validado pelo resource server do Spring Security. Refresh token aleatório de 30 dias, guardado como hash, trocado a cada uso. Reuso de um refresh já trocado revoga a família inteira de tokens daquele login.

## Consequências

Sessões revogáveis sem consultar o banco a cada requisição. Antes de publicar a versão Web, revisar onde o navegador guarda o refresh token (cookie HttpOnly é a opção mais segura).
