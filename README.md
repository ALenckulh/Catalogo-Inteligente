# Catálogo Inteligente B2B

> **Predição de Intenção de Compra em Catálogos B2B com Sistema de Recomendação Baseado em Scoring**

[![Status](https://img.shields.io/badge/status-em%20desenvolvimento-yellow)](.)
[![CI](https://github.com/ALenckulh/Catalogo-Inteligente/actions/workflows/ci.yml/badge.svg)](https://github.com/ALenckulh/Catalogo-Inteligente/actions/workflows/ci.yml)
[![Next.js](https://img.shields.io/badge/Next.js-16-black?logo=nextdotjs)](https://nextjs.org/)
[![React](https://img.shields.io/badge/React-19-61DAFB?logo=react)](https://react.dev/)
[![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4-6DB33F?logo=springboot)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript)](https://typescriptlang.org/)
[![Licença](https://img.shields.io/badge/licença-MIT-green)](./LICENSE)

## O que é

Trabalho de Conclusão de Curso em Engenharia de Software (Centro Universitário Católica de Santa Catarina, linha de portfólio **Web Apps**).

É um **catálogo B2B**, não uma loja virtual: não tem carrinho nem pagamento, e a negociação fecha no WhatsApp. O sistema registra como cada pessoa navega, calcula uma **nota de intenção de compra** por produto e por categoria e usa essa nota para dois fins: personalizar a vitrine do comprador e entregar à loja uma **lista de leads priorizados**.

A nota vem de **regras ponderadas com decaimento temporal**, calibradas para o ciclo longo das compras B2B: o contato com a loja pausa o decaimento enquanto a negociação está aberta. Funciona sem histórico prévio, já a partir das primeiras interações. Os dados de demonstração são de uma retífica de motores (Renova). Problema, hipótese e objetivos: [docs/01](./docs/01-VISAO-GERAL.md).

## Como funciona

```
Navegação → API → RabbitMQ → worker (grava o evento e recalcula a nota) → PostgreSQL → vitrine e painel do admin
```

- **Vitrine personalizada:** quem chega vê os produtos mais populares; conforme interage, a ordem passa a seguir a sua nota.
- **Painel do admin:** dashboard, leads, detalhe de cada cliente, produtos, registro de compras e configuração dos pesos e da meia-vida, com prévia do impacto.
- **LGPD:** aceite registrado, opções de privacidade com efeito imediato, dados ocultos do admin quando o cliente desliga, cópia e exclusão da conta ([docs/15](./docs/15-LGPD.md)).
- **Visitante anônimo:** o histórico pode ser associado à conta criada depois, se a pessoa permitir.

## Estrutura do repositório

| Pasta | Conteúdo |
|---|---|
| [frontend/](./frontend/README.md) | Next.js: vitrine pública e painel do admin |
| [backend/](./backend/README.md) | Spring Boot: API REST, worker do RabbitMQ e motor de score |
| [database/](./database/README.md) | Docker Compose (Postgres, RabbitMQ), migrations Flyway e dados de demonstração |
| [docs/](./docs/README.md) | Documentação do TCC: requisitos, especificação, arquitetura, API, LGPD |
| `scripts/` | Publicação dos docs na wiki do GitHub |
| `.github/` | CI: testes, cobertura e SonarCloud |

## Stack

| Camada | Tecnologia |
|---|---|
| Frontend | Next.js 16, React 19, TypeScript, Ant Design 6, Tailwind CSS 4 |
| Backend | Java 25, Spring Boot 4.1, Spring Security + JWT |
| Dados | PostgreSQL 16, Flyway |
| Mensageria | RabbitMQ |

## Rodar localmente

Pré-requisitos: Node.js 20+, JDK 25 e Docker Desktop. Cada passo parte da raiz do repositório.

```bash
# 1. Banco e fila
cd database && cp .env.example .env
docker compose up -d postgres rabbitmq
docker compose run --rm flyway migrate

# 2. API (http://localhost:8080), num terminal próprio
cd backend && ./gradlew bootRun

# 3. Dados de demonstração (opcional, com a API no ar)
bash database/seed/recarregar-demo.sh

# 4. Front (http://localhost:3000), num terminal próprio
cd frontend && cp .env.example .env.local && npm install && npm run dev
```

Contas de demonstração: admin `admin@catalogo.local` / `admin123`; clientes com a senha `demo123` (ex.: `juliana.rpereira@gmail.com`). Detalhes em cada README.

## Documentação

- [docs/README.md](./docs/README.md): índice e ordem de leitura.
- [docs/PORTFOLIO.md](./docs/PORTFOLIO.md): linha de portfólio, CI e SonarCloud.

## Autora

**Ana Paula Lenckulh** — [lenckulh.ola@gmail.com](mailto:lenckulh.ola@gmail.com)
Centro Universitário Católica de Santa Catarina, Jaraguá do Sul, SC. Licença [MIT](./LICENSE).
