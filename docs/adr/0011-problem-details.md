# ADR 0011: Erros no formato Problem Details (RFC 9457)

- **Status:** aceito
- **Data:** 2026-12-11

## Contexto

O app precisa tratar erros de um jeito só, e distinguir "e-mail não verificado" de "senha errada" sem ler texto.

## Decisão

Todo erro sai como Problem Details, com `status`, `title`, `detail` e um `code` estável (ex.: `EMAIL_NOT_VERIFIED`). Erros de validação trazem a lista de campos em `errors`.

## Consequências

O app decide o que mostrar pelo `code`; o texto em português pode mudar sem quebrar nada.
