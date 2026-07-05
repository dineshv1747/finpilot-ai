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
- [ ] 2. Database schema & migrations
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
