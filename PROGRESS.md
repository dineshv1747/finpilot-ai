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
- [ ] 3. Backend auth (JWT)
- [ ] 4. Core CRUD APIs
- [ ] 5. Gemini function-calling integration
- [ ] 6. AI chat endpoint wiring
- [ ] 7. Frontend scaffolding
- [ ] 8. Frontend dashboard
- [ ] 9. Frontend AI chat UI
- [ ] 10. Polish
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
