# 15 — LGPD: como o sistema cumpre a Lei 13.709/2018

O catálogo coleta dados de navegação para ordenar os produtos e mostrar à loja quem tem interesse em quê. Por isso a LGPD se aplica do cadastro ao painel do admin. Este documento segue a lei por assunto e, para cada exigência, mostra o que o sistema faz e onde isso está no código.

As decisões que mudaram a especificação original estão no [13 — Mudanças de escopo](13-MUDANCAS-DE-ESCOPO.md) (M20, M22, M23). A regra de negócio completa está no [04 §10](04-ESPECIFICACAO-TECNICA.md).

## 1. Papéis

| Papel | Quem |
|---|---|
| Controladora | Renova Retífica de Motores (Jaraguá do Sul, SC), representada por **Paulo José Lenckulh** |
| Canal do titular | E-mail da loja indicado na Política de Privacidade; os pedidos são atendidos pelo responsável |
| Encarregado | Não nomeado: agente de pequeno porte é dispensado de indicar encarregado, desde que mantenha um canal de comunicação com o titular (Resolução CD/ANPD nº 2/2022, art. 11) |
| Titulares | Clientes PF e PJ com conta (maiores de 18 anos) e visitantes sem conta |

O sistema **não** trata dado sensível (art. 5º, II) nem dado de meio de pagamento: não existe checkout, e as compras são registradas pela loja.

## 2. Princípios (art. 6º)

| Princípio | Como aparece no sistema |
|---|---|
| Finalidade e adequação | Os dados servem para ordenar o catálogo e priorizar o atendimento. Não há publicidade de terceiros nem venda de dados. A personalização não muda preço nem esconde produto |
| Necessidade | Só eventos do próprio catálogo (ver, rolar, buscar, filtrar, favoritar, chamar no WhatsApp). **Sem IP e sem fingerprint**: as colunas previstas foram removidas ([V017](../database/migrations/V017__remove_sessao_ip_hash.sql), [V022](../database/migrations/V022__visitante_aceite.sql); M20) |
| Livre acesso e transparência | Termos e Política completos no modal do cadastro, antes do aceite, e na página `/privacidade` ([LegalConteudo.tsx](../frontend/components/LegalConteudo.tsx)) |
| Qualidade | O próprio cliente corrige os dados em Conta |
| Segurança e prevenção | Ver a seção 8 |
| Não discriminação | A nota de interesse só ordena a vitrine e o atendimento; não nega acesso nem altera condições |
| Responsabilização | Cada aceite e cada revogação ficam registrados com data e versão dos termos (seção 4) |

## 3. Bases legais (art. 7º)

A tabela segue a seção "Finalidades e bases legais" da Política ([LegalConteudo.tsx:92-100](../frontend/components/LegalConteudo.tsx#L92-L100)).

| Finalidade | Base legal |
|---|---|
| Manter a conta e atender o cliente | Execução de contrato ou de procedimentos preliminares (art. 7º, V) |
| Personalizar o catálogo de quem tem conta e mostrar à loja um resumo dos interesses | Legítimo interesse (art. 7º, IX) |
| Contato comercial por iniciativa da loja | Legítimo interesse (art. 7º, IX) |
| Personalizar para o visitante e associar esse histórico à conta criada depois | Consentimento (art. 7º, I) |
| Segurança e prevenção a fraudes | Legítimo interesse (art. 7º, IX) |
| Obrigação legal e exercício regular de direitos | Art. 7º, II e VI |

## 4. Consentimento (art. 8º) e legítimo interesse (art. 10)

**Registro.** A tabela `consentimento_lgpd` é **só de inserção**. Cada aceite ou revogação é uma linha nova, com tipo, valor, versão dos termos e data. O consentimento vigente é a linha mais recente de cada tipo. A data é sempre a do servidor, para um relógio errado no navegador não anular uma revogação ([ContaService.java:134-154](../backend/src/main/java/com/catalogo/lgpd/service/ContaService.java#L134-L154)). Os tipos são `TERMOS_USO`, `POLITICA_PRIVACIDADE`, `COOKIES_COMPORTAMENTAIS` e `CONTATO_PROATIVO` ([V001](../database/migrations/V001__create_enums.sql)).

**Cadastro.** Sem o aceite dos Termos e da Política, a conta não é criada. O cadastro grava as quatro linhas ([AuthService.java:121-126](../backend/src/main/java/com/catalogo/auth/service/AuthService.java#L121-L126)). Personalização e contato proativo começam **ligados**, por legítimo interesse e não por consentimento: embutido no aceite dos termos, o consentimento seria genérico e, portanto, nulo (art. 8º, §4º). O aviso vem antes do aceite, na cláusula 4 dos Termos e na seção 4 da Política (art. 10, §2º). O teste de balanceamento (finalidade, necessidade, expectativa e salvaguardas) está no [04 §10.1](04-ESPECIFICACAO-TECNICA.md).

**Revogação e oposição (art. 8º, §5º; art. 18, §2º).** Em Conta → Privacidade, cada opção tem um switch, com efeito imediato e sem perder o acesso ([ContaTela.tsx:305-339](../frontend/app/(public)/conta/_components/ContaTela.tsx#L305-L339)):

| Opção desligada | O que para | O que a loja deixa de ver |
|---|---|---|
| Cookies comportamentais | Coleta de eventos e ordem personalizada (volta à popularidade) | Notas, categoria de interesse, última atividade e faixa de preço; o cliente sai dos leads, das barras de nível e da prévia |
| Contato proativo | Contato comercial por iniciativa da loja | E-mail, telefone, CPF/CNPJ e idade; o botão de WhatsApp fica desabilitado |

**O backend não confia no front.** Sem o aceite dos cookies comportamentais, o evento e a abertura de sessão recebem **403 `CONSENT_REQUIRED`** ([ConsentimentoService.java:144-160](../backend/src/main/java/com/catalogo/auth/service/ConsentimentoService.java#L144-L160)). Cliente logado que desligou os cookies é tratado sem histórico no catálogo ([CatalogService.java:94-98](../backend/src/main/java/com/catalogo/catalog/service/CatalogService.java#L94-L98)). Entre a conta e o navegador vale **o mais restritivo**: o navegador só define a escolha da conta que nunca decidiu.

## 5. Cookies e visitante

- **Banner:** "Aceitar cookies e continuar" e o link para a Política (M23). Recusar ou mudar a escolha é no switch da seção 4 da Política (visitante) ou na aba Privacidade da conta. O rodapé tem o link "Preferências de cookies" para esse switch.
- **Essenciais** (autenticação, segurança, registro da escolha) ficam sempre ativos. **Comportamentais** só com aceite. Não há cookie de publicidade de terceiros.
- **Prova do aceite do visitante:** a data fica em `visitante.aceite_cookies_em` ([V022](../database/migrations/V022__visitante_aceite.sql)). Sem ela, o backend recusa a sessão e o evento.
- **Migração do histórico:** ao entrar, o visitante decide se o histórico anônimo passa para a conta. Se recusa, os eventos são descartados e os termos buscados apagados ([MigracaoHistoricoService.java](../backend/src/main/java/com/catalogo/visitante/service/MigracaoHistoricoService.java)).

**Retenção (arts. 15 e 16)**, conforme a seção "Retenção" da Política ([LegalConteudo.tsx:160-171](../frontend/components/LegalConteudo.tsx#L160-L171)):

| Dado | Prazo |
|---|---|
| Dados da conta | Enquanto a conta existir. Na exclusão, os identificadores são apagados (seção 6) |
| Navegação sem conta | O identificador do navegador expira em 30 dias. O histórico fica guardado sem prazo definido, sem nome, e-mail ou IP, e deixa de ser associado ao navegador |
| Escolha de cookies | 12 meses; depois o banner pergunta de novo |
| Compras registradas | Mantidas mesmo após a exclusão da conta, por obrigação fiscal (art. 16, I) |
| Logout | O token encerrado fica numa lista de revogados até vencer; um job diário apaga os vencidos |

## 6. Direitos do titular (arts. 18 e 19)

| Direito | Como o sistema atende | Onde |
|---|---|---|
| Confirmação e acesso (art. 18, I e II) | Cópia completa em JSON, pedida pelo canal de e-mail (Ajuda → "Pedir por e-mail"), com resposta em até 15 dias (art. 19, II) | [Ajuda.tsx:218-226](../frontend/components/Ajuda.tsx#L218-L226); `GET /api/admin/usuarios/{id}/exportar` ([AdminUsuarioController.java:65-70](../backend/src/main/java/com/catalogo/admin/controller/AdminUsuarioController.java#L65-L70)) |
| Correção (III) | O cliente edita nome, telefone, e-mail alternativo, idade e senha em Conta. E-mail e documento são corrigidos pela loja, a pedido | `PATCH /api/conta` ([ContaService.java:93-132](../backend/src/main/java/com/catalogo/lgpd/service/ContaService.java#L93-L132)) |
| Portabilidade (V) | JSON com usuário, consentimentos, favoritos, eventos, compras e solicitações. A API do cliente também gera CSV, protegido contra injeção de fórmula | [ContaService.java:156-225](../backend/src/main/java/com/catalogo/lgpd/service/ContaService.java#L156-L225) e [342-351](../backend/src/main/java/com/catalogo/lgpd/service/ContaService.java#L342-L351) |
| Eliminação (VI) | Exclusão imediata pela própria conta, por anonimização (abaixo) | `DELETE /api/conta` ([ContaService.java:254-281](../backend/src/main/java/com/catalogo/lgpd/service/ContaService.java#L254-L281)) |
| Revogação do consentimento (IX) e oposição (§2º) | Switches em Conta → Privacidade, com efeito imediato | Seção 4 |
| Informação sobre compartilhamento (VII) | A Política lista com quem os dados são compartilhados: fornecedores de tecnologia e autoridades | [LegalConteudo.tsx:146-156](../frontend/components/LegalConteudo.tsx#L146-L156) |
| Pedidos formais | Tabela `solicitacao_lgpd` (exportação, exclusão, revogação, correção), com status e data de atendimento. Ao atender uma exclusão, a conta é anonimizada; ao atender uma revogação, os consentimentos são revogados | `/api/admin/solicitacoes-lgpd` |

**Como a exclusão funciona.** A conta não é apagada fisicamente, ela é **anonimizada**:
- nome, razão social, CPF, CNPJ, telefone, e-mail alternativo e idade são apagados;
- o e-mail vira `anon_{id}@removido.local`, o que libera o original para um novo cadastro;
- a senha vira um valor que nunca confere, e o token em uso deixa de valer na próxima requisição;
- favoritos, eventos e compras recebem soft delete; os termos buscados e o navegador (`user_agent`) das sessões são apagados;
- a operação trava a linha do usuário, e o worker descarta eventos que ainda estavam na fila ([EventoPersistWorker.java:65-70](../backend/src/main/java/com/catalogo/scoring/worker/EventoPersistWorker.java#L65-L70)).

As compras ficam porque são histórico comercial, com guarda fiscal (art. 16, I); por isso a tabela `compra` usa `ON DELETE RESTRICT`. As constraints que exigiam CPF e nome em toda conta PF (e CNPJ e razão social em PJ) passaram a valer só para conta ativa, para a anonimização ser possível ([V016](../database/migrations/V016__usuario_anonimizado_chk.sql)).

## 7. Decisões automatizadas e perfil (art. 20)

A nota de interesse (0 a 100) é um perfil de comportamento. Ela é usada só para:
- ordenar o catálogo para o próprio cliente;
- mostrar à loja quem priorizar no atendimento.

Ela não altera preço, não restringe produto e não decide nada sozinha: quem decide se e como falar com o cliente é a pessoa da loja. A Política informa o direito de pedir revisão (art. 20), e desligar os cookies comportamentais desliga a personalização na hora. Os critérios da nota (pesos, decaimento, níveis) estão documentados no [04](04-ESPECIFICACAO-TECNICA.md) e podem ser consultados pela loja na tela de Configuração.

## 8. Segurança (art. 46)

| Medida | Onde |
|---|---|
| Senha com BCrypt (hash lento com salt), de 6 a 72 bytes | [SecurityConfig.java](../backend/src/main/java/com/catalogo/config/SecurityConfig.java), [DadosConta.java](../backend/src/main/java/com/catalogo/shared/DadosConta.java) |
| JWT de 24 h; o logout revoga o token, e trocar a senha derruba as outras sessões | [V021](../database/migrations/V021__sessoes_revogadas.sql), [JwtAuthenticationFilter.java](../backend/src/main/java/com/catalogo/auth/security/JwtAuthenticationFilter.java) |
| Conta excluída perde o acesso na hora: o filtro relê o usuário a cada requisição | [JwtAuthenticationFilter.java:101-103](../backend/src/main/java/com/catalogo/auth/security/JwtAuthenticationFilter.java#L101-L103) |
| Papéis por rota: `/api/admin/**` só para ADMIN; conta e favoritos só para PF e PJ | [SecurityConfig.java:52-67](../backend/src/main/java/com/catalogo/config/SecurityConfig.java#L52-L67) |
| Limite de requisições contra força bruta (5/min nas rotas de autenticação) | [RateLimitFilter.java](../backend/src/main/java/com/catalogo/config/RateLimitFilter.java) |
| Login e recuperação de senha não revelam se o e-mail existe | [AuthService.java](../backend/src/main/java/com/catalogo/auth/service/AuthService.java) |
| Código de recuperação por e-mail, nunca no log, válido por 2 h e de uso único | [EmailService.java](../backend/src/main/java/com/catalogo/auth/service/EmailService.java) |
| Erro sem stack trace para o cliente; o log omite a query string (a busca do admin pode ter CPF) | [GlobalExceptionHandler.java](../backend/src/main/java/com/catalogo/shared/GlobalExceptionHandler.java) |
| Upload aceito só pelos magic bytes (JPEG, PNG, WebP) | [ImagemArquivoService.java:53-57](../backend/src/main/java/com/catalogo/catalog/service/ImagemArquivoService.java#L53-L57) |

## 9. O que a loja vê (minimização interna)

A ocultação da seção 4 é feita **na própria consulta ao banco**, e não só na tela: um `CROSS JOIN LATERAL` lê o consentimento vigente de cada cliente ([AdminAnalyticsRepository.java:31-45](../backend/src/main/java/com/catalogo/admin/repository/AdminAnalyticsRepository.java#L31-L45)). Assim, busca, filtro e ordenação também não revelam o dado oculto. Vale para a lista de clientes, o detalhe, o dashboard, os leads e a prévia da Configuração. Nome e compras continuam visíveis, porque fazem parte da relação comercial. No detalhe, a tela explica o motivo: "O cliente optou por não compartilhar o contato" ou "…seus interesses".

## 10. Limites conhecidos

- Os pedidos formais (`solicitacao_lgpd`) e a cópia dos dados são atendidos pela loja via API, sem tela no painel.
- Um visitante que desliga os cookies para de gerar eventos, mas as notas que já tinha continuam influenciando a ordem do catálogo naquele navegador até o identificador expirar.
- A anonimização mantém as observações livres das compras e das solicitações; a loja deve evitar dado pessoal nesses campos.
- Não há procedimento escrito de resposta a incidente (art. 48). A Política só informa que o titular e a ANPD serão comunicados.
