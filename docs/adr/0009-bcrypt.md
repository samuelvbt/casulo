# ADR 0009: Senhas com BCrypt via DelegatingPasswordEncoder

- **Status:** aceito
- **Data:** 2026-12-11

## Contexto

Senha nunca pode ser guardada em texto ou com hash rápido (MD5, SHA).

## Decisão

`PasswordEncoderFactories.createDelegatingPasswordEncoder()`: BCrypt hoje, com o algoritmo gravado no prefixo do hash.

## Consequências

Trocar para Argon2 no futuro sem invalidar senhas antigas. Senhas limitadas a 72 caracteres (limite do BCrypt).
