# Casulo — instruções para o Claude Code

## Idioma

- Responda **sempre em português do Brasil**, inclusive quando um agente ou skill do BMAD (Mary, Sofia, Amelia e os demais) estiver ativo e o texto da skill estiver em inglês.
- Escreva em português os documentos, tickets, planos, revisões e mensagens de commit.
- Mantenha em inglês só o que é código: nomes de classes, métodos, variáveis, tabelas, endpoints e termos técnicos consagrados (commit, merge, build, deploy).

## Contexto de aprendizado

- Este projeto também é o ambiente de estudo do Samuel (Java 21, Spring Boot, arquitetura, PostgreSQL, Docker).
- Antes de uma mudança relevante, explique em poucas linhas o problema e o porquê da solução; depois mostre o código.
- Prefira código limpo: nomes claros, métodos pequenos, parâmetros e retornos explícitos, imutabilidade quando possível.

## Convenções

- Commits no padrão Conventional Commits: tipo em inglês, descrição em português no imperativo.
  Exemplo: `feat(finance): adiciona formas de pagamento`.
- Não faça `git push` sem o Samuel pedir.
- Arquitetura e decisões: `docs/architecture.md` e `docs/adr/`.

## Ambiente

- Windows, PowerShell, a partir da raiz do repositório.
- Banco e e-mail de desenvolvimento: `docker compose -f infra/docker/compose.yml up -d`.
- Testes completos (Docker aberto): `cd backend` e `.\mvnw.cmd verify`.
