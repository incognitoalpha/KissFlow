# CLAUDE.md — Working Instructions for Claude Code
## Session Context Management

- When the conversation reaches approximately 60–70% of the available context window, create (or update) a `temp.md` file containing a concise but comprehensive summary of the session. Include the task objective, important decisions, completed work, file changes, pending items, assumptions, constraints, and any information required to seamlessly continue the work in a future session.
- At the end of every session, update `temp.md` to reflect the latest state, ensuring it always contains the most current and minimal context necessary for continuation while avoiding redundant or obsolete information.

Always use /ponytail skill when writing code and also always use /caveman skill during conversation. 
This file tells Claude Code how to work on this repository. Read this in full before making any changes. `PRD.md` is the source of truth for *what* to build; this file governs *how* to build it, session to session.

---

## 1. Project Context (read first)

This is a solo-developer capstone project: an Intelligent Business Process Automation Platform. It is intentionally scoped as a **modular monolith** (one Spring Boot deployable with strict internal package boundaries), not microservices. Do not "helpfully" split it into multiple services, add Kafka, or expand scope beyond what `PRD.md` specifies — scope creep is the single biggest risk to this project succeeding.

Always re-read `PRD.md` §2 (Module Tiers) before starting new work. **Tier 1 must be complete, tested, and demoable before any Tier 2 work begins. Tier 2 must be stable before any Tier 3 work begins.** If asked to build a Tier 3 feature while Tier 1 is incomplete, flag this to the user instead of proceeding.

---

## 2. Repository Structure (target layout)

```
/
├── PRD.md
├── CLAUDE.md
├── docker-compose.yml
├── backend/
│   ├── src/main/java/com/ibpa/
│   │   ├── auth/            # users, roles, JWT, OAuth2
│   │   ├── workflow/         # engine, definitions, instances, tasks
│   │   ├── ai/               # LLM client, prompt building, schema validation
│   │   ├── analytics/        # aggregation queries, dashboard endpoints
│   │   ├── notification/     # email/webhook sending, SLA scheduler
│   │   ├── audit/            # audit log writer + query endpoints
│   │   └── common/           # shared exceptions, base entities, config
│   └── src/test/java/com/ibpa/...  # mirrors main structure
├── frontend/
│   └── src/
│       ├── features/
│       │   ├── editor/       # React Flow canvas + node types
│       │   ├── dashboard/    # ECharts analytics views
│       │   ├── auth/
│       │   └── tasks/        # task inbox / approval UI
│       ├── api/               # typed API client (generated or hand-written from openapi.yaml)
│       └── shared/
├── docs/
│   ├── openapi.yaml
│   ├── schema.sql
│   └── architecture-diagram.png
└── .github/workflows/ci.yml
```

**Package boundary rule (enforce this actively):** `workflow` must never import classes from `analytics` or `notification`. Cross-module communication happens via Spring `ApplicationEvent`s (in-process) or RabbitMQ messages (for anything that should look like it could later live in a separate service). If you catch yourself about to add a direct import across these boundaries, stop and use an event instead.

---

## 3. Standard Operating Workflow

For **every** unit of work (a module, a feature, a bugfix), follow this loop. Do not skip steps to move faster — the whole point of this project is polish, not raw feature count.

1. **Locate the spec.** Find the relevant section in `PRD.md`. If the request isn't covered by the PRD, stop and ask the user whether to update the PRD first, rather than improvising silently.
2. **Check tier ordering.** Confirm this work belongs to the current tier (§2 of PRD.md) and that prior tiers are actually done — check the Decisions Log and existing tests, don't just assume.
3. **Plan before coding.** For anything beyond a trivial change, write a short plan (files to touch, new entities/endpoints, test cases) before writing code. Share it if the change is architecturally significant.
4. **Implement.**
   - Backend: package-by-feature as shown in §2, not package-by-layer (no god `controllers/`, `services/` dumping grounds spanning unrelated features).
   - Frontend: colocate a feature's components, hooks, and API calls under `features/<name>/`.
   - Follow existing patterns in the codebase over introducing new ones. If an existing pattern is wrong, raise it rather than silently forking a second style.
5. **Write tests as you go, not after.**
   - New backend service method → JUnit test same session.
   - New endpoint that touches the DB or queue → at least one Testcontainers integration test.
   - New non-trivial frontend component → Vitest/RTL test for its core interaction.
6. **Update docs in the same commit as the code.**
   - New/changed endpoint → update `docs/openapi.yaml` (or regenerate via springdoc and re-export).
   - New architectural decision or trade-off → append to `PRD.md` §12 Decisions Log with a one-line rationale.
7. **Self-check before declaring done:**
   - Does it match the PRD spec, not a superset of it?
   - Are tests passing locally?
   - Did you touch any file outside the module boundary rule in §2?
   - Would this survive being shown in a 3-minute demo without an apology?

---

## 4. Coding Conventions

### Backend (Spring Boot / Java)
- Java 17, constructor injection via Lombok `@RequiredArgsConstructor` — no field injection.
- Controllers are thin: validate input, delegate to a service, map response. No business logic in controllers.
- Use `@Transactional` at the service method level for anything mutating more than one row/aggregate.
- Custom exceptions extend a common `ApiException` hierarchy in `common/`; a single `@ControllerAdvice` maps them to HTTP responses — don't scatter try/catch-to-HTTP-status logic across controllers.
- All entities use UUID primary keys (see `docs/schema.sql`).
- Never log secrets (API keys, JWTs, password hashes) — check log statements before committing.

### Frontend (React / TypeScript)
- Functional components + hooks only. No class components.
- Server state (API data) via React Query; local UI state via `useState`/Zustand — don't mix the two responsibilities.
- Strict TypeScript (`strict: true`); no `any` without a `// TODO: type this properly` comment and a linked reason.
- API calls go through a single typed client in `src/api/`, not ad-hoc `fetch` calls scattered through components.

### General
- Commit messages: `<module>: <what changed>` (e.g. `workflow: add SLA deadline field to task entity`).
- No commented-out dead code left in commits.
- If you must cut a corner due to time, add a `// TODO(scope):` comment and log it in PRD.md §12 rather than leaving it silent.

---

## 5. AI Integration Guidelines (the `ai` module)

This module is the project's centerpiece — treat it with extra care:

- Always request structured/JSON-mode output from the LLM provider; never parse free-form prose with regex.
- Validate every LLM response against the `WorkflowDefinition` JSON schema before returning it to the frontend. Invalid output gets **one** automatic retry with the validation error appended to the prompt (see `PRD.md` §7.2), then a clean 422 — never silently return malformed data.
- Keep the system prompt in one place (`ai/prompt/WorkflowPrompts.java` or similar), not duplicated across call sites.
- Log AI latency and failure rate as Prometheus metrics (`PRD.md` §8) — this module is the most likely to have flaky external dependency behavior, and that should be visible on the dashboard, not silent.
- Never send end-user PII beyond what's necessary for generation (the process description itself) to the LLM provider.

---

## 6. Testing Expectations

Run before considering any phase "done":

```bash
# Backend
cd backend && ./mvnw test

# Backend integration tests (requires Docker for Testcontainers)
cd backend && ./mvnw verify -P integration-tests

# Frontend
cd frontend && npm run test

# Frontend type check
cd frontend && npm run type-check
```

Target ≥70% line coverage on `workflow` and `ai` packages specifically (per PRD §8) — this is more important than overall repo coverage percentage.

---

## 7. What NOT To Do

Claude Code should actively resist these, even if they seem like natural improvements:

- ❌ Splitting the monolith into separate deployable services "for scalability." Not in scope — see PRD §4.2.
- ❌ Introducing Kafka. RabbitMQ is the documented decision — see PRD §4.3.
- ❌ Starting Tier 2/3 modules before Tier 1 is fully tested and demoable.
- ❌ Building generic low-code form/page builders — this project is workflow logic only.
- ❌ Adding new third-party services/SDKs not listed in the PRD tech stack without flagging it to the user first.
- ❌ Silently expanding an endpoint's scope beyond what `docs/openapi.yaml` documents — update the doc explicitly instead.
- ❌ Skipping tests "to move faster" — this project is judged on depth and polish, not velocity.

---

## 8. Session Startup Checklist

At the start of every work session, Claude Code should:

1. Read `PRD.md` §2 (tiers) and §12 (decisions log) for current state.
2. Run the test suite to confirm the repo is in a known-good state before making changes.
3. Check for any `// TODO(scope):` markers introduced in the last session that need resolving or logging.
4. Confirm with the user which tier/module is being worked on if it isn't obvious from the request.

---

## 9. End-of-Session Checklist

Before ending a work session:

1. All new code has corresponding tests, and the full suite passes.
2. `docs/openapi.yaml` reflects any API changes made.
3. `PRD.md` §12 Decisions Log updated if any trade-off or scope decision was made.
4. Summarize what was completed against the PRD milestone table (§10) so progress is easy to track across sessions.
