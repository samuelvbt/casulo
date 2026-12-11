# Casulo

App de finanças para pessoas, casais e famílias: orçamento do ano, lançamentos do dia a dia
e, no fim do mês, quem transfere quanto para quem.

Projeto pessoal e também meu principal ambiente de estudo de backend.

## Stack

- **Backend:** Java 21, Spring Boot, Spring Security (JWT), Spring Data JPA, PostgreSQL, Flyway
- **Testes:** JUnit 5, Mockito, MockMvc, Testcontainers
- **Infra local:** Docker Compose (PostgreSQL + Mailpit)
- **App:** Flutter (Android, iOS e Web), em breve

## Estrutura

```
backend/        API Spring Boot (monólito modular)
infra/docker/   Docker Compose para desenvolvimento
docs/adr/       Decisões de arquitetura
```

Módulos do backend (`backend/src/main/java/dev/samuelvbt/casulo`):

| Módulo | Responsabilidade |
| --- | --- |
| `identity` | Contas, senha, verificação de e-mail, login e tokens |
| `workspace` | Espaço pessoal, famílias, membros, papéis, convites e compartilhamento de dados |
| `notification` | E-mails |
| `shared` | Erros padronizados, segurança, IDs |

## Como rodar (Windows, PowerShell)

Pré-requisitos: JDK 21 e Docker Desktop aberto.

```powershell
# 1. Banco e caixa de e-mails falsa
docker compose -f infra/docker/compose.yml up -d

# 2. API
cd backend
.\mvnw.cmd spring-boot:run
```

| O quê | Onde |
| --- | --- |
| API | http://localhost:8080/api/v1 |
| Documentação interativa (Swagger) | http://localhost:8080/swagger-ui.html |
| Saúde da aplicação | http://localhost:8080/actuator/health |
| E-mails enviados (Mailpit) | http://localhost:8025 |

## Testes

```powershell
cd backend
.\mvnw.cmd test      # só unitários (rápidos, sem Docker)
.\mvnw.cmd verify    # unitários + integração (sobe um PostgreSQL com Testcontainers)
```

## Status

Épico 1 (contas e família) implementado. Próximo: cadastros financeiros.
