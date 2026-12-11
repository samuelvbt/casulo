# ADR 0010: Módulos conversam por API pública e eventos do Spring

- **Status:** aceito
- **Data:** 2026-12-11

## Contexto

Ao criar uma conta, o módulo workspace precisa criar o espaço pessoal, e o notification precisa enviar o e-mail. Se identity chamasse os dois, ficaria acoplado a eles.

## Decisão

Identity publica eventos (`UserRegistered`, `EmailVerificationRequested`). Workspace escuta com `@EventListener` (mesma transação: se falhar, o cadastro é desfeito). Notification escuta com `@TransactionalEventListener` (só depois do commit: nenhum e-mail sai para um cadastro desfeito). Consultas entre módulos passam pelas classes do pacote `api` de cada um.

## Consequências

Baixo acoplamento sem broker. Quando um módulo virar serviço, os eventos internos não atravessam processos: aí entra o Kafka (fase de microserviços).
