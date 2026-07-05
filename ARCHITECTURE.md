# FinPilot AI — Architecture Reference

## Monorepo Layout

FinPilot-AI/
├── backend/                          # Spring Boot app
│   ├── src/main/java/com/finpilot/
│   │   ├── controller/               # REST controllers (thin)
│   │   ├── service/                  # Business logic
│   │   ├── repository/               # Spring Data JPA repositories
│   │   ├── entity/                   # JPA entities
│   │   ├── dto/                      # Request/response DTOs
│   │   ├── security/                 # JWT filter, config, UserDetails
│   │   ├── ai/
│   │   │   ├── AiProvider.java               # interface
│   │   │   ├── GeminiProvider.java           # implementation
│   │   │   ├── tools/                        # tool implementations
│   │   │   └── ToolRegistry.java             # name -> tool mapping
│   │   ├── config/                   # CORS, beans, etc.
│   │   └── exception/                # global exception handling
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   ├── application-dev.yml
│   │   ├── application-prod.yml
│   │   └── db/migration/             # Flyway migration SQL files
│   ├── pom.xml
│   └── Dockerfile (optional, later)
│
├── frontend/                         # React app
│   ├── src/
│   │   ├── pages/
│   │   ├── components/
│   │   ├── features/                 # feature-based folders (expenses, budgets, chat, auth)
│   │   ├── api/                      # axios/fetch clients
│   │   ├── hooks/
│   │   ├── store/                    # auth/session state
│   │   ├── types/
│   │   └── lib/
│   ├── index.html
│   ├── package.json
│   └── vite.config.ts
│
├── .gitignore
├── .env.example
├── PROGRESS.md
├── ARCHITECTURE.md
├── CLAUDE.md
└── README.md

## Database Schema (high-level)

**users**
- id (PK), email (unique), password_hash, full_name, created_at

**categories**
- id (PK), name, type (income/expense), user_id (FK, nullable for system defaults)

**expenses**
- id (PK), user_id (FK), category_id (FK), amount, description, expense_date, created_at

**budgets**
- id (PK), user_id (FK), category_id (FK), amount_limit, period (monthly/weekly), start_date

**chat_history**
- id (PK), user_id (FK), role (user/assistant), message, created_at
- (optional later: tool_calls_json for debugging agent behavior)

Relationships: users 1—N expenses, users 1—N budgets, users 1—N categories (plus global default categories with null user_id), users 1—N chat_history.

## Data Flow (AI agent turn)

1. Frontend sends chat message to `/api/v1/chat` with the `access_token` httpOnly cookie attached automatically by the browser.
2. Controller validates JWT (from the cookie, via the JWT auth filter), extracts user_id, delegates to ChatService.
3. ChatService loads recent chat_history for context, sends to AiProvider (GeminiProvider) with tool schema.
4. Gemini returns function call(s) or plain text.
5. If function calls: ToolRegistry resolves name → tool bean → invokes with args scoped to user_id (never trust user_id from AI args — always inject from JWT context).
6. Tool executes against relevant service (ExpenseService, BudgetService, etc.), returns result object.
7. Results sent back to Gemini in same conversation turn (function response message).
8. Gemini returns final natural language response.
9. ChatService persists user + assistant messages to chat_history.
10. Response (text + optional structured payload) returned to frontend.

## Non-functional Notes

- Connection pooling: HikariCP configured conservatively for Supabase pooler (max pool size small, e.g. 5-10) since Supabase + Render free tier both constrain connections.
- CORS: explicit allowed origins list (Vercel domain + localhost:5173 for dev), not wildcard, `allowCredentials(true)` since cookies must cross origins.
- All timestamps stored UTC.
- Passwords: BCrypt, strength 10+.
- JWT: short-lived access token + refresh token rotation, both delivered as `httpOnly`/`Secure` cookies (access token cookie path `/`, refresh token cookie path `/api/v1/auth` since it's only needed there). Dev: `SameSite=Lax`, `Secure=false` (localhost is same-site across ports). Prod: `SameSite=None`, `Secure=true` (Vercel and Render are different sites, so cross-site cookies need `SameSite=None` + `Secure`).
- CSRF: double-submit cookie (Spring Security `CookieCsrfTokenRepository`, non-httpOnly `XSRF-TOKEN` cookie + `X-XSRF-TOKEN` request header) on all state-changing endpoints except `/api/v1/auth/register` and `/api/v1/auth/login`, which require a JSON body a cross-site HTML form can't send.
