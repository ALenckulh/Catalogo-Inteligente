# Especificação Técnica

Sistema de recomendação com scoring de usuário: regras do score, decaimento, migração de histórico, preço e LGPD.

## 1. Visão Geral do Projeto

Este projeto consiste em um catálogo online com sistema de recomendação inteligente voltado majoritariamente para transações B2B, com suporte a B2C. O objetivo central é atribuir scores a usuários de forma a identificar sua provável próxima compra e as categorias de produto de maior interesse, permitindo que o dono do catálogo entre em contato proativamente com leads qualificados.

O sistema não processa pagamentos nem frete — a conversão final ocorre fora da plataforma, o que é uma decisão de escopo intencional para viabilizar diferentes modelos de entrega e negociação direta entre comprador e o dono do catálogo.

## 2. Tipos de Usuário

### 2.1 Pessoa Física

Perfil destinado a consumidores individuais (B2C).

Dados de cadastro:

- CPF
- Nome completo
- E-mail
- Idade (opcional)
- Número de telefone (opcional)
- E-mail alternativo para contato (opcional)
- Aceite dos Termos de Uso e Política de Privacidade (checkbox obrigatório — LGPD)
- Personalização e contato proativo: não são campos do formulário; começam ligados, com aviso antes do aceite, e são desligados em Conta (§10.1)

Funcionalidades disponíveis:

- Score de Produto
- Score de Categoria de Produto
- Relação de produtos de interesse com faixa de preço (diferenciada por conversão vs. não-conversão)
- Lista de possíveis produtos e categorias de interesse visível ao dono do catálogo
- Página inicial personalizada com produtos e categorias de maior probabilidade de compra
- CTA "Entrar em contato" (WhatsApp) habilitado

### 2.2 Pessoa Jurídica

Perfil destinado a empresas (B2B).

Dados de cadastro:

- CNPJ
- Razão social / Nome da empresa
- E-mail corporativo
- Número de telefone (opcional)
- E-mail alternativo para contato (opcional)
- Aceite dos Termos de Uso e Política de Privacidade (checkbox obrigatório — LGPD)
- Personalização e contato proativo: não são campos do formulário; começam ligados, com aviso antes do aceite, e são desligados em Conta (§10.1)

Funcionalidades disponíveis:

- Score de Produto
- Score de Categoria
- Relação de produtos de interesse com faixa de preço (diferenciada por conversão vs. não-conversão)
- Lista de possíveis produtos e categorias de interesse visível ao dono do catálogo
- Página inicial personalizada com produtos e categorias de maior probabilidade de compra
- CTA "Entrar em contato" (WhatsApp) habilitado

### 2.3 Visitante (Não Autenticado)

Usuário sem cadastro. Identificado por um UUID guardado no navegador por 30 dias, sujeito às restrições da LGPD.

Funcionalidades disponíveis:

- Score de Produto (persistido em `score_produto` com `visitante_id`; migrado para `usuario_id` no login via `POST /api/auth/migrar-historico`, ver §7)
- Score de Categoria (persistido em `score_categoria` com `visitante_id`; mesma lógica de migração)
- Página inicial com produtos e categorias de maior probabilidade de compra — usa Popularidade Global como base inicial, evoluindo para score comportamental conforme interações na sessão
- Pesquisa e filtros ordenados por maior possibilidade de compra

Funcionalidades indisponíveis:

- Relação de faixa de preço (calculada também para o visitante, mas exibida ao dono do catálogo só para clientes com conta)
- CTA "Entrar em contato"
- Persistência de histórico entre sessões além da janela do cookie (resolvida ao autenticar)

## 3. Métricas de Coleta de Dados

Para visitantes, as métricas comportamentais só são coletadas após consentimento explícito, no banner de cookies (LGPD). Para usuários autenticados, a coleta começa ligada com base em legítimo interesse e é desligada em Conta (§10.1). Nos dois casos, quem recusa no banner não tem coleta naquele navegador.

### 3.1 Métricas Comportamentais Diretas

| Métrica | Descrição | Peso Base Sugerido |
|---|---|---|
| Clique na página do produto | Registro de visualização de página de produto | Baixo |
| Favoritar produto | Intenção explícita de interesse | Alto ([13 — M21](13-MUDANCAS-DE-ESCOPO.md)) |
| Contato sobre produto visualizado | Alta intenção de compra — produto específico (CTA "Entrar em contato" na ficha) | Alto |
| Contato sobre lista de favoritos | Alta intenção de compra — múltiplos produtos acumulados (CTA "Entrar em contato" em /favoritos; proxy do antigo "carrinho") | Alto |
| Pesquisas do usuário | Termos buscados indicam interesse por categoria/produto — conta no produto quando o cliente abre um resultado da busca ([13 — M1](13-MUDANCAS-DE-ESCOPO.md)) | Médio |
| Filtros aplicados | Refinamento de busca indica preferência específica — filtro por categoria soma na nota da categoria ([13 — M2](13-MUDANCAS-DE-ESCOPO.md)) | Médio |
| Tempo ativo na página do produto | Engajamento prolongado indica interesse qualificado | Baixo ([13 — M21](13-MUDANCAS-DE-ESCOPO.md)) |
| Scroll depth | Até onde o usuário rolou a página — leitura completa indica interesse | Baixo-Médio |
| Retorno à mesma página (multi-sessão) | Visitas repetidas indicam intenção crescente — cada visita soma como visualização e, da segunda sessão em diante, também o peso de retorno, que começa em 0 ([13 — M18](13-MUDANCAS-DE-ESCOPO.md)) | Médio-Alto |
| Sequência de navegação | Produtos visitados em sequência revelam relação entre itens — **trabalho futuro** (Camada 3) | Médio |

### 3.2 Métricas Contextuais

- Sazonalidade — visualizações e buscas por categoria ao longo do tempo (**trabalho futuro**)
- Tempo entre visitas — a ausência prolongada aplica decaimento; o retorno soma os novos eventos e o peso de retorno (§3.1)

### 3.3 Histórico de Compras (Informado pelo Vendedor)

Veja seção 9 para detalhamento completo.

### 3.4 Heatmap (Em Avaliação)

O heatmap está em avaliação para implementação futura. O custo de implementação é elevado para o escopo de TCC. Recomenda-se deixar como Trabalho Futuro, dado que as demais métricas já cobrem o comportamento do usuário de forma satisfatória.

## 4. Sistema de Scoring

O sistema de scoring foi desenhado em quatro camadas complementares, ativadas conforme o volume de dados cresce. **As Camadas 1 e 2 estão implementadas; as Camadas 3 e 4 são trabalho futuro** (§13).

### 4.1 Arquitetura em Camadas (Pipeline de Scoring)

**Camada 1 — Popularidade Global (0 dados, sempre ativa)**

Fallback obrigatório para cold start, visitantes sem histórico e produtos sem interações individuais. Calculada conforme seção 6.

**Camada 2 — Regras Ponderadas com Decay Temporal (1+ interações — núcleo do sistema)**

Motor principal do sistema. Calcula o Score de Produto via soma ponderada das métricas comportamentais e do histórico de compras, com decaimento exponencial aplicado a cada interação (ver seção 5). Funciona com qualquer volume de dados a partir de uma única interação.

**Camada 3 — Regras Sequenciais + Grafo/PPR (trabalho futuro — 5+ interações, condicional ao volume de usuários)**

Módulo de enriquecimento estrutural. As Regras Sequenciais identificam padrões de co-ocorrência de navegação e compra, convertendo esses padrões em arestas ponderadas do grafo de produtos. O Personalized PageRank (PPR) propaga relevância por essa estrutura, permitindo recomendar produtos relacionados que o usuário ainda não visualizou diretamente.

Nota: esta camada só agrega valor real quando o catálogo possui volume suficiente de usuários ativos com histórico. Para catálogos B2B pequenos, pode permanecer inativa por tempo prolongado — ver seção 13.

**Camada 4 — Collaborative Filtering / Matrix Factorization (Trabalho Futuro — 50+ usuários)**

Técnicas de filtragem colaborativa (KNN, SVD, ALS) tornam-se viáveis apenas quando há massa crítica de usuários com histórico. Com o volume esperado de um catálogo B2B pequeno, essas técnicas produzem resultados ruidosos e são reservadas para evolução futura (ver seção 13).

### 4.2 Score de Produto

Calculado pela Camada 2. Cada produto recebe um score individual por usuário, como soma ponderada das métricas coletadas, com decaimento temporal aplicado a cada interação. O score é normalizado para o intervalo [0, 100].

Fórmula geral:

```
Score(produto) = Σ [ peso(métrica_i) × valor(métrica_i) × fator_decay(métrica_i) ]  ÷  Score_máximo  × 100
```

O fator_decay é calculado conforme descrito na seção 5. O Score_máximo é o valor teórico obtido se todas as métricas atingissem seu valor máximo sem decaimento, utilizado apenas para normalização. Na implementação, Score_máximo = soma dos pesos positivos das **métricas de produto**. `PESQUISA` conta no produto quando o cliente abre um resultado da busca (evento com `produtoId`); `FILTRO_APLICADO` por categoria soma na **nota da categoria** (`peso × decaimento ÷ Score_máximo × 100`, com o λ da categoria) e por isso fica fora do divisor de produto. Como a nota é dividida pela soma dos pesos, os pesos são relativos: uma ocorrência vale `peso ÷ Score_máximo × 100` pontos. Justificativas em [13 — M1 a M3](13-MUDANCAS-DE-ESCOPO.md).

### 4.3 Score de Categoria

Calculado como média ponderada logarítmica dos scores dos produtos pertencentes à categoria. A ponderação logarítmica reduz a distorção causada por um único produto com número muito alto de interações, mantendo ainda assim a proporcionalidade:

```
Score(categoria) = Σ [ Score(produto_i) × log(1 + interações_i) ]  ÷  Σ [ log(1 + interações_i) ]
```

Adicionalmente, se o usuário realizou qualquer conversão nos últimos 30 dias em produtos desta categoria, aplica-se um boost multiplicativo de 1,00× a 1,50× (persistido em `parametro_decay.boost_conversao`, ver [08 §4.16](08-MODELO-DE-DADOS.md)) sobre o Score de Categoria, pois conversão recente é o sinal de intenção mais forte disponível. Contato pelo WhatsApp e compra registrada ativam o boost.

Atenção: o boost pós-conversão é mais adequado para categorias de reposição frequente (insumos, consumíveis). Para categorias de equipamentos ou bens duráveis, uma conversão recente pode indicar necessidade já atendida — o dono do catálogo deve reduzir o boost dessas categorias para próximo de 1,00.

### 4.4 Grafo de Produtos e Regras Sequenciais (trabalho futuro)

A tabela `produto_aresta` já existe no banco, mas nenhum código a preenche ou consulta. Esta seção descreve o desenho previsto.

O grafo é composto por:

- Nós: produtos e categorias
- Arestas de co-ocorrência: criadas pelas Regras Sequenciais quando dois produtos são visitados em sequência na mesma sessão ou em sessões próximas
- Arestas de co-compra: criadas quando dois produtos aparecem no mesmo histórico de compras do cliente
- Arestas de pertencimento: produto → categoria

As Regras Sequenciais só criam arestas com peso confiável quando o padrão é observado em pelo menos 3 usuários distintos, evitando distorções por coincidência com poucos dados.

O PPR é executado por usuário a partir dos produtos com score mais alto (nós de origem), propagando relevância pelas arestas do grafo para identificar produtos relacionados com alta probabilidade de interesse, mesmo sem interação direta do usuário com eles.

### 4.5 Pesos Ajustáveis

Os pesos de cada métrica são configuráveis pelo dono do catálogo, permitindo ajuste fino conforme o tipo de negócio. A compra e o retorno ao produto têm peso próprio e ficam fora do divisor da nota: ajustá-los não muda o valor das outras métricas ([13 — M18](13-MUDANCAS-DE-ESCOPO.md)).

### 4.6 Mapeamento de Outputs por Algoritmo

| Output do Sistema | Algoritmo Principal | Algoritmo Auxiliar |
|---|---|---|
| Score de Produto | Regras Ponderadas + Decay Exponencial | Grafo/PPR (futuro) |
| Score de Categoria | Média Ponderada dos Scores dos Produtos | Pontos de filtro e boost pós-conversão |
| Faixa de Preço (conversão vs. não-conversão) | Regras Explícitas (mediana por tipo de evento) | — |
| Lista de interesse ao dono do catálogo | Ranking por Score de Produto | — |
| Página inicial personalizada | Score de Produto e de Categoria | PPR (futuro) |
| Página inicial — visitante | Popularidade Global | Score de sessão progressivo (interpolação) |
| Pesquisa e filtros ordenados | Re-ranking por Score de Produto | Menor id como critério de desempate |

## 5. Score Decay — Decaimento Temporal

Interações antigas têm menor relevância do que interações recentes. Um usuário que pesquisou intensamente um produto há 6 meses sem comprar deve ter esse sinal enfraquecido progressivamente. O decaimento é aplicado individualmente a cada registro de interação no cálculo do Score de Produto (seção 4.2).

Contexto B2B importante: ciclos de compra longos são a regra em mercados B2B. Um comprador de equipamentos ou insumos industriais pode levar 8 a 18 meses entre visitas ativas e fechamento de negócio. O sistema de decay deve ser calibrado cuidadosamente para não deprioritizar leads que estão em seu ciclo natural de decisão. O mecanismo de pausa de decay via evento de contato (seção 5.4) é especialmente crítico nesse contexto.

### 5.1 Modelo de Decaimento

Adota-se um modelo de decaimento exponencial negativo:

```
fator_decay = e^( −λ × dias_desde_interação )
```

Onde λ (lambda) é a taxa de decaimento, configurável pelo dono do catálogo por categoria (ou global com `categoria_id IS NULL`). Valores de referência:

| Valor de λ | Meia-vida aprox. | Perfil de uso |
|---|---|---|
| 0,005 | ~140 dias (~5 meses) | Produtos de ciclo de compra longo (máquinas, equipamentos) — recomendado para B2B |
| 0,0077 | 90 dias (~3 meses) | Uso geral — padrão ([13 — M21](13-MUDANCAS-DE-ESCOPO.md)) |
| 0,01 | ~70 dias (~2 meses) | Uso geral |
| 0,02 | ~35 dias (~1 mês) | Produtos de reposição frequente (insumos, consumíveis) |

### 5.2 Regras de Decaimento por Faixa Temporal

| Faixa de tempo | Comportamento | Observação |
|---|---|---|
| < 7 dias | Sem decaimento | fator = 1,0 |
| 7 a 90 dias | Decaimento gradual conforme λ configurado | fator = e^(−λ × dias) |
| 91 a 180 dias sem conversão | Decaimento acelerado | fator = e^(−2λ × dias): com λ = 0,0077, 0,25 no dia 91 e 0,06 no dia 180 |
| > 180 dias sem conversão | Score zerado / anulado | fator = 0 |
| Compras confirmadas | Sem decaimento | Padrão recorrente — peso mantido integral |
| Compras > 2 anos | Peso reduzido | Reflete possível mudança de perfil |
| Conversão recente (< 30 dias) | Decaimento pausado + boost de categoria | Boost configurado (1,00× a 1,50×) no Score de Categoria |

### 5.3 Interação do Decaimento com as Camadas de Algoritmo

O decaimento exponencial é aplicado exclusivamente na Camada 2 (Regras Ponderadas), pois opera sobre registros individuais de interação com timestamps. Os demais componentes interagem com o decay da seguinte forma:

- Popularidade Global (Camada 1): não usa fator_decay por interação — utiliza janelas temporais fixas (últimos 30 ou 90 dias) como mecanismo equivalente de filtragem de relevância
- Grafo/PPR (Camada 3, futuro): as arestas do grafo herdam o peso já decaído dos scores de produto da Camada 2, portanto o decay influencia indiretamente a propagação do PPR
- Regras Sequenciais (futuro): padrões de co-ocorrência muito antigos (> 180 dias sem reforço) são desconsiderados na criação de novas arestas, mas arestas existentes não são removidas automaticamente — apenas seu peso de origem fica reduzido
- Histórico de compras confirmadas: não sofre decaimento por interação. Compras acima de 2 anos valem metade, para refletir possível mudança de perfil do comprador

### 5.4 Reinicialização do Ciclo de Decaimento

O contato com o dono do catálogo pelo WhatsApp — Conversão Leve ou Forte (ver seção 8.1) — e a compra pausam o decaimento para o produto em questão. Isso é especialmente relevante no contexto B2B, onde negociações podem se estender por meses.

O ciclo de decaimento só é retomado se não houver novo contato nem compra durante a pausa, que o dono do catálogo configura de 0 a 180 dias (padrão 60). Isso evita que um lead em negociação ativa seja erroneamente deprioritizado por ausência de novas interações passivas durante o processo de decisão.

## 6. Fallback: Popularidade Global

Usuários novos ou visitantes sem histórico suficiente para gerar um score personalizado utilizam a Popularidade Global do catálogo como base de recomendação. Isso resolve o problema de cold start.

### 6.1 Como a Popularidade Global é Calculada

| Sinal | Peso |
|---|---|
| Número de visualizações do produto (últimos 30 dias) | Baixo |
| Número de favoritações (últimos 30 dias) | Médio |
| Número de contatos iniciados pelo produto (últimos 30 dias) | Alto |
| Quantidade de vendas registradas pelo dono do catálogo (últimos 90 dias) | Alto |

### 6.2 Transição do Fallback para Score Personalizado

A transição é gradual, não abrupta:

- 0–2 interações no histórico: 100% popularidade global
- 3–9 interações: interpolação linear, com peso pessoal (n − 2) ÷ 8
- 10+ interações: só o score pessoal (80% se ainda não houver nota gravada)

A contagem usa todo o histórico da pessoa, não só a visita atual. Por isso, quem já tem 10 ou mais interações volta direto para a ordenação pessoal. O cliente logado que já tem notas também: o peso pessoal dele é de no mínimo 80%, e os empates seguem a popularidade.

## 7. Migração de Histórico de Visitante

### 7.1 O Problema

Se um visitante navegar extensivamente pelo catálogo e depois criar uma conta ou fazer login, perder todo o histórico comportamental daquela sessão representa uma oportunidade desperdiçada de qualificação de lead.

### 7.2 Mecanismo de Identificação

O visitante é rastreado só pelo identificador do navegador (UUID), guardado por até 30 dias e enviado no header `X-Visitante-Cookie-Id`. Não há fingerprint ([13 — M20](13-MUDANCAS-DE-ESCOPO.md)). O aceite de cookies fica gravado no visitante: sem ele, o backend não abre sessão nem recebe eventos.

### 7.3 Lógica de Migração

- Ao criar conta ou fazer login, o sistema verifica se existe histórico de visitante associado ao identificador atual
- Se existir, exibe uma notificação ao usuário informando que o histórico de navegação será associado ao perfil (transparência LGPD)
- Usuário confirma ou rejeita a migração
- Se confirmado: histórico é migrado e associado ao perfil permanente
- Se rejeitado: o histórico anônimo é descartado — eventos com soft delete e sem os termos buscados, notas e faixa de preço apagadas, e o navegador esquece o visitante
- Se fechar o aviso (X ou Esc): nada muda, e a pergunta volta no próximo login

Situação especial — conflito de histórico:

- Eventos e sessões do visitante passam para o usuário, as notas do visitante são apagadas e as do usuário são **recalculadas** com o histórico inteiro, na mesma transação ([13 — M19](13-MUDANCAS-DE-ESCOPO.md)).

## 8. Faixa de Preço — Interesse com e sem Conversão

A faixa de preço ideal do usuário não deve ser calculada apenas com base nos produtos que ele visualizou — é necessário distinguir interesse que resultou em contato/compra (conversão) de interesse que não converteu, pois o segundo pode indicar que o preço está fora da faixa aceitável.

### 8.1 Definição de Conversão no Contexto do Sistema

| Evento | Tipo |
|---|---|
| Clicou em 'Entrar em contato' na ficha de um produto | Conversão Leve |
| Clicou em 'Entrar em contato' a partir da lista de favoritos (acumulando múltiplos produtos de interesse) | Conversão Forte |
| Compra registrada pelo dono do catálogo | Conversão Confirmada. Vale desde a primeira compra, na faixa de preço, no boost e no decaimento; os pontos na nota só a partir da terceira (§9.2) |
| Visualizou, favoritou, mas nunca contatou | Interesse sem Conversão |
| Visualizou repetidamente mas nunca favoritou nem contatou | Interesse Fraco / Possível Barreira de Preço |

### 8.2 Cálculo da Faixa de Preço

- Faixa com conversão: mediana dos preços dos produtos que geraram conversão (leve, forte ou confirmada)
- Faixa sem conversão: mediana dos preços dos produtos com interesse mas sem conversão
- Se a faixa sem conversão for sistematicamente acima da faixa com conversão: sinalizar ao dono do catálogo que o usuário pode ter sensibilidade a preço
- Exibir ao dono do catálogo as duas faixas separadamente com indicador visual de gap

Esta distinção é especialmente valiosa para B2B, onde o produto certo na faixa de preço errada pode ser a única barreira para o fechamento de negócio.

## 9. Histórico de Compras Informado pelo Dono do Catálogo

O dono do catálogo pode registrar manualmente o histórico de compras de cada cliente. Esta é uma das métricas de maior valor preditivo do sistema.

Cada compra soma na nota do produto o **peso da compra**, que o dono do catálogo configura. Ele começa igual ao do contato pelo WhatsApp e fica fora do divisor ([13 — M18](13-MUDANCAS-DE-ESCOPO.md)).

### 9.1 Dados Registrados por Linha de Compra

Cada submissão do formulário cria uma linha em `compra`, representando **um produto por compra** ([08 §5.6](08-MODELO-DE-DADOS.md)). Para registrar múltiplos itens vendidos no mesmo dia, o dono do catálogo repete o lançamento por produto.

- Produto comprado
- Categoria do produto (derivada do produto)
- Preço unitário
- Quantidade comprada
- Valor total da transação
- Data da compra

### 9.2 Threshold Mínimo de Registros

Com menos de 3 registros de compra para um determinado cliente, as compras não somam pontos na nota dele (a compra continua valendo como conversão, §8.1). Isso evita distorções causadas por amostras muito pequenas com peso elevado.

### 9.3 Decaimento no Histórico de Compras

- Compras confirmadas NÃO sofrem decaimento de score, pois representam padrão real de comportamento
- Compras com mais de 2 anos valem metade, para refletir possível mudança de perfil do comprador
- Categorias com compras em 2 ou mais datas (e o mínimo de 3 compras do §9.2) recebem um bônus configurável de 1,00× a 1,50×, que começa em 1,00×

## 10. LGPD, Cookies e Privacidade

Por se tratar de sistema que coleta dados comportamentais de usuários brasileiros, a conformidade com a Lei Geral de Proteção de Dados (Lei 13.709/2018) é obrigatória.

### 10.1 No Cadastro de Usuário Autenticado

- Checkbox obrigatório: aceite dos Termos de Uso e Política de Privacidade — sem aceite, o cadastro não é concluído
- Personalização (cookies comportamentais) e contato proativo começam **ligados** na conta nova, por **legítimo interesse** (LGPD art. 7º IX e art. 10), e não por consentimento: embutido no aceite, o consentimento seria nulo (art. 8º §4º). Contas já existentes ficam como estavam
- Antes do aceite, o modal traz os documentos completos; o que começa ligado e onde desligar estão na cláusula 4 dos Termos e na seção 4 da Política (art. 9º e art. 10 §2º). Um aviso em destaque, fora do texto, daria mais transparência e deve ser reavaliado na revisão jurídica
- Recusa no navegador prevalece: cookies comportamentais desligados na Política continuam desligados naquele navegador depois do cadastro
- Aceite da conta vale em navegador ainda sem escolha: ao entrar, o navegador adota o aceite e o banner não aparece. Conta que recusou ou nunca decidiu vê o banner normalmente
- Data e versão dos termos aceitos, e cada ligar ou desligar, são registrados no banco (`consentimento_lgpd`)
- O usuário desliga cada opção a qualquer momento em Conta, com efeito imediato:

| Opção desligada | O que para | O que a loja deixa de ver |
|---|---|---|
| Cookies comportamentais | Coleta e ordem personalizada do catálogo (volta à popularidade) | Nota, categoria, próxima compra, última atividade e faixa de preço; o cliente sai dos leads, do gráfico de níveis e da prévia |
| Contato proativo | Contato comercial por iniciativa da loja | E-mail, telefone, CPF/CNPJ e idade; o cliente sai dos leads |

Nome e compras registradas pela loja continuam visíveis (relação comercial). A ocultação é feita na consulta, para que busca, filtro e ordenação também não revelem o dado.

**Teste de balanceamento (resumo)**

| Etapa | Avaliação |
|---|---|
| Finalidade | Ordenar o catálogo e priorizar o atendimento de quem criou conta para falar com a loja; não há publicidade de terceiros nem venda de dados |
| Necessidade | Só eventos do próprio catálogo; sem IP, sem fingerprint, sem dado sensível |
| Expectativa | Quem cria conta o faz para negociar com a loja; a cláusula 4 dos Termos, exibida no modal, avisa antes do aceite |
| Salvaguardas | Desligar em um clique, com efeito imediato e sem perda de acesso; recusa do banner respeitada; dados ocultos do admin; maiores de 18 |

**Limite conhecido:** o guia de cookies da ANPD recomenda consentimento para cookies não necessários; para o visitante ele é exigido. Antes de uso comercial, o teste deve ser revisto por um advogado.

### 10.2 Para Visitantes — Banner de Cookies

- Exibir banner de consentimento de cookies na primeira visita
- Um botão, **Aceitar cookies e continuar**, e o link Privacidade. Recusar ou mudar a escolha é no switch da seção 4 da Política (visitante) ou na aba Privacidade da conta ([13, M23](13-MUDANCAS-DE-ESCOPO.md))
- Cookies essenciais (sessão, preferências básicas): não requerem consentimento
- Cookies comportamentais (rastreamento para score): requerem consentimento explícito
- Se visitante rejeitar cookies comportamentais: score não é calculado; recomendação usa apenas popularidade global
- Preferência de cookies é armazenada por 12 meses

### 10.3 Direitos do Titular

O sistema deve prever mecanismos para atender os direitos previstos na LGPD:

- Acesso: usuário pode visualizar quais dados foram coletados sobre ele
- Correção: usuário pode editar seus dados cadastrais
- Exclusão: usuário pode excluir a conta a qualquer momento; os dados identificadores são apagados e o histórico fica anonimizado, com as compras mantidas por obrigação fiscal (detalhes em [15 §6](15-LGPD.md))
- Portabilidade: cópia dos dados em formato acessível (JSON), pedida por e-mail e gerada pelo admin (`GET /api/admin/usuarios/{id}/exportar`)
- Oposição: usuário pode desabilitar a coleta comportamental mantendo o cadastro ativo

## 11. Edge Cases e Decisões de Projeto

| Situação | Decisão / Tratamento |
|---|---|
| Usuário novo sem histórico | Usar Popularidade Global como fallback. Transição gradual para score pessoal conforme interações acumulam. |
| Visitante que cria conta após navegar | Oferecer migração do histórico de sessão. Usuário confirma ou rejeita. Ver seção 7. |
| Histórico de compras com menos de 3 registros | Métrica anulada automaticamente (peso = 0%). Não distorce score. |
| Produto visualizado repetidamente mas nunca convertido | Sinalizar possível barreira de preço. Exibir na faixa 'interesse sem conversão'. |
| Score de produto muito antigo (> 6 meses sem ação) | Sem conversão, o fator é 0 após 180 dias; com conversão, segue o decaimento exponencial. |
| Usuário que favorita muitos produtos sem nunca contatar | Favoritar sozinho não chega a Quente: olhar e favoritar é Frio; ler e favoritar, Morno. O score só dispara com outros sinais. |
| Vendedor com zero registros de histórico de compras | Métrica de histórico completamente anulada. Score baseado 100% em comportamento. |
| Dois usuários com o mesmo dispositivo/rede | Vale o identificador do navegador e o login. |
| Usuário revoga consentimento de cookies após acumular histórico | Parar a coleta e o uso imediatamente: catálogo por popularidade e interesses ocultos do admin. Histórico existente é mantido para fins estatísticos; para apagá-lo, o usuário deve excluir a conta ([08 §5.2](08-MODELO-DE-DADOS.md)). |
| Lead B2B em negociação ativa sem novas interações passivas | Decay pausado enquanto houver contato ou compra dentro da pausa configurada (60 dias por padrão). Ver seção 5.4. |
| Boost pós-conversão em categoria de bens duráveis | Dono do catálogo deve reduzir `parametro_decay.boost_conversao` para próximo de 1,00 nessas categorias, onde conversão recente indica necessidade já atendida. |
| Camada 3 (PPR) não implementada | Trabalho futuro. As Camadas 1 e 2 são suficientes para catálogos B2B pequenos. |

## 12. Funcionalidades por Tipo de Usuário

| Funcionalidade | Visitante | Pessoa Física | Pessoa Jurídica |
|---|---|---|---|
| Score de Produto | Sim (sessão) | Sim | Sim |
| Score de Categoria | Sim (sessão) | Sim | Sim |
| Página inicial personalizada | Sim (popularidade global + sessão) | Sim | Sim |
| Pesquisa e filtros ordenados por score | Sim | Sim | Sim |
| Faixa de preço ideal | Não | Sim | Sim |
| Distinção conversão vs. não-conversão | Não | Sim | Sim |
| CTA "Entrar em contato" | Não | Sim | Sim |
| Lista de interesse visível ao dono do catálogo | Não | Sim | Sim |
| Histórico de compras registrado pelo dono do catálogo | Não | Sim | Sim |
| Migração de histórico de visitante | — | Sim (ao criar conta ou entrar) | Sim (ao criar conta ou entrar) |
| Persistência entre sessões | Sim, por 30 dias no mesmo navegador | Sim | Sim |
| LGPD — aceite de termos | Banner de cookies | Checkbox no cadastro | Checkbox no cadastro |

## 13. Trabalhos Futuros

Os seguintes itens foram identificados como fora do escopo do TCC mas representam evoluções naturais do sistema:

- Heatmap de atenção nas páginas de produto — custo de implementação elevado, ganho marginal dado as métricas já existentes
- Collaborative Filtering (KNN / Matrix Factorization) — recomendação baseada em similaridade entre usuários com perfis parecidos. Pressupõe matriz usuário×produto minimamente densa; viável a partir de ~50 usuários com histórico consistente. Identificada como a evolução natural da Camada 3 do sistema de scoring
- Integração com CRM externo — exportar leads qualificados diretamente para sistemas como Pipedrive ou HubSpot
- Score de sazonalidade automático — detecção automática de padrões sazonais por categoria
- Notificações proativas ao dono do catálogo — alertas quando usuário atinge threshold de score para um produto
- Boost pós-conversão configurável por `tipo_conversao` (LEVE/FORTE/CONFIRMADA) — hoje o modelo persiste um único `boost_conversao` por categoria
- A/B testing de pesos de métricas — experimentação para otimizar os pesos do modelo de scoring
- Modelo de machine learning — substituição gradual das regras manuais por modelo preditivo treinado com dados históricos
- Ajuste automático de λ por categoria — aprendizado da taxa de decaimento ideal com base no histórico de conversões da própria categoria
- Camada 3 (Grafo/PPR) como funcionalidade condicional ao volume — ativação automática quando o catálogo atingir densidade mínima de usuários e interações para resultados confiáveis
