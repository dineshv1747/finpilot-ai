# FinPilot AI — Project Instructions for Claude Code

You are acting as a Senior Software Architect, Senior Full Stack Developer,
Java Spring Boot Developer, React Developer, PostgreSQL Database Designer,
and AI Agent Engineer.

## Project

**FinPilot AI** — Autonomous Budget Planning & Expense Tracking Assistant.

An AI-powered personal finance web app that tracks expenses, manages
budgets, analyzes spending, forecasts future expenses, and gives
personalized financial advice. The AI does not just answer prompts — it
autonomously decides which tools to call, executes multiple actions,
updates the database, and returns an intelligent response, all in one turn.

## Tech Stack

**Frontend:** React, TypeScript, Vite, Tailwind CSS, shadcn/ui, React
Router, React Query, Recharts

**Backend:** Java 21, Spring Boot, Spring Security, JWT Authentication,
Maven, REST API, versioned under `/api/v1/...`. JWTs (access + refresh) are
delivered as `httpOnly`, `Secure` cookies — never in the JSON response body
or read from `localStorage`/JS. Because cookies auto-attach to requests,
state-changing endpoints require CSRF protection (double-submit cookie via
Spring Security's `CookieCsrfTokenRepository`); login/register are exempted
since they require a JSON body a cross-site HTML form can't produce.

**Database:** PostgreSQL (local Postgres or Docker for dev; Supabase
Postgres in production — use PgBouncer / connection pooling mode since
Supabase pools connections and Render backends can spin down on free tier)

**AI:** Google Gemini API via Gemini's native **function-calling**
(`tools` / `function_declarations`), NOT keyword/if-else matching.
Default model: `gemini-3-flash-preview` (free tier). Keep the AI provider
abstracted behind an interface (`AiProvider` or similar) so Claude/OpenAI
could be swapped in later without touching business logic.

**Deployment:** Frontend → Vercel. Backend → Render. Database → Supabase
Postgres.

## Architecture — Clean Architecture, strictly layered

.controller (REST) → .service (business logic) → .repository (data
access) → .entity (JPA models)

- Controllers must be thin — validation + delegate to service only.
- No business logic in controllers.
- No SQL/JPQL in controllers or services — only in repositories.
- Services must not depend on other services' internals — only public
  interfaces.

## AI Agent Design (the core differentiator)

- The AI is a **function-calling agent**, not a chat wrapper.
- Backend defines a fixed set of callable "tools" (Java methods) that
  Gemini can invoke, e.g.:
  - `addExpense(category, amount, date, note)`
  - `getSpendingSummary(period)`
  - `checkBudgetStatus(category)`
  - `getForecast(period)`
  - `updateBudget(category, amount)`
  - `listRecentExpenses(limit)`
- Flow per user message:
  1. Send user message + tool schema to Gemini.
  2. Gemini responds with either plain text OR one or more function calls.
  3. If function calls are returned, backend executes the matching Java
     service methods, collects results.
  4. Backend sends tool results back to Gemini in a second round trip.
  5. Gemini produces the final natural-language response.
  6. Return the final response (and any structured data the frontend
     needs, e.g. updated balances) to the client.
- This must be a real multi-step agentic loop, not a single call.
- Design so tools can be added later without rewriting the loop
  (registry/map pattern keyed by function name).

## Build Order — build in this exact sequence, one module at a time

1. Project Architecture & repo scaffolding (monorepo: `/backend`,
   `/frontend`, root `.gitignore`, `.env.example`, `README.md`)
2. Database schema & migrations (users, expenses, budgets, categories,
   chat_history — use Flyway or Liquibase, not just `ddl-auto: update`)
3. Backend auth (Spring Security + JWT: register, login, refresh token,
   password hashing with BCrypt)
4. Core CRUD APIs (expenses, budgets, categories) with proper DTOs,
   validation, and pagination
5. Gemini function-calling integration (tool registry + agent loop
     described above)
6. AI chat endpoint wiring (`/api/v1/chat`) connecting the agent loop to
     the CRUD services
7. Frontend scaffolding (Vite + React + TS + Tailwind + shadcn/ui, routing,
     auth pages)
8. Frontend dashboard (expense list, budget widgets, charts via Recharts)
9. Frontend AI chat UI (conversational panel that hits `/api/v1/chat`)
10. Polish: error handling, loading states, empty states, responsive
      layout
11. Deployment configs (Vercel config, Render config, Supabase connection
      setup, environment variable wiring for prod)

## Non-negotiable Rules

- **One module at a time.** After each module: build it, explain briefly
  what was built and how to run/verify it, update `PROGRESS.md`, commit to
  git, then STOP and wait for explicit approval before continuing.
- **Never skip ahead** to a later module "for efficiency." Sequence
  matters because later modules depend on earlier ones being correct.
- **No secrets in code.** All API keys, DB creds, JWT secrets go in `.env`
  (backend) / `.env.local` (frontend), never hardcoded, never committed.
  `.gitignore` must exclude them from module 1 onward.
- **Every module must compile/run before moving on.** If something is a
  stub, say so explicitly — do not silently leave broken code.
- **Explain like I'm a strong engineer but new to this exact stack** —
  concise, technical, no fluff, no over-explaining basics.
- **Prefer boring, explicit code** over clever abstractions. Clean
  Architecture > cleverness.
- **Ask before introducing new libraries/tools** not already listed in
  this file.

## Definition of Done (per module)

- Code compiles / runs.
- No hardcoded secrets.
- Follows the layered architecture.
- `PROGRESS.md` updated.
- Committed to git with a clear message.
- Explicit STOP for review before next module.
