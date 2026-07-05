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
- PostgreSQL (local or Docker) — added in Module 2
- Node 18+ — needed starting Module 7

## Running the backend

```bash
cd backend
mvn spring-boot:run
```

Health check: `GET http://localhost:8080/api/v1/health`

## Environment variables

Copy `.env.example` to `.env` and fill in real values. Never commit `.env`.

## Frontend

Not scaffolded yet — see Module 7 in [CLAUDE.md](CLAUDE.md).
