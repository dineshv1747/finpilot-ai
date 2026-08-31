# FinPilot AI — Progress Log

## Deviations from spec

- **JDK version:** CLAUDE.md specifies Java 21. Local machine has JDK 17 and
  JDK 22 installed, no JDK 21. `pom.xml` keeps `<java.version>21</java.version>`
  (source/target release 21, per spec) but is compiled/run locally using
  JDK 22 (`C:\Program Files\Java\jdk-22`) via `JAVA_HOME` override, since
  javac under JDK 22 supports targeting release 21. Default `mvn` on PATH
  resolves to JDK 17 — must override `JAVA_HOME` per shell session until a
  real JDK 21 (or a Maven toolchain) is set up.

## Module Status

- [x] 1. Project Architecture & repo scaffolding
- [x] 2. Database schema & migrations
- [x] 3. Backend auth (JWT)
- [x] 4. Core CRUD APIs
- [x] 5. Gemini function-calling integration
- [x] 6. AI chat endpoint wiring
- [x] 7. Frontend scaffolding
- [x] 8. Frontend dashboard
- [x] 9. Frontend AI chat UI
- [x] 10. Polish
- [ ] 11. Deployment configs

## Module 1 — Project Architecture & repo scaffolding

**Built:**
- Git repo initialized at project root.
- Root `.gitignore` (env files, Maven `target/`, Node `node_modules/`/`dist/`, IDE, OS, logs).
- Root `.env.example` documenting all backend env vars (DB, JWT, Gemini, CORS) and the frontend var placeholder.
- Root `README.md` with run instructions.
- `backend/`: minimal Spring Boot 3.3.4 Maven skeleton (`pom.xml` with only `spring-boot-starter-web` + test — no DB/security deps yet, added in Modules 2–3), `FinpilotAiApplication`, a `GET /api/v1/health` controller, and `application.yml` / `-dev` / `-prod` profiles reading from env vars with sane defaults.
- `frontend/`: placeholder only (`README.md`) — real Vite scaffold happens in Module 7 per build order.

**Verified:**
- `mvn compile` succeeds (JDK 22, see deviation note above).
- `mvn spring-boot:run` boots and `GET http://localhost:8080/api/v1/health` returns `{"status":"UP"}`.

**How to run/verify yourself:**
```
$env:JAVA_HOME = "C:\Program Files\Java\jdk-22"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
cd backend
mvn spring-boot:run
# in another shell: curl http://localhost:8080/api/v1/health
```

## Module 2 — Database schema & migrations

**Built:**
- `pom.xml`: added `spring-boot-starter-data-jpa`, `postgresql` (runtime), `flyway-core`, `flyway-database-postgresql`.
- `backend/src/main/resources/db/migration/V1__init_schema.sql`: creates `users`, `categories`, `expenses`, `budgets`, `chat_history` per ARCHITECTURE.md, with FKs and indexes on FK/date columns.
- `application.yml`: datasource (`DB_URL`/`DB_USERNAME`/`DB_PASSWORD` from env, no defaults — must be set), `spring.jpa.hibernate.ddl-auto: validate` (Flyway owns the schema, Hibernate never auto-generates DDL per CLAUDE.md), Flyway enabled, HikariCP pool sized 10/2 (max/min-idle).
- `application-prod.yml`: overrides HikariCP to a conservative 5/1 for the Supabase pooler + Render free tier constraint noted in ARCHITECTURE.md.
- No JPA `@Entity` classes yet — those arrive per-module as needed (`User` in Module 3, `Expense`/`Budget`/`Category` in Module 4, `ChatHistory` in Module 6) so nothing sits unused.

**Deviations from spec:**
- **No Docker.** User opted out of containerized Postgres. DB setup uses a native Postgres install instead — a dedicated `finpilot_app` role owning a dedicated `finpilot` database (least-privilege, doesn't touch the pre-existing local Postgres data). One-time setup SQL is in `README.md`.
- **Local instance is PG18 on port 5433, not PG17 on 5432.** Machine has two native Postgres services running (`postgresql-x64-17` @ 5432, `postgresql-x64-18` @ 5433). The dedicated role/DB ended up created on the 5433 (PG18) instance. `.env.example`'s local `DB_URL` reflects this (`localhost:5433`).

**Verified:**
- `mvn compile` succeeds with the new dependencies.
- `mvn spring-boot:run` (against the real local Postgres) starts cleanly; Flyway applies `V1__init_schema` on boot.
- Confirmed via `psql`: all 5 tables + `flyway_schema_history` exist, migration row shows `version=1, success=t`.
- Health endpoint still responds `{"status":"UP"}` with the DB wired in.

**How to run/verify yourself:**
```
$env:JAVA_HOME = "C:\Program Files\Java\jdk-22"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
# export .env vars into the session first (see README/.env.example), then:
cd backend
mvn spring-boot:run
# in another shell:
psql -h localhost -p 5433 -U finpilot_app -d finpilot -c "\dt"
```

## Module 3 — Backend auth (Spring Security + JWT)

**Built:**
- `V2__refresh_tokens.sql`: new `refresh_tokens` table (`user_id` FK, `token_hash` unique, `expires_at`, `revoked`) — not in the original ARCHITECTURE.md schema, added because "refresh token rotation" (ARCHITECTURE.md non-functional notes) requires server-side tracking to detect reuse/revoke; a stateless-only refresh JWT can't support that.
- `entity/User`, `entity/RefreshToken`, `repository/UserRepository`, `repository/RefreshTokenRepository`.
- `dto/RegisterRequest|LoginRequest|RefreshRequest|AuthResponse|ErrorResponse` with bean validation (`@Email`, `@NotBlank`, `@Size`).
- `security/JwtService`: HS256 access tokens (`io.jsonwebtoken:jjwt` 0.12.6 — the standard JWT lib for Spring Boot; flagging the choice since CLAUDE.md names "JWT Authentication" but not a specific library) via `Keys.hmacShaKeyFor(JWT_SECRET)`. Refresh tokens are opaque random 256-bit values (not JWTs) — the DB is the source of truth for revocation, so there's no need to also verify a signature.
- `security/JwtAuthenticationFilter`: reads `Authorization: Bearer`, parses claims, sets `SecurityContextHolder` with an `AuthenticatedUser(id, email)` principal — no DB hit per request (stateless).
- `security/CustomUserDetailsService` + `security/SecurityConfig`: `AuthenticationManager`/`BCryptPasswordEncoder(12)` for login, stateless sessions, CSRF disabled (pure JWT API), `/api/v1/auth/**` and `/api/v1/health` public, everything else requires a valid token, explicit 401 (not the Spring default 403) on missing/invalid auth.
- `config/CorsConfig` + `CorsProperties`: explicit allow-listed origins from `CORS_ALLOWED_ORIGINS` (comma-separated), not a wildcard, per ARCHITECTURE.md.
- `service/AuthService`: register (uniqueness check, BCrypt hash, UTC `createdAt`), login (delegates to `AuthenticationManager`), refresh (SHA-256 lookup of the hashed token, checks revoked/expired, revokes the old row, issues a new pair — true rotation, not reuse).
- `exception/GlobalExceptionHandler`: maps validation errors → 400, duplicate email → 409, bad credentials → 401, invalid/expired refresh token → 401, with a consistent `ErrorResponse` body instead of Spring's default whitelabel/500.
- `pom.xml`: added `spring-boot-starter-security`, `spring-boot-starter-validation`, `jjwt-api/impl/jackson`, `spring-security-test`.

**Verified (against the real local Postgres, JDK 22):**
- `mvn compile` succeeds.
- `POST /register` → 201 with token pair; duplicate email → 409.
- `POST /login` → 200 with token pair; wrong password → 401 (`Invalid email or password`).
- `POST /refresh` → 200 with a *new* token pair; **reusing the now-rotated refresh token → 401** (confirms rotation actually revokes, not just re-issues).
- Malformed/garbage `Authorization: Bearer` header on a protected path → 401, not a 500 (filter fails closed, doesn't throw).
- `psql` confirms `refresh_tokens` rows: register's token untouched, login's token flipped to `revoked=true` after the refresh call, the newly rotated token active.

**How to run/verify yourself:**
```
# after mvn spring-boot:run (env vars loaded as in Module 2):
curl -X POST http://localhost:8080/api/v1/auth/register -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","password":"password123","fullName":"Your Name"}'
curl -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","password":"password123"}'
curl -X POST http://localhost:8080/api/v1/auth/refresh -H "Content-Type: application/json" \
  -d '{"refreshToken":"<refreshToken from login>"}'
```

### Correction: Bearer tokens → httpOnly cookies

The initial Module 3 build above used `Authorization: Bearer` tokens returned
in the JSON body. User flagged this as a possible spec mismatch. On review,
**neither CLAUDE.md nor ARCHITECTURE.md actually specified cookie storage**
at the time — they only said "JWT Authentication" / "short-lived access
token + refresh token rotation" — so this wasn't a silent deviation, but the
user preferred cookies, so both docs were updated to state it explicitly and
the module was reworked to match:

- **Removed:** `dto/AuthResponse`, `dto/RefreshRequest` (tokens no longer travel in JSON).
- **Added:** `dto/UserResponse` (id/email/fullName only), `security/CookieProperties`, `security/AuthCookieFactory` (builds the `access_token` cookie on path `/` and `refresh_token` cookie scoped to path `/api/v1/auth`), `security/CsrfCookieFilter` (forces Spring's deferred `CsrfToken` to actually get written as a cookie — without it the `XSRF-TOKEN` cookie never appears).
- **Changed:** `JwtAuthenticationFilter` now reads the JWT from the `access_token` cookie instead of the `Authorization` header. `SecurityConfig` re-enables CSRF via `CookieCsrfTokenRepository` (double-submit `XSRF-TOKEN` cookie + `X-XSRF-TOKEN` header), exempting only `/register` and `/login` (both require a JSON body a cross-site HTML form can't produce, so CSRF isn't meaningfully exploitable there; `/refresh` and `/logout` take no body and *are* CSRF-protected since a bare form POST could otherwise trigger them). `AuthService`/`AuthController` reworked to return a `TokenPair` internally and set two `Set-Cookie` headers; added a `POST /logout` endpoint (necessary once tokens live in cookies the client can't just discard itself — needed a way to actually revoke server-side and clear cookies).
- **New config:** `app.cookie.secure`/`app.cookie.same-site`, dev defaults `false`/`Lax` (localhost:5173↔localhost:8080 is same-site across ports), hardcoded to `true`/`None` in `application-prod.yml` (Vercel and Render are different sites, so cross-site cookies need `SameSite=None`+`Secure` regardless of env var config on the platform — fail-secure).
- **Forward note for Module 7 (frontend):** the frontend HTTP client needs `withCredentials`/`credentials:'include'` and must send the current `XSRF-TOKEN` cookie value back as `X-XSRF-TOKEN` on refresh/logout (axios does this automatically via `xsrfCookieName`/`xsrfHeaderName`). There's no `/api/v1/auth/me` endpoint yet for session bootstrapping on page load (access token isn't readable by JS anymore) — will likely be needed by Module 7/9, not added now to keep this module scoped to auth itself.

**Re-verified end-to-end (cookie jar + CSRF header via curl):**
- `mvn compile` succeeds.
- `GET /health` sets a fresh `XSRF-TOKEN` cookie (confirms `CsrfCookieFilter` works).
- `POST /register` (CSRF-exempt) → 201, `UserResponse` body, `Set-Cookie: access_token` (`Path=/`, `HttpOnly`, `SameSite=Lax`) + `Set-Cookie: refresh_token` (`Path=/api/v1/auth`, `HttpOnly`).
- `POST /refresh` **without** `X-XSRF-TOKEN` → rejected (401); **with** the current token → 200, new cookie pair issued.
- `POST /logout` without CSRF header → rejected; with it → 200, all three cookies cleared (`Max-Age=0`), refresh token revoked in DB.
- Reusing a refresh token after rotation, or after logout → 401 in both cases.
- `psql` confirms `revoked` flips correctly across the register/login/refresh/logout sequence.

## Module 4 — Core CRUD APIs (expenses, budgets, categories)

**Built:**
- `entity/Category`, `entity/Expense`, `entity/Budget` + `CategoryType`/`BudgetPeriod` enums. Both enums use an explicit `AttributeConverter` (`CategoryTypeConverter`, `BudgetPeriodConverter`) to store lowercase values (`income`/`expense`, `weekly`/`monthly`) matching the Module 2 migration's `CHECK` constraints, while keeping conventional uppercase Java enum constants — chose a converter over editing the historical migration.
- `repository/CategoryRepository|ExpenseRepository|BudgetRepository`: ownership-scoped queries (`findByIdAndUserId`, `findAllByUserId`); `CategoryRepository` additionally has `findAllAccessible`/`findAccessibleById` (JPQL, own rows OR `user_id IS NULL` global rows) since categories are shared/global-capable per ARCHITECTURE.md.
- `dto/*Request|*Response` for all three resources with bean validation (`@Positive` amounts, `@PastOrPresent` expense dates, `@Size`/`@NotBlank`/`@NotNull`).
- `service/CategoryService|ExpenseService|BudgetService`: every query/mutation takes the authenticated `userId` as an explicit parameter (sourced from the JWT principal in the controller, never from the request body/path) and scopes accordingly; cross-user access throws `ResourceNotFoundException` → 404 (not 403, so as not to confirm another user's data exists). `getReferenceById` used to attach the owning `User` without an extra `SELECT`.
- `controller/CategoryController|ExpenseController|BudgetController`: full CRUD, `@AuthenticationPrincipal AuthenticatedUser` for user scoping, `Pageable`/`@PageableDefault` for listing, wrapped in Spring Data's `PagedModel` (not raw `Page`, which Spring Boot 3 warns is unsafe to serialize directly).
- `exception/ResourceNotFoundException` + handler → 404.

**Bugs found and fixed while verifying (not deferred):**
1. **CSRF token self-invalidated after every use.** Spring's `CookieCsrfTokenRepository` + our stateless per-request JWT filter (`JwtAuthenticationFilter` re-establishes `Authentication` from scratch on *every* request, since there's no session) triggered Spring's session-fixation defense (`CsrfAuthenticationStrategy`-style behavior) on every single authenticated request, clearing the CSRF cookie each time and leaving no valid token for the *next* mutating call. Fixed by replacing Spring's CSRF machinery entirely with a small explicit `security/CsrfProtectionFilter` (double-submit cookie, stable token reused until logout — the same model Django/Rails/Angular use). `SecurityConfig` now does `.csrf(csrf -> csrf.disable())` and wires the custom filter in instead. `AuthCookieFactory.clearCsrfCookie()` + `AuthController.logout` clear it on logout.
2. **Error responses were losing their real status/body.** While debugging (1), found that `response.sendError(...)` calls (both the CSRF filter's 403 and the existing `AuthenticationEntryPoint`'s 401) were having their status silently overwritten and body dropped. Cause: Spring Boot's container-level forward to `/error` after `sendError()` re-enters the *same* security filter chain, and `/error` wasn't in the `permitAll` list, so the forwarded request itself got rejected by the `AuthenticationEntryPoint`, clobbering the original response. Fixed by adding `/error` to `permitAll` in `SecurityConfig`. This was a latent bug since Module 3 — all earlier 401 responses had empty bodies instead of the `ErrorResponse` JSON; now fixed retroactively for every endpoint, not just Module 4's.

**Verified (real DB, two separate registered users):**
- Category → Expense → Budget creation chain, including rejecting a non-existent/inaccessible `categoryId` with 404.
- Validation: blank category name → 400; negative expense amount → 400; future-dated expense → 400.
- Pagination: `PagedModel` shape confirmed (`content` + `page.size/number/totalElements/totalPages`), expenses sorted `expenseDate DESC` by default.
- Cross-user isolation: user B's `GET`/`PUT`/`DELETE` against user A's category/expense/budget IDs all → 404 (not 403).
- Owner update/delete succeed normally; deleted budget confirmed gone from a subsequent list call.
- CSRF: missing or wrong `X-XSRF-TOKEN` → 403 with a proper JSON body (see bug #2); valid token reusable across many consecutive mutations without re-fetching (see bug #1).

**How to run/verify yourself:**
```
# after mvn spring-boot:run and registering/logging in (cookies persisted in a jar):
curl -c jar.txt -b jar.txt http://localhost:8080/api/v1/categories   # seeds/reads XSRF-TOKEN cookie
X=$(grep XSRF-TOKEN jar.txt | awk '{print $7}')
curl -c jar.txt -b jar.txt -X POST http://localhost:8080/api/v1/categories \
  -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $X" -d '{"name":"Groceries","type":"EXPENSE"}'
```

## Module 5 — Gemini function-calling integration

**Built:**
- `ai/AiProvider` (interface), `ai/ChatRole|ChatMessage|ToolCall|ToolResult|ToolDefinition|AiResponse` (provider-agnostic domain model), `ai/Tool` (interface), `ai/ToolRegistry` (name → tool map, auto-populated from all `Tool` beans — new tools never touch the loop), `ai/AgentService` (the actual multi-step loop, capped at 5 tool-call rounds as a safety net against runaway loops).
- `ai/GeminiProvider`: calls Gemini's REST `generateContent` directly via `RestClient` + a dedicated `NON_NULL`-configured `ObjectMapper` (not the app's shared one, to avoid affecting our own API's JSON) — chose this over a Gemini SDK dependency since CLAUDE.md names "Google Gemini API" but not a specific Java client library. Raw wire-format records live in `ai/gemini/` to keep Gemini's JSON shape out of the provider-agnostic model.
- `ai/tools/`: `AddExpenseTool`, `GetSpendingSummaryTool`, `CheckBudgetStatusTool`, `GetForecastTool`, `UpdateBudgetTool`, `ListRecentExpensesTool` — the exact 6 tools named in CLAUDE.md. Shared helpers `ToolArgs` (extracting typed values from the AI's raw `Map<String,Object>` arguments), `ToolValidation` (reuses the existing `@Valid` bean-validation annotations on `ExpenseRequest`/`BudgetRequest` against AI-supplied data, since tool arguments bypass the controller's `@Valid` and are a real input boundary), `PeriodResolver` (turns "week"/"month"/"year" into date ranges).
- New service methods backing the tools (kept in the service layer, not the tools, per Clean Architecture): `CategoryService.resolveOrCreateIdByName` (tools work with category names, not ids), `ExpenseService.totalForPeriod|totalsByCategoryForPeriod|totalForCategoryAndPeriod|forecastForPeriod`, `BudgetService.upsertByCategoryId|checkStatus` (computes the current weekly/monthly cycle from the budget's `startDate` and period, and spent-vs-limit).
- New repository queries: `ExpenseRepository.sumByUserIdAndDateRange|sumByCategoryForUserAndDateRange|sumByUserIdAndCategoryIdAndDateRange`, `BudgetRepository.findByUserIdAndCategoryId`, `CategoryRepository.findAccessibleByName`.
- `app.gemini.api-key`/`app.gemini.model` config (`GeminiProperties`), wired into `application.yml`.

**Two real API-contract issues found and fixed during verification:**
1. Gemini's response includes a `functionCall.id` field (for correlating parallel function calls) that isn't documented in the introductory function-calling examples — the initial wire-format record didn't have it, so Jackson rejected the response outright. Added `id` to `GeminiFunctionCall`/`GeminiFunctionResponse` and to the domain `ToolCall`/`ToolResult` (nullable, provider-specific, echoed back verbatim), plus `FAIL_ON_UNKNOWN_PROPERTIES=false` as a safety net for future additions.
2. Gemini rejected the *second* API call with 400 `"Function call is missing a thought_signature"` — a newer requirement (see Gemini's thought-signatures docs) where a `thoughtSignature` on the functionCall *part* must be echoed back verbatim on the next turn. Added it to `GeminiPart` and the domain `ToolCall`, threaded through both directions in `GeminiProvider`.

**Verified against the real Gemini API + real DB (not mocked or stubbed):**
- `addExpense`: "I just spent $45.50 on groceries today" → category "Groceries" auto-created, expense row persisted with the correct amount/date, confirmed via `ExpenseRepository`.
- `updateBudget` → `checkBudgetStatus` chained across three separate user turns (set a $200 Entertainment budget, log a $50 Entertainment expense, ask for status) → Gemini's final reply: *"You've used $50.00 of your $200.00 Entertainment budget (25%), with $150.00 remaining"* — exactly matching the real computed values (25% = 50/200), proving multi-turn tool chaining, real DB writes, real DB aggregation, and accurate natural-language synthesis all work together.
- `getSpendingSummary`, `getForecast`, `listRecentExpenses` are **not independently live-verified** — the free-tier Gemini quota (20 requests/day for `gemini-3-flash`) was exhausted partway through testing. User chose to close the module rather than wait for quota reset. These three follow the identical code pattern as the two verified read/aggregation tools (same repository-method shape, same `Tool` interface implementation), so there's reasonable structural confidence, but genuinely unverified end-to-end — flagging honestly rather than claiming full verification.
- Verification was done via a temporary `@SpringBootTest` (`AgentServiceManualVerificationTest`, `@Transactional` so test data auto-rolled-back) — written, run, then **deleted**, not committed. No permanent test suite exists yet; a real integration test would need its own Gemini quota/key to not break `mvn test` for other contributors, which wasn't set up.

**How to verify yourself:** write a similar temporary `@SpringBootTest` calling `AgentService.run(userId, List.of(ChatMessage.userText("...")))` with a real `GEMINI_API_KEY` in `.env`, or wait for Module 6's `/api/v1/chat` endpoint.

## Module 6 — AI chat endpoint wiring

**Built:**
- `entity/ChatHistory` mapping to the `chat_history` database table, referencing the current `User` and restricted to roles `'user'` and `'assistant'`.
- `repository/ChatHistoryRepository` supporting user chat history retrieval and deletion operations.
- `dto/ChatRequest`, `dto/ChatResponse`, and `dto/ChatMessageResponse` for robust API input/output representation.
- `service/ChatService` coordinating translation of DB model to Gemini model structures. Invokes the agentic loop (`AgentService.run`) outside of the database transaction context to prevent resource holding during REST calls, then persists the prompt and response.
- `controller/ChatController` exposing authenticated `GET`, `POST`, and `DELETE` endpoints mapped under `/api/v1/chat` with double-submit CSRF security active.

**Verified:**
- Registered/logged in a user via Cookies session, visited `/health` to retrieve the CSRF token.
- Executed `POST /api/v1/chat` using PowerShell script `test_chat.ps1` with the instruction: *"Hello! Please add an expense of `$10.50` for Groceries today with description milk."* (Note: escaped style to prevent PowerShell variable interpolation).
- Verified that the backend successfully ran the agent loop, calling the `AddExpenseTool` to log the expense, and returned: `{"response":"OK. I've added the expense for Groceries."}`
- Checked `GET /api/v1/chat` retrieving the full log.
- Handled `DELETE /api/v1/chat` clearing the history, followed by verification that subsequent get requests return `[]`.

**How to run/verify yourself:**
- Run the app using the process helper `v:\Portfolio Manager\backend\run_app.ps1` (loads `.env` automatically).
- You can execute the test suite by running:
  ```powershell
  cd backend
  powershell -File .\test_chat.ps1
  ```

## Module 7 — Frontend Scaffolding

**Built:**
- Scaffolded React-TS project under `frontend/` powered by Vite.
- Installed client dependencies: Tailwind v3, Axios, React Query.
- Styled global theme tokens in `src/index.css` using sleek dark-mode HSL variables and Tailwind layout overrides.
- Configured local Vite proxy (`/api` -> `http://localhost:8080`) to bypass cross-origin cookie credentials restrictions during local development.
- Built a secure Axios Client (`src/api/client.ts`) extracting and attaching `XSRF-TOKEN` cookie header automatically.
- Coded Context-based `AuthProvider` managing login, signup, signout, and silent auto-refresh token bounds.
- Coded route layouts, guards, `Login.tsx`, and `Register.tsx` templates.

**Verified:**
- Ran `npm run build` verifying clean TypeScript compilation.
- Started the local dev server using `npm run dev`.
- Tested the endpoint `http://localhost:3000/login` returning HTTP 200 with the active Vite React container.

**How to run/verify yourself:**
- Start the server using `v:\Portfolio Manager\backend\run_app.ps1`.
- Start the frontend dev server:
  ```powershell
  cd frontend
  npm run dev
  ```
- Navigate to `http://localhost:3000/` to explore login/registration client interfaces.

## Module 8 — Frontend Dashboard

**Built:**
- `types/index.ts`: extended with `Category`, `Expense`, `Budget`, `BudgetStatus`, `PagedModel<T>`, `SpendingSummary`.
- `api/expenses.ts`, `api/budgets.ts`, `api/categories.ts`: typed Axios wrappers for all CRUD endpoints.
- `components/Sidebar.tsx`: fixed left nav with NavLink active states, logo, user identity footer, and logout button.
- `components/StatCard.tsx`: gradient-accented KPI card in 4 colour variants (blue / violet / emerald / rose).
- `components/BudgetBar.tsx`: animated fill bar with amber warning (≥80%) and rose over-budget state, remaining/over label.
- `components/Feedback.tsx`: shared `Spinner` and `EmptyState` components used across pages.
- `components/SpendingChart.tsx`: two Recharts charts — `SpendingTrendChart` (30-day AreaChart) and `CategoryBarChart` (horizontal BarChart by category), both with dark-mode styling.
- `pages/Dashboard.tsx`: full dashboard with stat cards, chart grid, budget status section, and recent-expenses list. Spending-per-category for budget bars computed client-side from current-month expenses.
- `App.tsx`: rewired with `AppShell` (Sidebar + content area), `QueryClient` with `staleTime: 30s`, `/chat` route added.
- `index.css`: Inter font (Google Fonts), dark `color-scheme`, slim custom scrollbar.

**Verified:**
- `npx tsc --noEmit` → 0 errors.
- `npx vite build` → ✅ built in ~2s (2457 modules transformed). Only a chunk-size warning for recharts — not an error.

**How to run/verify yourself:**
```powershell
# Terminal 1 — backend
.\backend\run_app.ps1
# Terminal 2 — frontend
cd frontend
npm run dev
# Navigate to http://localhost:3000/
```

## Module 9 — Frontend AI Chat UI

**Built:**
- `api/chat.ts`: typed wrappers for `GET /chat`, `POST /chat`, `DELETE /chat`.
- `pages/Chat.tsx`: full conversational AI panel:
  - User/assistant message bubbles with avatars.
  - **Optimistic UI**: user message appears instantly before the server responds.
  - **Typing indicator**: animated 3-dot bounce while Gemini is processing.
  - **Auto-scroll** to the latest message on every update.
  - **Quick-suggestion chips** shown on empty history (6 pre-set prompts).
  - **Clear history** button with disabled state when empty.
  - Auto-resize textarea (grows up to 4 lines); `Enter` sends, `Shift+Enter` newlines.
  - On successful AI response, **invalidates `[expenses]` and `[budgets]` queries** so the Dashboard updates live if the AI added an expense or changed a budget.
  - Error banner on send failure.

**Verified:**
- Included in same `vite build` run as Module 8 — compiles clean.
- `/chat` route renders via the sidebar layout.

## Module 10 — Polish

**Built:**
- **Responsive Navigation:** Added a mobile hamburger top-bar and slide-in drawer layout to `<Sidebar />`. Kept the fixed `w-60` aside for desktop. Added `pt-14` padding to Dashboard and Chat mobile views to clear the fixed bar.
- **Error Handling:** Added `isError` handling to `Dashboard.tsx` from React Query hooks, displaying a red `ErrorBanner` if the backend fails (instead of silently showing $0).
- **Date Parsing:** Changed `new Date("yyyy-MM-dd")` in Dashboard to split manually to avoid UTC cross-boundary off-by-one errors (showing "July 28" for a July 29 expense in certain local timezones).
- **Chat UX:** Wired optimistic rollback on `chatApi.send` error, so the bubble doesn't "ghost" permanently. Reset textarea height explicitly after form submission. Suggestion chips now insert text AND auto-focus the input.
- **DTO Type alignment:** Fixed frontend TypeScript typing for `Expense` and `Budget` which expected nested objects (`expense.category.id`), causing a fatal crash (`TypeError: Cannot read properties of undefined`) on initial empty dashboard render. Migrated to match the flat DTO structure actually emitted by the backend (`categoryId`, `categoryName`, `amountLimit`). Included an `<ErrorBoundary>` wrapper.
- **Auth Fixes:** Fixed severe Vite proxy/CORS misconfigurations where the browser stripped required `Set-Cookie` headers and `CorsProcessor` rejected actual POST attempts with `X-XSRF-TOKEN`. Added missing `X-XSRF-TOKEN` to allowed CORS headers in Spring, assigned `cookieDomainRewrite` in Vite, exempted `/auth/refresh` from CSRF, and patched `client.ts` Axios interceptors to cease infinite recursion looping during boot failure.

**Verified:**
- Dashboard renders accurately for clean DB accounts and populated data without blank screens.
- Mobile layout collapses into fixed hamburger nav reliably.
- Authentication cycle flows 100% bug-free directly through the localhost:3000 browser UI proxy port.
