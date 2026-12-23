# Product Requirements Document (PRD)
## Intelligent Business Process Automation Platform (IBPA)

**Version:** 1.0
**Owner:** [Your Name]
**Purpose:** Capstone project + portfolio piece targeting workflow-automation companies (e.g. Kissflow)
**Doc status:** Living document — update as scope/decisions change. This is the source of truth for Claude Code.

---

## 1. Executive Summary

IBPA is a workflow automation platform where users describe a business process in plain English, get a visual, editable workflow generated automatically, run that workflow against real triggers, and monitor its execution through SLAs, analytics, and audit trails.

It is scoped as a **modular monolith**, not a microservices system. This is a deliberate engineering decision (see §4.2), not a limitation — the goal is to ship something deep and polished rather than wide and shallow.

### 1.1 Goals
1. Demonstrate full-stack engineering competence (React/TS frontend, Spring Boot backend, PostgreSQL, Redis, message queue, Docker/K8s deployment).
2. Demonstrate applied AI integration that is genuinely useful, not decorative (NL → workflow graph generation).
3. Produce a live, demoable, well-documented, tested artifact suitable for a hiring portfolio.
4. Mirror concepts core to enterprise workflow platforms (Kissflow, Zapier, Camunda, Temporal) closely enough to be an obvious, credible conversation-starter in an interview.

### 1.2 Non-goals (explicitly out of scope for v1)
- True microservices deployment (each "service" is a package/module inside one deployable, with clean boundaries — see §4.2).
- Multi-tenant SaaS billing, org hierarchies, marketplace monetization.
- A general-purpose low-code UI builder (forms, pages). We only build workflow logic, not full app-building.
- Kafka. We use RabbitMQ (see §4.3 for rationale).
- Building a literal clone of Kissflow's product surface. The Kissflow integration is a single, well-documented export use case — not a core module.

---

## 2. Module Tiers (Scope Discipline)

Claude Code and the developer MUST treat these tiers as hard priority order. Do not start Tier 2 work until Tier 1 is functionally complete, tested, and demoable end-to-end.

### Tier 1 — MUST BUILD (the actual capstone)
| # | Module | One-line description |
|---|--------|----------------------|
| 1 | Auth & RBAC | JWT + OAuth2 login, roles (Admin/Editor/Viewer), route/endpoint guards |
| 2 | Workflow Engine (backend) | States, transitions, conditions, execution runtime, persistence |
| 3 | Drag-and-Drop Workflow Editor | React Flow canvas: create/edit workflow graphs visually |
| 4 | AI Workflow Generator | NL prompt → structured workflow JSON → rendered graph |
| 5 | Analytics Dashboard | ECharts: throughput, SLA breach rate, bottleneck stage, completion time |

### Tier 2 — BUILD IF TIER 1 IS DONE AND STABLE
| # | Module | Notes |
|---|--------|-------|
| 6 | SLA Monitoring | Deadline field per stage; background job flags/escalates breaches |
| 7 | Notification Engine | Email (and optionally webhook) on state transition / SLA breach |
| 8 | Audit Logs | Append-only log of who did what, when, to which workflow instance |

### Tier 3 — STRETCH / CUT IF TIME-CONSTRAINED
| # | Module | Notes |
|---|--------|-------|
| 9 | Kissflow Integration | ONE use case: export a completed workflow definition to Kissflow via their public API. Not a "service," a single documented feature. |
| 10 | Workflow Marketplace | Browse/clone public workflow templates. Cut first if time runs short. |
| 11 | AI Chat Assistant | Conversational Q&A over workflow state ("why is instance #42 late?"). Nice-to-have layered on top of the AI Workflow Generator's existing LLM plumbing. |

**Rule for Claude Code:** if a session runs long or scope needs to be cut, cut from the bottom of this list up. Never sacrifice Tier 1 polish to start a Tier 3 module.

---

## 3. User Personas & Core User Stories

### Personas
- **Process Owner (Admin)** — designs workflows, sets SLAs, views analytics.
- **Approver/Actor (Editor)** — acts on tasks assigned to them (approve/reject/complete a step).
- **Viewer (Auditor)** — read-only access to workflows, instances, and audit logs.

### Core User Stories (Tier 1)
1. As a Process Owner, I can type "New employee onboarding: HR submits request, manager approves, IT provisions accounts, HR sends welcome email" and get a working draft workflow graph in under 10 seconds.
2. As a Process Owner, I can drag nodes onto a canvas, connect them, and configure each node's type (task, decision, approval, automated action).
3. As an Approver, I can see workflow instances awaiting my action, and approve/reject with a comment.
4. As a Process Owner, I can view a dashboard showing average cycle time, SLA breach %, and the slowest stage across all instances of a workflow.
5. As an Admin, I can create users and assign roles; non-admins cannot access user management or delete workflows.

---

## 4. Architecture

### 4.1 High-Level Diagram

```
                        ┌─────────────────────────┐
                        │      React + TS SPA      │
                        │  (Editor, Dashboard, UI) │
                        └────────────┬─────────────┘
                                     │ REST (JSON) + JWT
                                     ▼
                     ┌───────────────────────────────┐
                     │   Spring Boot Application      │
                     │   (single deployable)          │
                     │                                │
                     │  ┌──────────┐  ┌─────────────┐ │
                     │  │  auth/   │  │ workflow/    │ │
                     │  ├──────────┤  ├─────────────┤ │
                     │  │  ai/     │  │ analytics/   │ │
                     │  ├──────────┤  ├─────────────┤ │
                     │  │ notify/  │  │ audit/       │ │
                     │  └──────────┘  └─────────────┘ │
                     └───┬──────────┬──────────┬──────┘
                         │          │          │
                 ┌───────▼──┐  ┌────▼────┐ ┌───▼────────┐
                 │PostgreSQL│  │  Redis  │ │ RabbitMQ   │
                 │ (source  │  │ (cache, │ │ (async     │
                 │  of      │  │ sessions│ │ jobs: SLA  │
                 │  truth)  │  │ )       │ │ checks,    │
                 └──────────┘  └─────────┘ │ notify)    │
                                           └────────────┘
                         │
                    ┌────▼─────┐
                    │ OpenAI/  │  (external, called from ai/ module only)
                    │ Gemini   │
                    └──────────┘
```

### 4.2 Why a Modular Monolith, Not Microservices

For a solo capstone:
- Six independently deployed services means six sets of CI/CD pipelines, six sets of inter-service auth, network failure handling, distributed tracing, and six times the operational surface to debug — all for functionality one deployable can provide.
- A **modular monolith** — one Spring Boot app, organized into strictly-separated packages (`auth`, `workflow`, `ai`, `analytics`, `notification`, `audit`) with no cross-package entity leakage — demonstrates the *same* service-boundary design skill without the operational tax.
- **Exception:** the `ai` module MAY be extracted into a separate deployable later (Tier 3 stretch) to demonstrate you understand how to peel a bounded context out into its own service. Do this only after Tier 1 and 2 are solid.

Package rule: `workflow` package must never import from `analytics` or `notification` internals directly — communicate via Spring application events or the message queue, exactly as if these were separate services. This is what makes the "designed for extraction" claim in your README true rather than aspirational.

### 4.3 Why RabbitMQ, Not Kafka

Kafka is built for high-throughput event streaming with multiple consumer groups replaying history. This project has none of that: a handful of async jobs (SLA deadline checks, sending notifications) that need reliable at-least-once delivery. RabbitMQ's task-queue model fits directly with far less operational complexity (no Zookeeper/KRaft, no partition planning). Document this trade-off explicitly in the README — it is a *signal of judgment*, not a limitation to hide.

### 4.4 Data Flow: AI Workflow Generation

```
User prompt (NL)
   │
   ▼
POST /api/ai/generate-workflow
   │
   ▼
ai/ module builds a strict system prompt requiring JSON-only output
   │
   ▼
Call to OpenAI/Gemini (structured output / JSON mode)
   │
   ▼
Validate response against WorkflowDefinition JSON schema
   │
   ├── invalid/malformed → retry once with error appended to prompt, else 422 to client
   │
   ▼
Return WorkflowDefinition JSON to frontend
   │
   ▼
React Flow renders nodes/edges from JSON (editable immediately)
```

---

## 5. Data Model (Core Entities)

```sql
-- Simplified core schema — see /docs/schema.sql for full DDL

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255),        -- null if OAuth2-only account
    display_name VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'VIEWER', -- ADMIN | EDITOR | VIEWER
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE workflow_definitions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    version INT NOT NULL DEFAULT 1,
    graph_json JSONB NOT NULL,          -- React Flow nodes + edges + node configs
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_published BOOLEAN NOT NULL DEFAULT false
);

CREATE TABLE workflow_instances (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    definition_id UUID NOT NULL REFERENCES workflow_definitions(id),
    status VARCHAR(50) NOT NULL DEFAULT 'RUNNING', -- RUNNING | COMPLETED | FAILED | CANCELLED
    current_node_id VARCHAR(100) NOT NULL,
    context_json JSONB NOT NULL DEFAULT '{}',       -- runtime variables/payload
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ
);

CREATE TABLE workflow_tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    instance_id UUID NOT NULL REFERENCES workflow_instances(id),
    node_id VARCHAR(100) NOT NULL,
    assigned_to UUID REFERENCES users(id),
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',  -- PENDING | APPROVED | REJECTED | DONE
    sla_deadline TIMESTAMPTZ,
    sla_breached BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at TIMESTAMPTZ,
    comment TEXT
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id UUID REFERENCES users(id),
    action VARCHAR(100) NOT NULL,        -- e.g. WORKFLOW_CREATED, TASK_APPROVED
    entity_type VARCHAR(100) NOT NULL,
    entity_id UUID NOT NULL,
    metadata_json JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_instances_definition ON workflow_instances(definition_id);
CREATE INDEX idx_tasks_instance ON workflow_tasks(instance_id);
CREATE INDEX idx_tasks_assigned ON workflow_tasks(assigned_to, status);
CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id);
```

---

## 6. API Design (Representative Endpoints)

Full contract lives in `/docs/openapi.yaml` (generated via springdoc-openapi — see §9). Representative subset:

```yaml
# openapi.yaml (excerpt)
paths:
  /api/auth/login:
    post:
      summary: Authenticate and receive JWT
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                email: { type: string }
                password: { type: string }
      responses:
        '200':
          description: JWT issued
          content:
            application/json:
              schema:
                type: object
                properties:
                  accessToken: { type: string }
                  refreshToken: { type: string }

  /api/ai/generate-workflow:
    post:
      summary: Generate a workflow definition from a natural-language prompt
      security: [{ bearerAuth: [] }]
      requestBody:
        content:
          application/json:
            schema:
              type: object
              properties:
                prompt: { type: string, example: "New hire onboarding with manager approval" }
      responses:
        '200':
          description: Draft WorkflowDefinition JSON
        '422':
          description: Model returned invalid structure after retry

  /api/workflows/{id}/instances:
    post:
      summary: Start a new instance of a published workflow definition
      security: [{ bearerAuth: [] }]

  /api/tasks/{id}/action:
    post:
      summary: Approve/reject/complete a task, advancing the workflow instance
      security: [{ bearerAuth: [] }]

  /api/analytics/workflows/{id}/summary:
    get:
      summary: Cycle time, SLA breach %, bottleneck stage for a workflow definition
      security: [{ bearerAuth: [] }]
```

---

## 7. Key Implementation Snippets

### 7.1 Workflow Engine — Core State Transition Logic (Spring Boot)

```java
// workflow/service/WorkflowEngineService.java
@Service
@RequiredArgsConstructor
public class WorkflowEngineService {

    private final WorkflowInstanceRepository instanceRepo;
    private final WorkflowTaskRepository taskRepo;
    private final ApplicationEventPublisher events; // decouples from notification/analytics

    @Transactional
    public WorkflowInstance advance(UUID instanceId, String nodeId, TaskAction action, String comment) {
        WorkflowInstance instance = instanceRepo.findByIdForUpdate(instanceId)
            .orElseThrow(() -> new NotFoundException("Instance not found: " + instanceId));

        WorkflowDefinition def = instance.getDefinition();
        WorkflowNode currentNode = def.getNode(nodeId);

        if (!currentNode.getId().equals(instance.getCurrentNodeId())) {
            throw new IllegalStateException("Node mismatch — instance already advanced");
        }

        WorkflowNode nextNode = currentNode.resolveNext(action, instance.getContext());

        instance.setCurrentNodeId(nextNode.getId());
        if (nextNode.isTerminal()) {
            instance.complete();
        }
        instanceRepo.save(instance);

        // Publish, don't call notification/analytics modules directly.
        events.publishEvent(new WorkflowAdvancedEvent(instance.getId(), currentNode.getId(),
                nextNode.getId(), action, comment));

        return instance;
    }
}
```

### 7.2 AI Workflow Generator — Prompt Construction & Validation

```java
// ai/service/WorkflowGenerationService.java
@Service
@RequiredArgsConstructor
public class WorkflowGenerationService {

    private final ChatModelClient chatModel; // thin wrapper over OpenAI/Gemini SDK
    private final WorkflowSchemaValidator validator;

    private static final String SYSTEM_PROMPT = """
        You convert a business process description into a JSON workflow graph.
        Respond with ONLY valid JSON matching this schema — no prose, no markdown fences:
        {
          "nodes": [{"id": string, "type": "start"|"task"|"approval"|"decision"|"end",
                      "label": string, "assigneeRole": string|null}],
          "edges": [{"source": string, "target": string, "condition": string|null}]
        }
        Rules: exactly one "start" node, at least one "end" node, every node reachable from start.
        """;

    public WorkflowDefinitionDraft generate(String userPrompt) {
        String raw = chatModel.complete(SYSTEM_PROMPT, userPrompt);
        Optional<WorkflowDefinitionDraft> parsed = validator.parseAndValidate(raw);

        if (parsed.isEmpty()) {
            // one retry with the validation error fed back — improves reliability a lot
            String retryPrompt = userPrompt + "\n\nPrevious attempt was invalid: "
                    + validator.lastError() + "\nFix and return valid JSON only.";
            raw = chatModel.complete(SYSTEM_PROMPT, retryPrompt);
            parsed = validator.parseAndValidate(raw);
        }

        return parsed.orElseThrow(() ->
                new UnprocessableEntityException("AI failed to produce a valid workflow graph"));
    }
}
```

### 7.3 React Flow — Editor Canvas (Frontend)

```tsx
// src/features/editor/WorkflowCanvas.tsx
import { useCallback } from 'react';
import ReactFlow, {
  Background, Controls, MiniMap, addEdge,
  useNodesState, useEdgesState, Connection, Edge
} from 'reactflow';
import 'reactflow/dist/style.css';
import { TaskNode } from './nodes/TaskNode';
import { ApprovalNode } from './nodes/ApprovalNode';
import { DecisionNode } from './nodes/DecisionNode';

const nodeTypes = { task: TaskNode, approval: ApprovalNode, decision: DecisionNode };

export function WorkflowCanvas({ initialGraph }: { initialGraph: WorkflowGraph }) {
  const [nodes, setNodes, onNodesChange] = useNodesState(initialGraph.nodes);
  const [edges, setEdges, onEdgesChange] = useEdgesState(initialGraph.edges);

  const onConnect = useCallback(
    (params: Connection | Edge) => setEdges((eds) => addEdge(params, eds)),
    [setEdges]
  );

  return (
    <div style={{ height: '80vh' }}>
      <ReactFlow
        nodes={nodes}
        edges={edges}
        nodeTypes={nodeTypes}
        onNodesChange={onNodesChange}
        onEdgesChange={onEdgesChange}
        onConnect={onConnect}
        fitView
      >
        <Background />
        <Controls />
        <MiniMap />
      </ReactFlow>
    </div>
  );
}
```

### 7.4 SLA Breach Check (Async Job via RabbitMQ)

```java
// notification/scheduler/SlaCheckScheduler.java
@Component
@RequiredArgsConstructor
public class SlaCheckScheduler {

    private final WorkflowTaskRepository taskRepo;
    private final RabbitTemplate rabbitTemplate;

    @Scheduled(fixedRate = 60_000) // every minute — fine for a capstone; document the trade-off
    public void checkOverdueTasks() {
        List<WorkflowTask> overdue = taskRepo.findPendingPastDeadline(Instant.now());
        for (WorkflowTask task : overdue) {
            task.markBreached();
            taskRepo.save(task);
            rabbitTemplate.convertAndSend("sla.breach.exchange", "sla.breach",
                new SlaBreachMessage(task.getId(), task.getInstanceId(), task.getAssignedTo()));
        }
    }
}
```

### 7.5 Docker Compose (Local Dev)

```yaml
# docker-compose.yml
version: "3.9"
services:
  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: ibpa
      POSTGRES_USER: ibpa
      POSTGRES_PASSWORD: ibpa_dev_only
    ports: ["5432:5432"]
    volumes: ["pgdata:/var/lib/postgresql/data"]

  redis:
    image: redis:7-alpine
    ports: ["6379:6379"]

  rabbitmq:
    image: rabbitmq:3.13-management-alpine
    ports: ["5672:5672", "15672:15672"]

  backend:
    build: ./backend
    depends_on: [postgres, redis, rabbitmq]
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/ibpa
      SPRING_REDIS_HOST: redis
      SPRING_RABBITMQ_HOST: rabbitmq
      OPENAI_API_KEY: ${OPENAI_API_KEY}
    ports: ["8080:8080"]

  frontend:
    build: ./frontend
    depends_on: [backend]
    ports: ["5173:5173"]

volumes:
  pgdata:
```

---

## 8. Non-Functional Requirements

| Category | Requirement |
|---|---|
| Security | JWT access tokens (15 min expiry) + refresh tokens; passwords hashed with BCrypt; all mutating endpoints require role check via `@PreAuthorize` |
| Performance | Workflow instance advance() < 200ms p95 excluding AI calls |
| Reliability | SLA check job must be idempotent (safe to re-run if it crashes mid-batch) |
| Observability | Prometheus metrics on: task queue depth, AI generation latency/error rate, HTTP 5xx rate |
| Testing | ≥ 70% line coverage on `workflow` and `ai` packages; integration tests for the full advance-a-task-through-a-workflow path |
| Accessibility | Editor keyboard-navigable for node selection at minimum (full a11y is a stretch goal) |

---

## 9. Testing & Documentation Requirements

- **Unit tests:** JUnit 5 + Mockito for backend services; Vitest + React Testing Library for frontend components.
- **Integration tests:** Testcontainers spinning up real PostgreSQL + RabbitMQ for workflow engine tests — this is a strong signal in review, don't skip it.
- **API docs:** springdoc-openapi auto-generates `/v3/api-docs` and Swagger UI at `/swagger-ui.html`. Commit the generated `openapi.yaml` to `/docs`.
- **README requirements:**
  - Architecture diagram (reuse §4.1)
  - Explicit trade-off callouts (modular monolith vs microservices, RabbitMQ vs Kafka) — these demonstrate judgment
  - Setup instructions (`docker-compose up`, seed data script)
  - Link to demo video and live deployment
- **Demo video (3–5 min) script outline:**
  1. (30s) Problem statement — manual process bottlenecks
  2. (60s) Type an NL prompt → AI generates workflow → show it rendered
  3. (60s) Edit the graph manually, publish it
  4. (60s) Start an instance, act on a task as an approver
  5. (30s) Show analytics dashboard + an SLA breach notification firing
  6. (30s) Close on architecture diagram + trade-off callouts

---

## 10. Milestones / Phased Plan

| Phase | Weeks | Deliverable |
|---|---|---|
| 1 | 1–3 | Auth/RBAC + Workflow Engine (backend) + basic Editor rendering a static graph |
| 2 | 4–6 | AI Workflow Generator wired end-to-end + Analytics Dashboard v1 |
| 3 | 7–8 | SLA Monitoring + Notification Engine + Audit Logs |
| 4 | 9–10 | Deployment (Docker/K8s), test coverage push, README, demo video, (stretch: Kissflow export) |

**Definition of done for each phase:** feature works end-to-end through the UI, has tests, and is demoable — not just "code exists."

---

## 11. Skills Required

### Core (must have before starting)
- Java 17+, Spring Boot (Web, Data JPA, Security, Validation)
- React 18 + TypeScript, React Flow, basic state management (React Query or Zustand)
- PostgreSQL + SQL, JPA/Hibernate mapping including JSONB columns
- REST API design, JWT/OAuth2 fundamentals
- Docker & docker-compose

### Needed during the project (fine to learn as you go)
- Redis (basic caching/session use — not deep Redis expertise)
- RabbitMQ (queues, exchanges, `@RabbitListener`)
- Apache ECharts (or a React chart wrapper)
- Prompt engineering for structured/JSON-mode LLM output + schema validation
- springdoc-openapi / Swagger annotations
- JUnit5/Mockito, Testcontainers, Vitest/RTL
- GitHub Actions YAML for CI
- Basic Kubernetes manifests (Deployment, Service, Ingress) — doesn't need to be deep

### Nice-to-have (only if pursuing Tier 3)
- Kissflow public API auth model (check current docs before implementing)
- Extracting a Spring Boot module into an independently deployable service
- Prometheus/Grafana dashboard authoring

---

## 12. Open Questions / Decisions Log

Use this section to record decisions as they're made so Claude Code always has current context.

### ✅ Decided (Tier 1 - July 7, 2026)

1. **Modular Monolith Architecture**
   - Decision: Single Spring Boot deployable with strict package boundaries
   - Rationale: Solo capstone project, simpler deployment and debugging than microservices
   - Cross-module communication: Spring ApplicationEvent (in-process) + RabbitMQ (async tasks)

2. **RabbitMQ over Kafka**
   - Decision: Use RabbitMQ for async task queue
   - Rationale: Task-queue pattern (SLA checks, notifications) fits better than event streaming
   - Use case: At-least-once delivery for SLA breach detection and notifications

3. **JSONB for Workflow Graph Storage**
   - Decision: Store workflow graph as JSONB in PostgreSQL `workflow_definitions.graph_json`
   - Rationale: PostgreSQL native support, no separate schema versioning needed
   - Validation: Application layer validates against JSON schema before storage

4. **Pessimistic Locking for Workflow Advance**
   - Decision: `@Lock(LockModeType.PESSIMISTIC_WRITE)` on workflow instance advance operations
   - Rationale: Prevents race conditions on concurrent task completion
   - Trade-off: Throughput capped ~100 req/s, acceptable for this scale

5. **JWT-only Authentication (no OAuth2 yet)**
   - Decision: BCrypt + JWT (15min access, 7day refresh tokens) for MVP
   - Rationale: Covers core auth needs; Google OAuth2 login deferred to Tier 2/3
   - Revisit: Implement when user testing shows demand

6. **Multi-Provider AI Generation (OpenAI, Gemini, Grok)**
   - Decision: Select provider via `AI_PROVIDER` (`openai` | `gemini` | `grok`); each provider has its own API key/model/URL config
   - Rationale: Avoid vendor lock-in while keeping one `AiClient` interface for workflow generation and chat
   - JSON mode: request JSON output where the provider supports it; workflow graph is still validated and retried once on invalid output
   - Retry logic: Single retry with validation error feedback appended to prompt

7. **Ponytail Development Mode**
   - Decision: Used stdlib/Spring features over custom abstractions throughout
   - Examples: BCryptPasswordEncoder bean (not wrapper), RestTemplate (not custom HTTP client), direct JPA queries (not Criteria API)
   - Deliberate simplifications marked with `// ponytail:` comments where upgrade path needed

8. **Tier 2 Completion (July 7, 2026)**
   - Notification Inbox UI: Full implementation with backend persistence and frontend UI
   - Database: notifications table with read/unread tracking
   - Backend: NotificationService, NotificationController with pagination support
   - Frontend: NotificationInboxPage at /notifications route with mark as read functionality
   - Test coverage: 15 passing tests (NotificationService + NotificationListener)

9. **Tier 3 Completion (July 7, 2026)**
   - Kissflow Integration: Single export endpoint implemented as documented in §2
   - Implementation: KissflowExportService transforms workflow definitions to Kissflow format
   - Configuration: Feature flag (kissflow.enabled) and API key via environment variables
   - Frontend: Export button added to workflow list page
   - Test coverage: 6 passing tests (KissflowExportService + KissflowClient)
   
   - Marketplace: Test coverage added for existing implementation
   - Test coverage: 5 passing tests (MarketplaceService)
   
   - AI Chat Assistant: Test coverage added for existing implementation
   - Context building: Recent workflow instances + overdue tasks fed to LLM
   - Test coverage: 5 passing tests (ChatService)

10. **Integration Test Fixes (July 8, 2026)**
   - Fixed 9 pre-existing test failures (AuditControllerTest + Tier2IntegrationTest)
   - Root causes: Missing security filter exclusions, unmocked dependencies, invalid JPQL query
   - Solutions: Added excludeFilters pattern, mocked JwtUtil/RabbitTemplate, converted to native SQL
   - Final status: 71 tests, 0 failures, 0 errors - full test suite passing

### Fixes & Hardening (Dec 23, 2026)

1. **API and UX gaps fixed**
   - Added missing `GET /api/workflows` listing endpoint (frontend client already called it)
   - Added authenticated navigation bar with logout and notification inbox route
   - Fixed frontend type-check (`./types` import path) and canvas state-sync bugs
   - Node properties panel now edits `assigneeRole`, labels, and SLA minutes
2. **Security and correctness**
   - Notification controller resolves user UUID from `Authentication.getName()` instead of a null `@AuthenticationPrincipal User`
   - Notification mark-as-read enforces ownership (404 for other users' notifications)
   - Refresh tokens are single-use (rotated and old token revoked); disabled accounts cannot log in or refresh
   - `JwtAuthenticationFilter` is a bean in `SecurityConfig` only (no duplicate servlet registration); CORS wired into security filter chain
   - Workflow start/advance restricted to ADMIN/EDITOR; VIEWER remains read-only
   - Engine resolves pending tasks on advance and auto-assigns tasks when `assigneeRole` matches an active user
   - Global exception handler maps validation/illegal state to 400 JSON instead of 500
   - Marketplace clone checks template visibility; not-found errors return 404 instead of 500
   - AI generator validates duplicate IDs, edge references, start/end reachability, and re-prompts with validation feedback; timer cached
3. **Efficiency and housekeeping**
   - Analytics uses `@Transactional(readOnly = true)` and aggregate task breach count query
   - Notification listener queries tasks by instance+node instead of loading all tasks
   - Removed stale duplicate `backend/backend/` tree; fixed V2 Flyway migration (`audit_logs.updated_at`) and aligned `docs/schema.sql`
   - Added `docs/openapi.yaml`, ESLint config, Docker Compose fixes (backend jar mount, Vite proxy target), and `.env.example` completeness
   - Test status: 81 backend tests passing; frontend type-check, lint, build, and component tests passing
4. **Second hardening pass (Dec 23, 2026)**
   - Workflow endpoints and marketplace clone return DTOs instead of JPA entities, eliminating lazy-proxy serialization failures; `/error` is permitted and access-denied returns JSON 403
   - Duplicate registration returns 409 (`ConflictException`); malformed JSON bodies return 400; AI provider failures/timeouts return 502 (`ExternalServiceException`) instead of leaking internal errors
   - AI client uses constructor config, 10s connect / 30s read timeouts, configurable `OPENAI_API_URL`, and plain-text mode for chat; profile/chat queries are read-only transactions
   - Task listing moved behind `WorkflowEngineService` with `JOIN FETCH` on instance/SLA queries to avoid lazy N+1 loads; audit reads are read-only
   - Frontend adds single-flight refresh-token retry on 401 (handles rotated refresh tokens and clears session on failure), approve/reject actions in task inbox, and typed error extraction
   - Frontend route-level code splitting plus tree-shaken ECharts reduced the initial bundle from ~1.45 MB to ~228 KB (gzip ~77 KB); dashboard chunk ~493 KB
   - Runtime verified against Docker PostgreSQL 16: Flyway V1-V3 migrate cleanly, Hibernate `validate` starts, and smoke tests passed for auth (register/login/dup 409), workflow publish/start/advance, task assignment, notifications, audit actor capture, marketplace clone, CORS preflight, and viewer 403
   - Test status: 91 backend tests passing; frontend type-check, lint, build, and 9 tests across 4 files passing
5. **Multi-provider AI support (Dec 23, 2026)**
   - Added `AiClient` interface with `OpenAiCompatibleClient` (OpenAI + Grok) and `GeminiClient`; `AiClientConfig` selects provider from `AI_PROVIDER` case-insensitively and fails fast on unknown values
   - Gemini uses native Generative Language API with `x-goog-api-key` header (keeps key out of URL), configurable `GEMINI_API_URL`/`GEMINI_MODEL` (default `gemini-2.5-flash`)
   - Grok uses xAI OpenAI-compatible endpoint with `GROK_API_KEY` (fallback `XAI_API_KEY`), default model `grok-3-mini`
   - Workflow generation and chat now depend on `AiClient`; `.env.example`, `docker-compose.yml`, and test config updated; provider tests added

### 🔄 Open Questions

- [ ] Hosting for live deployment: Render/Railway/Fly.io (simple) vs self-managed K8s (more impressive but higher risk) — decide by end of Phase 1
- [x] ~~Whether to pursue Tier 3 Kissflow integration~~ — ✅ Completed as single export feature
- [x] ~~Integration test failures~~ — ✅ All 71 tests passing
