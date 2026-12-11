# Product Brief: Casulo

status: revisão final · Dec 9, 2026 · @Samuel Vieira

## Resumo executivo

O Casulo é um app para Android, iOS e Web em que pessoas, casais e famílias organizam o dinheiro da casa. Cada um monta o orçamento do ano entre gastos fixos e variáveis e lança as despesas no dia a dia. No fim do mês, o app mostra quanto a casa gastou, quanto sobra para cada pessoa e quem transfere quanto para quem.

Ele nasce de uma planilha com web app que o casal criador usa desde outubro de 2026, porque os apps disponíveis falhavam na divisão entre as pessoas e no compartilhamento da família. O MVP leva essa experiência para um produto com contas, convites, permissões e privacidade entre os membros.

O modelo é freemium por família: o essencial é grátis para todos os membros, e o Casulo+ cobra por conveniências, a começar pela importação de faturas. O projeto também é o principal ambiente de estudo de backend de Samuel, e ele precisa conseguir explicar cada parte do sistema.

## O problema

Organizar o dinheiro de uma casa dividida dá trabalho de contador, e ninguém da família quer esse papel.

- Cada um paga parte das contas com o próprio cartão, Pix ou benefício. No fim do mês, ninguém sabe ao certo quanto a casa gastou, quanto foi de cada um e quem deve transferir para quem.
- O mês real é bagunçado: a compra no cartão cai no mês da fatura, contas fixas mudam de valor, parcelas se acumulam e o VA/VR tem saldo próprio. Apps comuns tratam isso de forma rasa, e a família recorre à planilha.
- A planilha depende de uma pessoa dedicada para lançar compra por compra, conferir faturas e calcular o acerto. Quando essa pessoa cansa, o controle para.

O custo de ficar como está: gastos que ninguém vê, dúvida sobre quem pagou o quê e surpresa no fim do mês.

A evidência mais forte vem do próprio Samuel: em vez de adotar um app pronto, ele construiu um web app de cerca de 2.500 linhas sobre uma planilha para dar conta do mês da casa.

Os apps que o Samuel conhecia falhavam justamente na divisão entre as pessoas e no compartilhamento da família.

## A solução

O Casulo é onde uma pessoa, um casal ou uma família monta o orçamento do ano, entre gastos fixos e variáveis, e acompanha o mês real contra ele. Quem usa sozinho não precisa criar família nenhuma.

O caminho de quem chega:

1. **Cria a conta** e confirma o e-mail. Já nasce o espaço pessoal.
2. **Faz o cadastro inicial guiado:** rendas, contas fixas, cartões (com fechamento e vencimento) e parcelamentos em andamento. Com isso o app monta o orçamento previsto do ano.
3. **Se quiser, cria a família** e convida os membros por código, link ou QR Code. Cada um aceita o convite.
4. **No dia a dia, lança despesas em segundos**, dizendo se são da casa ou individuais e como se dividem. Qualquer membro com permissão lança.
5. **Durante o mês, acompanha:** confirma contas fixas com "Paguei", vê faturas, vencimentos com lembrete e previsto × realizado por categoria.
6. **No fim do mês, fecha o acerto:** o app diz quem transfere quanto para quem, e cada pessoa vê quanto sobra.
7. **Ao longo do ano,** a visão anual mostra orçado × realizado mês a mês.

Princípio de produto: fácil e prático, mesmo com um cadastro inicial completo.

Para não travar quem chega: o cadastro inicial pode ser pulado e feito depois, um passo a passo guia cada etapa, a tela do mês vai se montando conforme a pessoa cadastra, e uma família de exemplo (com um vídeo curto) mostra o app funcionando no dia a dia antes de a pessoa colocar os próprios dados.

## O que torna diferente

O Casulo junta, num lugar só, o planejamento do mês da casa e a divisão entre as pessoas que pagam por ela.

- **Divisão nativa.** Cada lançamento diz se é da casa ou de uma pessoa e como se divide (igual, tudo para um, ou um valor combinado). O app fecha o acerto do mês sozinho e diz quem transfere quanto para quem.
- **O mês como ele é.** Compra no cartão cai no mês da fatura, contas fixas aparecem como previstas até serem pagas, parcelas futuras ficam visíveis e o VA/VR tem saldo próprio.
- **Privacidade dentro da família.** O que é individual fica privado; só aparece para outro membro com a liberação do dono e o aceite da própria pessoa, que pode desfazer quando quiser.
- **Nascido do uso real.** As regras vieram de meses de uso por uma família de verdade, não de suposição.

Não há vantagem técnica difícil de copiar. A aposta é foco: fazer muito bem o mês da família dividida, que os apps genéricos tratam de forma rasa.

&#91;ASSUMPTION\] Apps de dividir contas resolvem o acerto, mas não o planejamento do mês; apps de orçamento resolvem o planejamento, mas não a divisão. Teste com concorrentes adiado por decisão do Samuel; o posicionamento é apresentar a conciliação familiar como um conceito novo.

## Para quem

Famílias que dividem as despesas de uma casa e querem saber, sem fazer conta, quanto cada um gastou, quanto sobra e quem precisa transferir para quem no fim do mês.

| Quem | Papel no Casulo | O que é sucesso para essa pessoa |
| --- | --- | --- |
| Quem organiza o dinheiro da casa | Cria a família no app, convida os membros e define quem pode lançar e quem vê o quê | Fechar o mês e o acerto sem planilha e sem discussão |
| Membros da casa | Lançam despesas da família na hora em que acontecem (o restaurante, a internet, o mercado), sem depender de um adulto só | Lançar em poucos segundos e ver a própria parte |
| Parentes fora da casa | Pagam parte de alguma conta, como o rateio de um plano de celular | Saber quanto devem e quando |

Quem cria a família no app é a pessoa que já tenta organizar as contas hoje, com planilha, caderno ou de cabeça.

No primeiro momento, parentes fora da casa entram como contatos "a receber", sem login.

Gastos e renda individuais ficam privados. Só ficam visíveis para outro membro quando o dono da família libera e a própria pessoa aceita um termo, e ela pode desmarcar esse compartilhamento nas configurações a qualquer momento.

## Critérios de sucesso

Nesta fase não há metas numéricas: o Casulo é aprendizado e protótipo. A prioridade é chegar a um produto apresentável no menor tempo possível, sem pular cuidados de segurança e privacidade. O sucesso é marcado por marcos que se observam com sim ou não, nesta ordem:

1. O casal que criou o Casulo fecha o acerto do mês só pelo app, sem a planilha.
2. Uma família de fora chega ao primeiro acerto sem ajuda.
3. O app é publicado nas lojas e na Web.
4. Samuel explica qualquer módulo do código numa revisão técnica.

Métricas de uso, como conclusão do cadastro e interesse no Casulo+, entram depois da publicação.

## Escopo do MVP

Entra no MVP o que uma família nova precisa para chegar ao primeiro acerto, mais os controles que famílias CLT usam todo mês.

| Entra no MVP | Fica para depois |
| --- | --- |
| Conta com e-mail verificado e espaço pessoal | Convite por QR Code |
| Criar família e convidar por código ou link | Importar fatura e extrato (Casulo+) |
| Papéis e permissão de quem pode lançar | Cobrança do Casulo+ |
| Privacidade de duas chaves, com revogação nas configurações | Captura de notificação de compra |
| Onboarding guiado e pulável, com família de exemplo | Lista de compras |
| Cadastro de rendas, contas fixas, cartões e parcelamentos | Lembretes no celular (push) |
| Lançar despesa com escopo e divisão | Exportação |
| Tela do mês: previsto × realizado, vencimentos, "Paguei", acerto | Vídeo de apresentação (marketing) |
| Tela de renda: quanto sobra para cada um | Contas para menores de idade |
| Cartão de benefício (VA/VR) com saldo próprio |  |
| "A receber" de terceiros, com "Recebi" |  |
| Visão anual |  |

VA/VR entra porque muitas famílias CLT têm esse cartão à parte e precisam controlar o saldo dele separado do resto. "A receber" entra porque é pequeno e cobre um uso real: parentes que pagam parte de uma conta.

Menores de idade não têm conta no MVP. As despesas com eles são lançadas pelos adultos da família.

## Visão

Em dois a três anos, o Casulo é onde a família organiza a casa, não só o dinheiro. Finanças é o primeiro módulo. Depois vêm a lista de compras compartilhada, agenda familiar, tarefas, patrimônio e documentos, todos dentro da mesma família, com os mesmos membros e permissões.

O Casulo+ cresce junto: importação de faturas, lembretes no celular e, mais adiante, Open Finance para trazer as transações direto do banco.

&#91;ASSUMPTION\] A ordem dos módulos depois da lista de compras ainda está aberta.

---

# Addendum

## Modelo de domínio da planilha atual

O Casulo parte da planilha "Finanças da Casa", que já roda como web app (Google Apps Script) com cinco telas: Lançar, Mês, Renda, Ano e Cadastros. O modelo abaixo já foi validado no uso real de um casal.

| Conceito | O que guarda | Regra que carrega |
| --- | --- | --- |
| Lançamento | Despesa avulsa: data, descrição, categoria, valor, forma de pagamento, quem pagou, escopo, divisão | Compra no cartão conta no mês da fatura, não no mês da compra |
| Conta fixa | Despesa recorrente: dia de vencimento, responsável, ajuda do outro, vigência | Entra como prevista até alguém tocar em "Paguei" |
| Parcelamento | Valor total, número de parcelas, cartão, primeira fatura | Gera uma parcela por mês e projeta as parcelas futuras |
| Renda, desconto e benefício | Itens mensais por pessoa (salário, descontos, VA/VR) | Valor previsto até ser confirmado; benefício tem saldo acumulado |
| Entrada | Confirmação de item previsto, renda extra, reembolso, acerto, fatura paga, conta paga | Referência + competência substitui a confirmação do mesmo mês, sem duplicar |
| A receber | Valores que terceiros devolvem (rateio de uma conta, por exemplo) | Recorrente ou avulso; fechado com "Recebi" |
| Categoria | Nome, orçamento variável mensal, cor | Base do orçado × realizado por mês e por ano |
| Forma de pagamento | Dono, se é cartão, dia de fechamento e de vencimento | Define o mês da fatura e quem pagou por padrão |
| Configuração | As duas pessoas, divisão padrão, e-mails, antecedência dos lembretes | A divisão padrão vale quando o lançamento não diz |

**Divisão e acerto.** Cada gasto tem escopo (Família ou Individual de uma pessoa) e divisão (50/50, 100% de uma pessoa ou valor personalizado). O acerto do mês compara a parte de cada um com o que cada um pagou, desconta as transferências já registradas e responde quem transfere para quem, e quanto.

**Achados para o PRD**

- O motor está fixo em duas pessoas (pessoa 1, pessoa 2, "parte da pessoa 2"). Aceitar N membros muda a regra do acerto.
- A grande maioria dos lançamentos de outubro e novembro entrou importada de faturas com ajuda do Claude, não digitada. A entrada de dados é o gargalo real.
- Os lembretes saem por e-mail da conta Google de quem os ativou.
- O app atual não tem login próprio: a identidade vem da conta Google, e as duas pessoas veem tudo.

## Ideias para depois do MVP

- **Capturar a notificação de uma compra** no celular e perguntar se a pessoa quer registrar, já sugerindo a categoria. A verificar: no iPhone, apps em geral não leem notificações de outros apps; no Android, exige permissão especial e passa pelas regras da Google Play.
- **Importar fatura e extrato** (PDF ou CSV). Primeiro candidato ao Casulo+.
- **Open Finance** para trazer transações direto do banco. A avaliar custo, credenciamento e regulação.
- **Módulo de compras da casa:** lista do que comprar, compartilhada pela família, com check de cada item conforme alguém pega no mercado. Primeiro módulo além de finanças.

## Riscos a verificar

| Risco | Por que importa | Quando tratar |
| --- | --- | --- |
| LGPD: consentimento, revogação e base legal para compartilhar dados entre membros | O app guarda renda, dívidas e gastos de pessoas | Antes de publicar |
| Regras das lojas: exclusão de conta dentro do app e assinaturas pelo sistema de pagamento da loja | Pode barrar ou atrasar a publicação | Antes de publicar |
| Segurança dos dados financeiros | Um vazamento destrói a confiança no produto | Desde o primeiro endpoint |
| Diferencial não testado contra concorrentes | Pode encolher o espaço do produto | Depois do protótipo |
| Nome Casulo sem checagem de INPI e domínio | Trocar o nome depois de publicar é caro | Antes de publicar |

## Restrições e propostas técnicas em aberto

O backend valida toda permissão; o app nunca é a fonte de verdade. As propostas abaixo vieram da revisão de arquitetura e ainda não foram confirmadas.

| Proposta | Por quê | Situação |
| --- | --- | --- |
| Chamar o lançamento de `Entry`, não `Transaction` | Evita confusão com transação de banco (`@Transactional`). | A confirmar |
| Um schema PostgreSQL por módulo, sem relacionamentos JPA entre módulos | Torna as fronteiras visíveis e facilita extrair serviços depois. | A confirmar |
| UUIDv7 como chave; código público curto (ex.: `#SV8K4P`) só para encontrar pessoas | Esconder o ID não protege nada; quem protege é a autorização. O código público precisa de limite de tentativas. | A confirmar |
| Dinheiro como `Money` (valor + moeda), nunca `float` ou `double` | Só BRL agora, sem fechar a porta para outras moedas. | Decidido |
| Data do lançamento como `LocalDate`; auditoria como `Instant` | O fechamento mensal depende do fuso. | A confirmar |
| Cálculos de resumo e dashboard no backend | O app não baixa milhares de lançamentos para somar. | Decidido |

Ambiente do Samuel: Windows com PowerShell, IntelliJ IDEA, JDK 21.0.12, Docker Desktop com WSL2. Maven via wrapper; Flutter ainda não instalado.

## Decisões

| Decisão | Motivo | Situação |
| --- | --- | --- |
| Nome do app: **Casulo** | Remete a casa e família e serve para os módulos futuros. Substitui o codinome Nexo, que já é uma plataforma de finanças cripto com app nas lojas. | Escolhido. Falta checar INPI, lojas e domínio. |
| Publicar nas lojas e cobrar por planos | O app deixa de ser só uso próprio e vira produto. | Decidido |
| Primeiro cliente: famílias em geral, não só casais | Samuel quer atender qualquer formação familiar. O acerto precisa funcionar com mais de duas pessoas. | Decidido |
| Gastos e renda individuais são privados por padrão | Visibilidade só com duas chaves: o dono da família libera e a pessoa aceita um termo de consentimento. | Decidido. Revogação e base legal a validar (LGPD). |
| Freemium por família: família, lançamentos e acerto grátis; Casulo+ pago pelo dono para conveniências, começando por importar fatura | O acerto só funciona com todos usando. Cobrar por pessoa raramente pesa, porque a maioria das famílias tem dois adultos ativos. | Hipótese a testar |
| Monólito modular | Fronteiras claras (identity, workspace, finance, analytics, notification) sem o custo de microserviços no início. | Decidido |
| Java 21, Spring Boot, PostgreSQL, Flyway; Flutter para Android, iOS e Web | Backend é o foco de aprendizado; Flutter mantém uma base só para os três clientes. | Decidido |
| Workspace como conceito central | Um usuário participa de vários grupos. Papéis definem quem pode lançar. | Decidido |
| Projeto gerado de uma vez pelo Claude e lapidado em revisões | Escolha do Samuel em 09/12/2026, trocando a regra inicial de digitar tudo. | Decidido |
| BMAD para planejamento, brief em modo guiado | Brief, PRD, arquitetura e épicos antes do código. | Decidido |
| Interface baseada na automação "Finanças da Casa" | Já usada e aprovada pelo casal. Prints e código recebidos. | Decidido |
| Conventional Commits: tipo em inglês, descrição em português no imperativo | Ferramentas reconhecem o tipo; a descrição fica na língua do Samuel. | Decidido |
