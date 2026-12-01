# Backend — Catálogo Inteligente

API REST em **Spring Boot 4.1 / Java 25**. Recebe os eventos de navegação e os publica no RabbitMQ; um worker no mesmo processo grava cada evento e recalcula as notas de interesse. Também atende o catálogo, as contas, o painel do admin e os direitos LGPD.

Pacotes por domínio em `src/main/java/com/catalogo/`: `auth`, `visitante`, `catalog`, `eventos`, `scoring`, `admin`, `lgpd`, mais `config` e `shared`.

## Pré-requisitos

- JDK 25 (fixado em [mise.toml](../mise.toml); sem ele, o Gradle baixa pela toolchain).
- Postgres e RabbitMQ no ar, com as migrations aplicadas ([database/](../database/README.md)). A aplicação **não** roda migrations.

## Rodar

```bash
./gradlew bootRun
```

Confira em `GET http://localhost:8080/api/health` → `{ "status": "UP" }`.

## Perfis e variáveis

| Perfil | Quando | Variáveis |
|---|---|---|
| `dev` (padrão) | Local | Nenhuma: usa o `database/` com as senhas padrão |
| `prod` | Implantação | `SPRING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD`; `SPRING_RABBITMQ_HOST`, `_PORT`, `_USERNAME`, `_PASSWORD`; `JWT_SECRET` (opcional `JWT_EXPIRATION_MS`) |

E-mail (recuperação de senha): `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_AUTH`, `MAIL_STARTTLS`, `MAIL_FROM`. O padrão é `localhost:1025`, o Mailpit do `database/`.

## Testes

```bash
./gradlew test jacocoTestCoverageVerification
```

O mesmo gate do CI: cobertura mínima de 75% das linhas (sem DTOs, entidades, repositórios e configs). Os testes não precisam de banco nem de RabbitMQ.

## Documentação

- Arquitetura, segurança, mensageria e ADRs: [docs/12](../docs/12-ARQUITETURA-BACKEND.md)
- Rotas: [docs/11](../docs/11-API-ENDPOINTS.md)
- Motor de score: [docs/04](../docs/04-ESPECIFICACAO-TECNICA.md)
