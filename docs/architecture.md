# Arquitetura: Casulo

Dec 11, 2026 · @Samuel Vieira

O Casulo é um monólito modular em Spring Boot 4.2 (Java 21) e PostgreSQL 17, consumido por um app Flutter via REST. O Épico 1 entrega contas, login e família; finanças e o app vêm nos épicos seguintes.

## Visão geral

```mermaid
flowchart TB
    app["App Flutter<br/>Android, iOS e Web"] -->|REST + JWT| backend
    subgraph backend["Backend Casulo · um processo Spring Boot"]
        identity["identity<br/>contas, senha e login"]
        workspace["workspace<br/>famílias e permissões"]
        finance["finance<br/>cadastros e lançamentos"]
        notification["notification<br/>e-mails de conta e convite"]
        shared["shared<br/>Money, IDs e erros"]
        analytics["analytics<br/>mês, acerto e ano"]
        identity -->|evento| workspace
        finance -->|permissão| workspace
        identity -->|evento| notification
        workspace -->|convites| notification
        analytics -->|leitura| finance
    end
    backend -->|JDBC| pg[("PostgreSQL<br/>um schema por módulo")]
    notification -->|SMTP| mailpit["Mailpit (dev)"]
```

O app só fala com a API. Dentro do backend, `workspace` é o guardião: todo módulo de negócio pergunta a ele se a pessoa pode agir naquela família, e `identity` avisa por evento quando uma conta nasce.

## Módulos e responsabilidades

Cada módulo é um pacote Java com seu próprio schema no banco. Um módulo só conversa com outro pela API pública dele ou por eventos, nunca pelos repositórios.

| Módulo | Responsabilidade | O que expõe aos outros | Épico |
| --- | --- | --- | --- |
| `identity` | Contas, senha, verificação de e-mail, login e tokens | Evento `UserRegistered`; consulta de nome e código público | 1 |
| `workspace` | Espaço pessoal, famílias, membros, papéis, convites e compartilhamento de duas chaves | `WorkspaceAccess`: diz se alguém é membro e o que pode fazer | 1 |
| `notification` | E-mails: verificação de conta e convites; depois, lembretes | Nada; só reage | 1 |
| `finance` | Categorias, formas de pagamento, cartões, contas fixas, parcelamentos, rendas, lançamentos, confirmações e "a receber" | Consultas de leitura para relatórios; evento `EntryCreated` | 2 e 3 |
| `analytics` | Mês, acerto, quanto sobra e visão anual. Só leitura | Nada | 4 |
| `shared` | `Money` (a criar no Épico 2), gerador de UUIDv7, erros padronizados, configuração de segurança | Usado por todos; precisa ficar pequeno | 1 |

## Decisões de arquitetura

Cada linha vira um ADR em `docs/adr/` no repositório.

| ADR | Decisão | Motivo | Alternativa descartada |
| --- | --- | --- | --- |
| 0001 | Monólito modular | Fronteiras claras sem o custo operacional de vários serviços | Microserviços desde o início |
| 0002 | PostgreSQL com um schema por módulo; Flyway para migrations | Fronteira visível no banco; histórico de schema versionado | Schema único; `ddl-auto` do Hibernate |
| 0003 | Workspace como conceito central (PERSONAL, FAMILY) | Pessoa sozinha e família usam o mesmo modelo | Entidade "Família" fixa |
| 0004 | UUIDv7 gerado na aplicação | Ordenado no tempo (índice saudável) e conhecido antes de salvar | Sequência numérica (previsível); UUIDv4 (espalha o índice) |
| 0005 | O lançamento se chama `Entry` | Evita confusão com transação de banco (`@Transactional`) | `Transaction` |
| 0006 | Dinheiro como `BigDecimal` em `NUMERIC(19,2)`, com moeda | Sem erro de arredondamento; porta aberta para outras moedas | `double`; centavos em `long` |
| 0007 | Datas de negócio em `LocalDate` (`DATE`); auditoria em `Instant` (`TIMESTAMPTZ`) | O mês de competência não depende de fuso | Tudo em `timestamp` |
| 0008 | Token de acesso JWT curto (15 min) + refresh token opaco com rotação | App mobile não usa cookie; refresh pode ser revogado no banco | Sessão com cookie; JWT de longa duração |
| 0009 | Senhas com BCrypt via `DelegatingPasswordEncoder` | Padrão do Spring Security; permite migrar para Argon2 sem quebrar senhas antigas | Hash feito à mão |
| 0010 | Módulos conversam por API pública e eventos síncronos do Spring | Baixo acoplamento sem precisar de broker agora | Um módulo chamar o repositório do outro |
| 0011 | Erros no formato Problem Details (RFC 9457) | Padrão HTTP que o app trata de um jeito só | Formato de erro próprio |

## Modelo de dados do Épico 1

Toda tabela usa `id UUID` (v7) como chave e `created_at TIMESTAMPTZ`. Tokens nunca são salvos em texto puro: o banco guarda só o hash SHA-256.

**Schema `identity`**

| Tabela | Colunas principais | Regras |
| --- | --- | --- |
| `users` | `name`, `email`, `password_hash`, `public_code`, `email_verified_at`, `updated_at`, `version` | E-mail único sem diferença de maiúsculas; código público de 6 caracteres, único |
| `email_verification_tokens` | `user_id`, `token_hash`, `expires_at`, `used_at` | Vale 24 horas e só uma vez |
| `refresh_tokens` | `user_id`, `token_hash`, `family_id`, `expires_at`, `revoked_at`, `replaced_by_id` | Vale 30 dias; cada uso gera um novo e revoga o anterior |

**Schema `workspace`**

| Tabela | Colunas principais | Regras |
| --- | --- | --- |
| `workspaces` | `name`, `type` (PERSONAL, FAMILY), `owner_user_id`, `updated_at`, `version` | Um espaço pessoal por usuário; espaço pessoal não recebe convites |
| `workspace_members` | `workspace_id`, `user_id`, `role` (OWNER, ADMIN, MEMBER, VIEWER), `joined_at` | Um vínculo por pessoa e família; exatamente um OWNER |
| `invitations` | `workspace_id`, `invited_by_user_id`, `invitee_user_id`, `token_hash`, `role`, `status`, `expires_at`, `responded_at` | Por link (token) ou para uma pessoa (código público); vale 7 dias |
| `visibility_grants` | `workspace_id`, `data_owner_user_id`, `viewer_user_id`, `status`, `requested_by_user_id`, `terms_version`, `consented_at`, `revoked_at` | Fica ativo só depois do aceite do dono dos dados; um pedido aberto por par de pessoas |

Status de convite: PENDING, ACCEPTED, REJECTED, REVOKED; o vencimento é calculado pela data, sem status próprio. Status de compartilhamento: PENDING\_CONSENT, ACTIVE, DECLINED, REVOKED.

As FKs de `workspace` para `identity.users` são permitidas enquanto tudo é um processo só. Se um módulo virar serviço, elas saem.

## API do Épico 1

Tudo sob `/api/v1`. Sem token, só as rotas de `auth` respondem. Quem não é membro de uma família recebe 404 em vez de 403, para não revelar que ela existe.

| Método e rota | Quem pode | Resposta |
| --- | --- | --- |
| `POST /auth/register` | Qualquer pessoa | 202, sempre a mesma mensagem (não revela se o e-mail já existe) |
| `POST /auth/verify-email` | Quem tem o link | 204 |
| `POST /auth/resend-verification` | Qualquer pessoa | 202, sempre |
| `POST /auth/login` | Conta verificada | 200 com token de acesso e refresh token |
| `POST /auth/refresh` | Quem tem um refresh token válido | 200 com um par novo; o antigo deixa de valer |
| `POST /auth/logout` | Logado | 204; revoga o refresh token |
| `GET /me` | Logado | 200: nome, e-mail, código público |
| `GET /users/by-code/{code}` | Logado | 200 só com nome e código; 404 se não existir |
| `GET /workspaces` | Logado | 200: os espaços de que a pessoa participa, com o papel dela |
| `POST /workspaces` | Logado | 201: nova família, com quem criou como OWNER |
| `GET /workspaces/{id}` | Membro | 200: dados e membros |
| `PATCH /workspaces/{id}/members/{userId}` | OWNER, ADMIN | 200: novo papel |
| `DELETE /workspaces/{id}/members/{userId}` | OWNER, ADMIN ou a própria pessoa | 204 |
| `POST /workspaces/{id}/invitations` | OWNER, ADMIN | 201: convite por link (devolve o token uma vez) ou para um código público |
| `GET /invitations/pending` | Logado | 200: convites dirigidos à pessoa |
| `POST /invitations/accept-link` | Logado | 200: vira membro |
| `POST /invitations/{id}/accept` e `/reject` | O convidado | 200 / 204 |
| `POST /workspaces/{id}/visibility-grants` | OWNER | 201: pedido de compartilhamento, aguardando aceite |
| `GET /visibility-grants/pending` | Logado | 200: pedidos que aguardam o aceite da pessoa |
| `POST /visibility-grants/{id}/consent` e `/decline` | O dono dos dados | 200 |
| `POST /visibility-grants/{id}/revoke` | O dono dos dados ou o OWNER | 200 |

A documentação interativa fica em `/swagger-ui.html` (OpenAPI).

## Segurança

O backend é a única fonte de verdade sobre quem pode ver e fazer o quê. O app nunca decide permissão.

- **Senha:** mínimo de 8 caracteres, guardada com BCrypt. O login responde "e-mail ou senha inválidos" nos dois casos, para não revelar quais e-mails existem.
- **Verificação de e-mail:** o cadastro envia um link com token aleatório de 32 bytes, válido por 24 horas. Sem e-mail verificado, o login é recusado.
- **Tokens:** o token de acesso é um JWT assinado, válido por 15 minutos, validado pelo Spring Security (sem criptografia feita à mão). O refresh token é um valor aleatório guardado como hash. Cada uso troca o refresh por um novo; se um refresh já usado aparecer de novo, toda a família de tokens daquele login é revogada, porque isso indica roubo.
- **Autorização por família:** toda rota com `{id}` de família passa por `WorkspaceAccess`, que confere se a pessoa é membro e se o papel permite a ação. VIEWER só lê; MEMBER lança; ADMIN gerencia membros e convites; OWNER faz tudo, inclusive pedir compartilhamento.
- **Privacidade de duas chaves:** gastos e renda individuais só aparecem para outro membro com um compartilhamento ACTIVE. Ele nasce de um pedido do OWNER e só vale depois do aceite do dono dos dados, que fica registrado com a versão do termo e a data. O dono dos dados revoga quando quiser. A regra é aplicada nas consultas de finanças (Épico 3).
- **Segredos:** chave do JWT e senhas de banco e de e-mail vêm de variáveis de ambiente, nunca do código.
- **Pendente antes de publicar:** limite de tentativas no login e na busca por código público; exclusão de conta pelo app; revisão de LGPD.

## Épicos e histórias

Cada épico chega compilado, testado e rodando. O seguinte só começa depois da revisão do anterior com o Samuel.

| Épico | Entrega | Histórias principais |
| --- | --- | --- |
| 1. Contas e família | Cadastro, login e vínculo familiar funcionando pela API | Cadastro com e-mail verificado; login e renovação de token; espaço pessoal automático; criar família; convidar por link ou código; aceitar e recusar; papéis; pedido, aceite e revogação de compartilhamento |
| 2. Cadastros financeiros | Tudo que o mês precisa para ser previsto | Categorias padrão com cor e orçamento; formas de pagamento e cartões com fechamento e vencimento; contas fixas com vigência; parcelamentos; rendas, descontos e benefícios |
| 3. Lançamentos | O dia a dia do mês | Lançar despesa com escopo e divisão; mês da fatura; "Paguei" e confirmações; "a receber"; saldo do VA/VR; privacidade aplicada |
| 4. Relatórios | As respostas que o app mostra | Resumo do mês; previsto × realizado; vencimentos; faturas; acerto; quanto sobra por pessoa; visão anual |
| 5. App Flutter | As telas da planilha, com login e família | Login e cadastro; onboarding com família de exemplo; Lançar; Mês; Renda; Ano; Cadastros; Família e convites |
| 6. Pronto para as lojas | Publicar com segurança | Exclusão de conta; termos e LGPD; limite de tentativas; deploy |

## Ambiente

O Docker Compose sobe tudo que o backend precisa na máquina de desenvolvimento.

| Serviço | Porta | Para quê |
| --- | --- | --- |
| PostgreSQL | 5432 | Banco, com dados num volume que sobrevive ao `docker compose down` |
| Mailpit | 1025 (SMTP), 8025 (tela) | Recebe os e-mails de verificação e convite; nada sai para a internet |
| Backend Casulo | 8080 | API, Swagger e health check |

Os testes de integração usam Testcontainers: cada execução sobe um PostgreSQL descartável, então o Docker Desktop precisa estar aberto. Os comandos exatos ficam no README do repositório.
