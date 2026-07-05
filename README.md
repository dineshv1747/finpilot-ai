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
cookie (double-submit pattern). The server sets/refreshes that cookie on
every response — read its current value before each mutating request. A
browser + axios/fetch with `withCredentials`/`credentials: 'include'` and
axios's built-in `xsrfCookieName`/`xsrfHeaderName` handles this automatically
(relevant once Module 7 wires up the frontend HTTP client).

## Environment variables

Copy `.env.example` to `.env` and fill in real values. Never commit `.env`.

## Frontend

Not scaffolded yet — see Module 7 in [CLAUDE.md](CLAUDE.md).
