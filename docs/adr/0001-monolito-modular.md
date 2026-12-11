# ADR 0001: Monólito modular

- **Status:** aceito
- **Data:** 2026-12-11

## Contexto

O Casulo começa com um time de uma pessoa e um domínio ainda em descoberta. Microserviços trariam deploy, rede, consistência eventual e observabilidade distribuída antes de existir qualquer problema que eles resolvam.

## Decisão

Um único processo Spring Boot, dividido em módulos por domínio (`identity`, `workspace`, `notification`, `finance`, `analytics`, `shared`). Cada módulo tem seu pacote e seu schema no banco, e só conversa com os outros pela API pública ou por eventos.

## Consequências

Deploy e testes simples. As fronteiras ficam prontas para extrair um módulo como serviço no futuro (Notification e Analytics são os candidatos). Exige disciplina: nada de um módulo acessar o repositório de outro.
