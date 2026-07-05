# FinPilot AI

Autonomous budget planning & expense tracking assistant. See [CLAUDE.md](CLAUDE.md)
for build rules/order, [ARCHITECTURE.md](ARCHITECTURE.md) for structure and schema,
and [PROGRESS.md](PROGRESS.md) for current status.

## Tech Stack

- **Frontend:** React, TypeScript, Vite, Tailwind, shadcn/ui (scaffolded in Module 7)
- **Backend:** Java 21, Spring Boot, Spring Security + JWT, Maven
- **Database:** PostgreSQL (Flyway migrations)
- **AI:** Google Gemini function-calling agent

## Prerequisites

- JDK 21+ (built/tested with JDK 22 locally; `pom.xml` targets language level 21)
- Maven 3.9+
- A native PostgreSQL install (no Docker — see one-time DB setup below)
- Node 18+ — needed starting Module 7

## Database setup (one-time, native Postgres — no Docker)

Run once via `psql`/pgAdmin against your Postgres instance:

```sql
CREATE ROLE finpilot_app WITH LOGIN PASSWORD 'choose-a-strong-password';
CREATE DATABASE finpilot OWNER finpilot_app;
```

Then set `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` in `.env` to match (see
`.env.example`). Flyway creates the schema automatically on backend startup —
no manual `CREATE TABLE` needed.

## Running the backend

```bash
cd backend
mvn spring-boot:run
```

Health check: `GET http://localhost:8080/api/v1/health`

## Auth endpoints

JWTs are delivered as `httpOnly` cookies (`access_token`, `refresh_token`),
never in the response body or readable by JS. The body only carries user
info.

- `POST /api/v1/auth/register` — `{email, password, fullName}` → `{id, email, fullName}` + sets cookies
- `POST /api/v1/auth/login` — `{email, password}` → same
- `POST /api/v1/auth/refresh` — no body (reads `refresh_token` cookie) → new cookie pair; old refresh token is revoked (rotation)
- `POST /api/v1/auth/logout` — no body (reads `refresh_token` cookie) → clears cookies, revokes the refresh token

Everything under `/api/v1/auth/**` and the health check is public; everything
else requires a valid `access_token` cookie.

**CSRF:** because cookies auto-attach, all state-changing requests except
`/register` and `/login` (which require a JSON body a cross-site form can't
send) need an `X-XSRF-TOKEN` header matching the non-`httpOnly` `XSRF-TOKEN`
cookie (double-submit pattern, custom filter — see
`security/CsrfProtectionFilter`, not Spring's built-in CSRF handling; see
PROGRESS.md Module 4 for why). The token is stable per client — issued once,
reused for every subsequent request, cleared on logout. A browser +
axios/fetch with `withCredentials`/`credentials: 'include'` and axios's
built-in `xsrfCookieName`/`xsrfHeaderName` handles this automatically
(relevant once Module 7 wires up the frontend HTTP client).

## Core CRUD APIs

All scoped to the authenticated user (from the JWT, never from the request)
— accessing or modifying another user's data returns 404, not 403, to avoid
confirming it exists. List endpoints are paginated (`?page=&size=&sort=`),
returning Spring's `PagedModel` shape (`{content: [...], page: {size,
number, totalElements, totalPages}}`).

- `/api/v1/categories` — `GET`, `POST`, `PUT /{id}`, `DELETE /{id}`. `{name, type: INCOME|EXPENSE}`. Listing includes both your own categories and global ones (`user_id IS NULL`); only your own can be edited/deleted.
- `/api/v1/expenses` — `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`. `{categoryId?, amount, description?, expenseDate}`. `categoryId` must be your own or a global category, else 404.
- `/api/v1/budgets` — `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`. `{categoryId?, amountLimit, period: WEEKLY|MONTHLY, startDate}`.

Note: deleting a category `SET NULL`s the `category_id` on any expenses
that referenced it, but **cascades delete** to any budgets that referenced
it (both behaviors come from the Module 2 schema's `ON DELETE` rules, not
something Module 4 added).

## AI agent internals (Gemini function-calling)

Not exposed over HTTP yet — that's Module 6 (`/api/v1/chat`). This module
built the reusable pieces:

- `ai/AiProvider` — provider-agnostic interface (`chat(conversation, tools) -> AiResponse`); `ai/GeminiProvider` is the only class that knows Gemini's wire format, so swapping in Claude/OpenAI later doesn't touch `AgentService` or the tools.
- `ai/AgentService` — the multi-step loop: send conversation + tool schema, execute any returned tool call(s) against the real DB, send results back, repeat (capped at 5 rounds) until the model returns plain text.
- `ai/ToolRegistry` — name → `Tool` map, auto-populated from all `@Component`-annotated `ai/tools/*` beans; adding a new tool never touches the loop.
- `ai/tools/` — the 6 tools from CLAUDE.md: `addExpense`, `getSpendingSummary`, `checkBudgetStatus`, `getForecast`, `updateBudget`, `listRecentExpenses`. Each resolves category *names* (not ids) via `CategoryService.resolveOrCreateIdByName`, and the `userId` is always passed in explicitly by `AgentService` from the caller's identity — never trusted from the AI's own arguments.

`GeminiProvider` talks to Gemini's REST `generateContent` endpoint directly
(Spring's `RestClient` + Jackson, both already dependencies) rather than a
Gemini SDK, since CLAUDE.md names "Google Gemini API" but not a specific
Java client library.

## Environment variables

Copy `.env.example` to `.env` and fill in real values. Never commit `.env`.
`GEMINI_API_KEY` needs a real key (free tier available at
[Google AI Studio](https://aistudio.google.com/apikey)) for the AI agent to
work — note the free tier caps at **20 requests/day** for `gemini-3-flash`,
which is easy to exhaust while testing multi-turn tool calls.

## Frontend

Not scaffolded yet — see Module 7 in [CLAUDE.md](CLAUDE.md).
