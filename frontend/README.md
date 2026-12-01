# Frontend — Catálogo Inteligente

Aplicação em **Next.js 16** (App Router) com React 19, TypeScript, Ant Design 6, Tailwind CSS 4, axios e Vitest. Atende a vitrine pública e o painel do admin, e envia ao backend os eventos de navegação que alimentam a nota de interesse.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `app/(public)/` | Vitrine, produtos e ficha, favoritos, conta, cadastro, login, recuperação de senha, privacidade, termos e ajuda |
| `app/admin/` | Dashboard, usuários (detalhe e compras), produtos, configuração do score, conta e design system |
| `components/` | Componentes compartilhados (`ui/`, `layout/`, `auth/`, `admin/`) |
| `lib/api/` | Cliente axios (token, identificador do visitante, 401) e serviços por recurso |
| `lib/hooks/`, `lib/contexts/` | Rastreamento de eventos, consentimento de cookies, usuário logado |
| `lib/mocks/` | Dados para rodar sem o backend |

## Variáveis

Copie `.env.example` para `.env.local`:

| Variável | Uso |
|---|---|
| `NEXT_PUBLIC_API_URL` | URL da API, ex.: `http://localhost:8080/api` |
| `NEXT_PUBLIC_USE_MOCK` | `false` usa a API. **Sem a variável, o mock fica ligado** |

## Rodar

```bash
npm install
npm run dev   # http://localhost:3000
```

Com `NEXT_PUBLIC_USE_MOCK=false`, suba antes o banco ([database/](../database/README.md)) e a API ([backend/](../backend/README.md)).

| Script | O que faz |
|---|---|
| `npm run build` / `npm start` | Build e servidor de produção |
| `npm run lint` | ESLint |
| `npm run typecheck` | TypeScript sem emitir |
| `npm test` | Vitest |
| `npm run test:coverage` | Vitest com cobertura (mínimo de 25% no CI) |

## Antes de mexer no código

- O Next 16 tem mudanças incompatíveis com versões anteriores: confira a documentação em `node_modules/next/dist/docs/` (ver [AGENTS.md](./AGENTS.md)).
- Cores só pelas variáveis do design system ([app/design-tokens.css](./app/design-tokens.css)), nunca hex ou rgb no código.
- Arquitetura e convenções: [docs/10](../docs/10-ARQUITETURA-FRONTEND.md) e [docs/padroes/](../docs/padroes/) (hooks, contexts, services, páginas, formatters).
- Telas e regras de usabilidade: [docs/03](../docs/03-PAGINAS-E-UX.md) e [docs/09](../docs/09-NORMAS-DE-USABILIDADE.md).
