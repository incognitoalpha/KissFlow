# IBPA - Intelligent Business Process Automation Platform

A workflow automation platform where users describe business processes in plain English, get visual workflows generated automatically, and monitor execution through analytics and audit trails.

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
- Redis (caching, sessions)
- RabbitMQ (async jobs)
- JWT + OAuth2 authentication
- Flyway (migrations)
- Testcontainers (integration tests)

### Frontend
- React 18 + TypeScript
- React Flow (workflow editor)
- ECharts (analytics dashboard)
- React Query (server state)
- Zustand (local state)

### AI Integration
- OpenAI, Gemini, or Grok for NL → workflow generation
- Structured JSON-mode output with validation

### Infrastructure
- Docker Compose (local dev)
- Prometheus + Grafana (metrics)
- Kubernetes (deployment target)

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

2. Start infrastructure:
```bash
docker-compose up -d postgres redis rabbitmq
```

3. Run backend:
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
docker-compose up
```

## Testing

```bash
# Backend unit tests
cd backend && ./mvnw test

# Backend integration tests (requires Docker)
cd backend && ./mvnw verify -P integration-tests

# Frontend tests
cd frontend && npm test

# Type checking
cd frontend && npm run type-check
```

## Project Structure

```
/
├── backend/src/main/java/com/ibpa/
│   ├── auth/         # JWT, OAuth2, RBAC
│   ├── workflow/     # Engine, definitions, instances
│   ├── ai/           # LLM integration, workflow generation
│   ├── analytics/    # Dashboard metrics
│   ├── notification/ # Email, SLA monitoring
│   ├── audit/        # Audit logs
│   └── common/       # Shared config, exceptions
├── frontend/src/
│   ├── features/     # Feature-based modules
│   ├── api/          # Typed API client
│   └── shared/       # Common components
└── docs/
    ├── schema.sql    # Database schema
    └── openapi.yaml  # API documentation
```

## Development Guidelines

See `CLAUDE.md` for detailed coding conventions and workflow.

### Key Principles
- Package-by-feature, not package-by-layer
- Modules communicate via events/queues, never direct imports across boundaries
- Constructor injection only (Lombok @RequiredArgsConstructor)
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
