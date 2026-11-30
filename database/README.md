# Banco de dados — Catálogo Inteligente

Docker Compose com PostgreSQL 16, RabbitMQ e Flyway, mais duas ferramentas opcionais (Mailpit e pgAdmin). O schema é criado só pelas migrations em `migrations/` e segue o [docs/08](../docs/08-MODELO-DE-DADOS.md).

## Subir

Com o Docker Desktop rodando, nesta pasta:

```bash
cp .env.example .env                  # usuário e senha padrão
docker compose up -d postgres rabbitmq
docker compose run --rm flyway migrate
```

O `migrate` aplica as migrations pendentes (hoje até a V023) e pode ser repetido sem risco. Rode-o de novo sempre que puxar uma migration nova: o backend não aplica migrations.

## Serviços

| Serviço | Endereço | Acesso |
|---|---|---|
| PostgreSQL | `localhost:5432`, banco `catalogo` | `catalogo` / `catalogo` |
| RabbitMQ | `localhost:5672`, painel em <http://localhost:15672> | `guest` / `guest` |
| Mailpit (opcional) | SMTP `localhost:1025`, caixa em <http://localhost:8025> | Recebe o código da recuperação de senha |
| pgAdmin (opcional) | <http://localhost:5050> | `admin@catalogo.local` / `admin`; servidor `postgres:5432` |

Os opcionais sobem com `docker compose --profile tools up -d mailpit pgadmin`. As senhas vêm do `.env`.

Para abrir o `psql`: `docker compose exec postgres psql -U catalogo -d catalogo`.

## Dados de demonstração

- **Admin** (criado pela V011, só para desenvolvimento): `admin@catalogo.local` / `admin123`.
- **Personas:** com o Postgres e o backend no ar, rode a partir da raiz do repositório:

  ```bash
  bash database/seed/recarregar-demo.sh
  ```

  O script recria 24 clientes (senha `demo123`) e 15 visitantes, com navegação, favoritos, contatos e compras, e pede ao backend o recálculo das notas. As datas são relativas a hoje: rode na véspera da apresentação.

## Migrations

- Nome: `V{numero}__{descricao}.sql`, por exemplo `V024__add_coluna_x.sql`.
- **Nunca edite uma migration já aplicada**: o Flyway confere o checksum e recusa. Mude o schema com uma migration nova.
- `docker compose run --rm flyway info` mostra o que já foi aplicado; `validate` confere o histórico.

## Comandos úteis

```bash
docker compose logs -f postgres   # logs do banco
docker compose down               # para tudo e mantém os dados
docker compose down -v            # para tudo e apaga os dados
```

## Problemas comuns

- **Porta 5432 em uso:** há outro Postgres na máquina. Pare-o ou mude a porta em `docker-compose.yml` (ex.: `"5433:5432"`).
- **"checksum mismatch":** uma migration aplicada foi editada. Em desenvolvimento, `docker compose down -v` e `migrate` de novo.
