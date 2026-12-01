# Portfólio — Catálogo Inteligente

Alinhamento com o [Playbook da Católica SC](https://github.com/CatolicaSC-Portfolio/The-Portfolio-Playbook). Visão geral do projeto e como rodar: [README da raiz](../README.md); documentação completa: [índice](README.md).

## Linha de projeto

**Web Apps** ([direction oficial](https://github.com/CatolicaSC-Portfolio/The-Portfolio-Playbook/blob/main/directions/portfolio-directions-webapp.md)): aplicação web completa (Next.js + Spring Boot + PostgreSQL), com mensageria e área administrativa. Não é da linha **IA**: o motor entregue é scoring por regras com decaimento, não um modelo treinado.

## Posicionamento

Não é um e-commerce genérico (tema que o Playbook pede para evitar): não tem carrinho, frete nem pagamento. É um **catálogo B2B** que coleta o comportamento de visitantes e clientes, calcula a intenção de compra e entrega **leads priorizados** à loja; a venda fecha fora, no WhatsApp.

## Diferenciais técnicos

| Item | Papel |
|---|---|
| RabbitMQ | Eventos gravados e notas recalculadas de forma assíncrona; a API responde sem esperar |
| Dashboard admin | KPIs, leads, detalhe por cliente, produtos, compras e configuração dos pesos com prévia |
| JWT | Login de cliente e de admin, com revogação no logout |
| LGPD | Aceite registrado, opções de privacidade, ocultação no admin, cópia e exclusão por anonimização ([15-LGPD](15-LGPD.md)) |

## CI / SonarCloud

Workflow [`.github/workflows/ci.yml`](../.github/workflows/ci.yml), em push e PR para `main`, com três jobs:

| Job | Gate |
|---|---|
| `backend` | `./gradlew test jacocoTestCoverageVerification` (≥ 75% de linhas) |
| `frontend` | lint, typecheck e `npm run test:coverage` (≥ 25%) |
| `sonar` | Análise no SonarCloud, depois dos dois |

**Configurar o SonarCloud (uma vez):**
1. Importar o repositório `ALenckulh/Catalogo-Inteligente` no [SonarCloud](https://sonarcloud.io).
2. Em GitHub → Settings → Secrets and variables → Actions, criar o secret `SONAR_CLOUD` com o token.
3. Conferir se `sonar.organization` e `sonar.projectKey` em [`sonar-project.properties`](../sonar-project.properties) batem com o projeto criado.

Sem o secret, `backend` e `frontend` continuam validando o código; só o `sonar` falha.

## Pendências

- Observabilidade: hoje há só o `GET /api/health`.
