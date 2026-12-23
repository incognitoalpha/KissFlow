# IBPA - Intelligent Business Process Automation Platform

A workflow automation platform where users describe business processes in plain English, get visual workflows generated automatically, and monitor execution through analytics and audit trails.

## Features

- **Auth & RBAC:** JWT access/refresh tokens (single-use refresh rotation), ADMIN / EDITOR / VIEWER roles
- **Workflow editor:** React Flow canvas with task, approval, and decision nodes
- **Workflow engine:** publish definitions, start instances, advance nodes, auto-assigned approval/task steps
- **AI workflow generation:** natural-language prompt → validated workflow JSON (one retry on invalid output)
- **AI chat assistant:** answers questions using recent instances and overdue tasks
- **SLA & tasks:** task inbox with approve/reject, SLA deadlines, breach detection, in-app + email notifications
- **Analytics & audit:** per-workflow metrics dashboards and entity audit trail
- **Marketplace & Kissflow export:** clone published templates and export definitions to Kissflow format (feature flag)
- **Multi-provider AI:** OpenAI, Gemini, or Grok selected via `AI_PROVIDER`

## Architecture

**Modular Monolith** - Single Spring Boot deployable with strict package boundaries, designed for potential service extraction.

```
Frontend (React + TypeScript) → REST API → Spring Boot
                                            ↓
                                   PostgreSQL + Redis + RabbitMQ
```

### Why Modular Monolith, Not Microservices?

For a solo capstone project, a modular monolith demonstrates the same service-boundary design skill without the operational overhead of multiple deployables, CI/CD pipelines, and distributed tracing. Packages (`auth`, `workflow`, `ai`, `analytics`, `notification`, `audit`) communicate via Spring events and message queues—exactly as if they were separate services.

### Why RabbitMQ, Not Kafka?

This project needs reliable task-queue delivery (SLA checks, notifications), not high-throughput event streaming. RabbitMQ fits directly with simpler operations.

## Tech Stack

### Backend
- Java 17, Spring Boot 3.2
- PostgreSQL 16 (with JSONB for workflow definitions)
- RabbitMQ (async SLA/notification jobs)
- Redis 7 (provisioned in Docker Compose for future caching; not required at runtime yet)
- JWT authentication (OAuth2 Google config present but login flow not implemented yet)
- Flyway (migrations)
- Spring Test + Mockito + H2 test profile (Testcontainers dependency present)

### Frontend
- React 18 + TypeScript
- React Flow (workflow editor)
- ECharts (analytics dashboard)
- React Query (server state)
- Zustand (local state)

### AI Integration
- OpenAI, Gemini, or Grok for NL → workflow generation + analytics chat
- Selected with `AI_PROVIDER=openai|gemini|grok`; per-provider key/model/URL env vars (see `.env.example`)
- JSON-mode output where supported, with graph validation and one retry; provider errors return 502

### Infrastructure
- Docker Compose (Postgres, Redis, RabbitMQ, backend, frontend)
- Spring Boot Actuator + Micrometer Prometheus metrics endpoint (`/actuator/prometheus`; no bundled Grafana/K8s manifests)

## Getting Started

### Prerequisites
- Java 17+
- Node.js 20+
- Docker & Docker Compose

### Setup

1. Clone and configure:
```bash
cp .env.example .env
# Edit .env with AI_PROVIDER and the matching OpenAI/Gemini/Grok API key
```
Docker Compose reads `.env` automatically. When running the backend directly with Maven, export the needed variables into your shell first (Spring Boot does not load `.env` by itself).

2. Start infrastructure:
```bash
docker compose up -d postgres redis rabbitmq
```

3. Run backend (defaults work for local Postgres/RabbitMQ):
```bash
cd backend
./mvnw spring-boot:run
```

4. Run frontend:
```bash
cd frontend
npm install
npm run dev
```

5. Access:
- Frontend: http://localhost:5173
- Backend API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- RabbitMQ Management: http://localhost:15672 (guest/guest)

### Full Docker Setup
```bash
docker compose up --build
```

## Testing

```bash
# Backend unit/integration tests (H2 test profile)
cd backend && ./mvnw test

# Backend verify with integration-tests profile (requires Docker for Testcontainers)
cd backend && ./mvnw clean verify -P integration-tests

# Frontend tests (one-shot)
cd frontend && npm test -- --run

# Type checking, linting, build
cd frontend && npm run type-check && npm run lint && npm run build
```

## Project Structure

```
/
├── backend/src/main/java/com/ibpa/
│   ├── auth/         # JWT auth, users, RBAC
│   ├── workflow/     # Engine, definitions, instances, tasks, DTOs/mappers
│   ├── ai/           # AI clients (OpenAI/Gemini/Grok), generation, chat
│   ├── analytics/    # Dashboard metrics
│   ├── notification/ # In-app notifications, email, SLA scheduler
│   ├── audit/        # Audit logs
│   ├── marketplace/  # Template marketplace + clone
│   ├── kissflow/     # Kissflow export integration
│   └── common/       # Shared config, security, exceptions
├── frontend/src/
│   ├── features/     # auth, editor, tasks, dashboard, chat, marketplace, notifications, workflows
│   ├── api/          # Typed API client + auth refresh interceptor
│   └── shared/       # Layout and navigation
├── docs/
│   ├── schema.sql    # Database schema
│   └── openapi.yaml  # API documentation
└── .github/workflows/ci.yml
```

## Development Guidelines

See `CLAUDE.md` for detailed coding conventions and workflow.

### Key Principles
- Package-by-feature, not package-by-layer
- Modules communicate via events/queues, never direct imports across boundaries
- Constructor injection only (explicit constructors or Lombok `@RequiredArgsConstructor`)
- Write tests alongside code, not after
- 70%+ coverage on `workflow` and `ai` packages

<!--## Module Tiers

### Tier 1 (Core - MUST BUILD)
1. Auth & RBAC
2. Workflow Engine
3. Workflow Editor (React Flow)
4. AI Workflow Generator
5. Analytics Dashboard

### Tier 2 (Build if Tier 1 stable)
6. SLA Monitoring
7. Notification Engine
8. Audit Logs

### Tier 3 (Stretch goals)
9. Kissflow Integration
10. Workflow Marketplace
11. AI Chat Assistant -->

## API Documentation

OpenAPI spec available at `/v3/api-docs` when backend is running.
Interactive docs at `/swagger-ui.html`.

## License

MIT
