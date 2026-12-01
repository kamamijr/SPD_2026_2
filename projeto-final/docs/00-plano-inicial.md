# Projeto Final SPD — Resumo, Tema e Plano

> **Situação em 01/12/2026 (terça):** faltam **4 dias** para a Etapa 1 (sáb 05/12, 23:59) e **9 dias** para a Etapa 2 (qui 10/12).
> Na Etapa 1 espera-se **70% a 80% do projeto pronto**, então o plano abaixo prioriza o que gera nota rápido e reaproveita a
> Atividade 1125 (integrador Redis + Camel + modelo canônico) como ponto de partida.
>
> ⚠️ Pendências suas: confirmar **tema** com o grupo, **nº de integrantes** (o plano usa 4 papéis; ajuste) e colar aqui o
> **enunciado da Etapa 2** (o texto que recebi só descreve a Etapa 1).

---

## 1. Resumo do que o projeto exige

**Arquitetura padrão (obrigatória)**

| Componente | Tecnologias | O que é |
|---|---|---|
| Aplicação **Desktop** | JavaFX · MVC + CRUD · **ORMLite + SQLite** | persistência relacional |
| Aplicação **API RESTful** | **Spring Boot · MongoDB** (ODM) | persistência de documentos |
| **Integrador de Entidades** | **Redis · Lettuce · Pub/Sub** (explorado na Etapa 2) | sincroniza entidades entre as duas aplicações |

**Etapa 1 — prazo 05/12 23:59 (parcial, ~70–80%).** Entrega pelo fórum: **ZIP da branch `main`** (GitHub → *Code → Download ZIP*) +
**relatórios individuais** (cada um referencia os próprios **commits**). O código/documentação ficam no repositório do grupo.

| Seção | Conteúdo exigido |
|---|---|
| 1 Introdução | justificativa, descrição do problema, motivação |
| 2 Plano | objetivo geral e específicos; tecnologias e ferramentas |
| 3 Divisão de tarefas | tarefas (issues), atribuição, responsabilidades, prazos, cronograma |
| 4 Modelagem inicial | diagrama de **classes** (relações 1:1, 1:N, N:M), de **componentes** e de **sequência** (operação de integração) |
| 5 Documentação do código | como instalar/executar/testar; **JavaDoc**; Markdown |
| 6 Testes unitários | **JUnit** para domínio, repositórios etc. |

**Etapa 2 — prazo 10/12:** integrador (Redis/Lettuce/Pub-Sub). *(Enunciado ainda não colado — confirmar.)*

**Avaliação:** critérios **Volume · Profundidade técnica · Precisão (sem bugs) · Criatividade**. Nota de **grupo = 40%**; a
**individual** vem do relatório de produção, que deve apontar commits.

**Objetivos de iniciação:** domínio de ORM/ODM/JSON/XML/NoSQL · UML básica (classes, componentes, sequência) · documentação técnica.

---

## 2. Tema proposto: **PetCare Integrado** — Clínica Veterinária + Pet Shop

**Por quê:** domínio familiar (fácil de explicar na introdução); dois sistemas **naturalmente separados** que compartilham
pessoas e animais (justifica o integrador); cobre **1:1, 1:N e N:M** sem forçar; e a Atividade 1125 já implementa o núcleo
da integração Tutor ↔ Cliente.

**Problema (para a Seção 1):** clínica e pet shop cadastram os mesmos tutores e animais em bancos diferentes. O cadastro
diverge, e regras como *"tutor inadimplente na clínica não compra a prazo na loja"* exigem que os dados conversem.

| Aplicação | Papel | Persistência | Entidades principais |
|---|---|---|---|
| **Desktop "PetCare Clínica"** (recepção/atendimento) | cadastro de tutores, animais, consultas, vacinas | ORMLite + SQLite | `Tutor`, `Animal`, `Veterinario`, `Consulta`, `Prontuario`, `Vacina`, `Vacinacao` |
| **API "PetCare Loja"** (pet shop/agendamentos) | clientes, produtos, pedidos, banho e tosa | Spring Boot + MongoDB | `Cliente` (com `pets` embutidos), `Produto`, `Pedido` (com itens embutidos), `Agendamento` |
| **Integrador** | mantém o cadastro em sincronia | Redis Pub/Sub + Lettuce (+ Camel) | `Tutor ↔ Cliente`, `Animal ↔ Pet`; modelo canônico + mapeamento de ids |

**Relações para o diagrama de classes (Seção 4):**

| Tipo | Exemplo | Onde |
|---|---|---|
| **1:N** | Tutor → Animal; Veterinário → Consulta | Desktop |
| **1:1** | Consulta ↔ Prontuário | Desktop |
| **N:M** | Animal ↔ Vacina (via `Vacinacao`, com data e lote) | Desktop |
| **1:N (embutido)** | Cliente → pets; Pedido → itens | API/Mongo (mostra a diferença ORM × ODM) |
| **N:M** | Pedido ↔ Produto (via item do pedido) | API/Mongo |

**Toques de criatividade (critério de avaliação), do mais barato ao mais caro:**
1. *Compra a prazo liberada* na loja derivada de `statusFinanceiro` da clínica (já feito na 1125).
2. *Lembrete de vacina vencida* na clínica → evento no Redis → oferta/cupom no pet shop.
3. Fonte de verdade por atributo + Dead Letter (já feitos na 1125).

> Se o grupo preferir outro tema, a estrutura do plano não muda: basta ter **dois sistemas com uma entidade em comum**
> e atributos que existem só de um lado.

---

## 3. Plano por seção (o que escrever / o que reaproveitar)

| Seção | Conteúdo concreto | Reaproveita da 1125 |
|---|---|---|
| 1 Introdução | problema acima + motivação (integração de sistemas heterogêneos, padrões EIP) | texto da §1 do README |
| 2 Plano | **Geral:** construir a plataforma PetCare com duas persistências distintas integradas por eventos. **Específicos:** (a) app desktop MVC+ORM; (b) API REST+ODM; (c) integrador Pub/Sub com modelo canônico; (d) testes e documentação. **Ferramentas:** Java 17, JavaFX, ORMLite, SQLite, Spring Boot, MongoDB, Redis, Lettuce, Camel, JUnit, Maven, PlantUML, GitHub | tabela de padrões (§2.2) |
| 3 Divisão de tarefas | tabela de issues abaixo + cronograma | — |
| 4 Modelagem | classes (Desktop + API + canônico), componentes, sequência de CREATE | `docs/diagramas/*.puml` como modelo |
| 5 Documentação | README com instalar/executar/testar; JavaDoc nas classes públicas | estrutura do README |
| 6 Testes | JUnit nas entidades, repositórios e controllers; teste fim a fim do integrador | padrão de `Cenario` + Mongo em memória |

---

## 4. Divisão de tarefas (issues) — 4 papéis, ajuste aos nomes do grupo

**Papéis:** **A** = Desktop/ORM · **B** = Modelagem + documentação · **C** = API/ODM · **D** = Integrador/Redis (e testes de integração).
Cada issue = 1 *issue* no GitHub com *label* da etapa; commits referenciando `#n`.

| # | Issue | Papel | Prazo | Pronto quando |
|--:|---|:-:|---|---|
| 1 | Criar repositório, `.gitignore`, estrutura de módulos, README inicial | A | 02/12 | repo com 4 pastas e build vazio verde |
| 2 | Diagrama de classes (Desktop + API + canônico) | B | 03/12 | `.puml` + PNG no repo |
| 3 | Entidades ORMLite: Tutor, Animal, Veterinario, Consulta, Prontuario, Vacina, Vacinacao | A | 03/12 | tabelas criadas, CRUD por repositório |
| 4 | Telas JavaFX: CRUD de Tutor e Animal | A | 04/12 | cadastrar/editar/excluir pela interface |
| 5 | Telas JavaFX: Consulta e Vacinação (N:M) | A/B | 04/12 | registrar consulta e vacinação |
| 6 | API Spring Boot: documentos Cliente, Produto, Pedido | C | 03/12 | `@Document` + repositórios |
| 7 | Endpoints REST (GET/POST/PUT/DELETE) + testes | C | 04/12 | testes de controller passando |
| 8 | Trazer o integrador da 1125 (módulos 0 e 3) para o repo | D | 02/12 | build + testes do integrador verdes |
| 9 | Integração Tutor ↔ Cliente (canônico, mapeamento) | D | 04/12 | CREATE/UPDATE/DELETE nos dois sentidos |
| 10 | Integração Animal ↔ Pet (embutido em Cliente) | D | 09/12 *(Etapa 2)* | pet aparece no Cliente e vice-versa |
| 11 | Testes unitários: domínio, repositórios | todos | 04/12 | `mvn test` verde, cobrindo cada entidade |
| 12 | Texto das Seções 1 e 2 | B | 03/12 | revisado pelo grupo |
| 13 | Diagrama de componentes e de sequência (Seção 4) | B/D | 04/12 | `.puml` + PNG |
| 14 | Seção 5: instalar/executar/testar + JavaDoc | A | 04/12 | alguém de fora consegue rodar só com o README |
| 15 | **Relatório individual** (cada membro) | cada | 05/12 | com links/hashes dos próprios commits |
| 16 | Congelar `main`, baixar ZIP, publicar no fórum | líder | 05/12 (até 18h) | tópico publicado com ZIP + relatórios |

---

## 5. Cronograma

| Data | Foco |
|---|---|
| **Ter 01/12 (hoje)** | fechar a Atividade 1125 (**23:59**); grupo escolhe tema; criar repo e issues |
| **Qua 02/12** *(Aulas 29–30 — orientação)* | validar tema/escopo com o professor; distribuir issues; #1 e #8 |
| **Qui 03/12** | modelos (ORM e ODM) funcionando; Seções 1–2; diagrama de classes |
| **Sex 04/12** | telas e endpoints; integração Tutor↔Cliente; testes; Seções 4–5; **code freeze às 22h** |
| **Sáb 05/12** | revisão cruzada, ZIP da `main`, relatórios individuais, **publicar até 18h** (margem de 6h) |
| Dom 06 → Qua 09/12 | **Etapa 2:** integrador completo (UPDATE/DELETE, Animal↔Pet, dead-letter), testes fim a fim, ensaio do seminário |
| **Qui 10/12** | entrega da Etapa 2 |

*(As Aulas 31–32 aparecem como "Seminários" no AVA; confirme a data e prepare slides com os diagramas.)*

---

## 6. Riscos e cortes de escopo (do que cortar primeiro)

1. **Prazo curtíssimo para 70–80%.** Ordem de prioridade se apertar: (1) modelos + CRUD + testes das duas apps, (2) diagramas e
   documentação, (3) integrador básico (vem da 1125), (4) telas bonitas. **Cortar primeiro:** Veterinário/Prontuário como telas
   (deixar só no modelo e nos testes), `Agendamento` e `Produto/Pedido` na API (ficar só com `Cliente`).
2. **Cada membro precisa de commits próprios** (a nota individual depende disso): nada de um só integrante fazendo *push* de tudo.
   Commits pequenos, mensagem com `#issue`.
3. **Integração do JavaFX com ORMLite/SQLite** costuma dar trabalho de módulos Java — comece o Desktop por um `Main` de console
   que faz CRUD e só depois ligue a tela.
4. **Reuso da 1125:** se aquela atividade for individual, avise o grupo de que o integrador é seu e **cite-o** no relatório e no
   README (origem, autoria e commits). Reaproveitar o próprio trabalho é legítimo; só precisa estar declarado.
5. **Pub/Sub do Redis não guarda mensagens:** suba o integrador antes dos clientes na demonstração (ou use Redis Streams na Etapa 2).

---

## 7. Modelo do relatório individual (item 15)

```
Nome / matrícula:
Papel no grupo:
Issues sob minha responsabilidade: #3, #4, ...
Contribuições (uma linha por entrega, com commit):
  - Criei as entidades Tutor/Animal com ORMLite ........ commit abc1234 (#3)
  - Implementei a tela de cadastro de Tutor ............ commit def5678 (#4)
Testes que escrevi: classe, o que verifica, commit
Documentação que escrevi: seções, commit
Dificuldades e como resolvi:
O que aprendi (ORM/ODM/integração):
```

---

## 8. Próximos passos imediatos

1. [ ] Terminar e **publicar a Atividade 1125 no fórum** (prazo hoje, 23:59) — ver `../atividade_1125/PLANO_ATIVIDADE_1125.md`.
2. [ ] Combinar o **tema** com o grupo (esta proposta ou outra) e o **nº de integrantes**.
3. [ ] Criar o repositório no GitHub e abrir as 16 issues acima.
4. [ ] Colar aqui o **enunciado da Etapa 2** para eu ajustar as issues 9–10 e o cronograma.
