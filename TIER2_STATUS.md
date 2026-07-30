# Tier 2 Implementation Status Report

**Date:** July 7, 2026  
**Overall Status:** 🟡 Partially Complete (~70%)

---

## Executive Summary

Tier 2 backend modules are **functionally implemented** but lack tests and polish. Frontend has partial support. Core functionality works but needs validation, testing, and UI completion before declaring Tier 2 "done."

---

## Module-by-Module Status

### 1. SLA Monitoring ✅ (Backend Complete, Needs Tests)

**Backend Implementation:**
- ✅ `WorkflowTask.slaDeadline` field exists (Instant)
- ✅ `WorkflowTask.slaBreached` boolean flag
- ✅ `WorkflowNode.slaMinutes` field for configuration
- ✅ `WorkflowEngineService.createTask()` sets deadline: `Instant.now().plusSeconds(slaMinutes * 60L)`
- ✅ `SlaCheckScheduler` runs every 60 seconds via `@Scheduled(fixedRate = 60_000)`
- ✅ Finds overdue tasks: `taskRepository.findPendingPastDeadline(Instant.now())`
- ✅ Marks breached and publishes `SlaBreachEvent`
- ✅ Sends message to RabbitMQ (`SLA_BREACH_EXCHANGE`)

**Frontend Implementation:**
- ✅ `NodePropertiesPanel` has SLA minutes input field
- ✅ Editor types include `slaMinutes?: number`
- ✅ UI allows setting deadline per node

**What's Missing:**
- ❌ No tests for `SlaCheckScheduler`
- ❌ No integration test for end-to-end SLA breach flow
- ❌ No UI indicator showing tasks are breached (dashboard shows count but no task list highlighting)
- ⚠️ Scheduler is not idempotent check (could mark same task multiple times if it crashes mid-batch)

**Files:**
- `backend/src/main/java/com/ibpa/notification/scheduler/SlaCheckScheduler.java`
- `backend/src/main/java/com/ibpa/workflow/entity/WorkflowTask.java` (lines 42-46)
- `backend/src/main/java/com/ibpa/workflow/service/WorkflowEngineService.java` (lines 113-125)
- `frontend/src/features/editor/NodePropertiesPanel.tsx`

---

### 2. Notification Engine 🟡 (Backend Partial, Frontend Missing)

**Backend Implementation:**
- ✅ `EmailService` with `@Async` sending via `JavaMailSender`
- ✅ `NotificationListener` listens for:
  - `SlaBreachEvent` → sends email to assigned user
  - `WorkflowAdvancedEvent` → sends "New Task Assigned" email
- ✅ Spring Mail configured in `application.yml` (lines 43-53)
- ✅ RabbitMQ integration for async notification queue
- ✅ Graceful null handling (skips email if no recipient)

**Frontend Implementation:**
- ❌ No notification inbox UI
- ❌ No notification bell icon
- ❌ No way to view in-app notifications
- ⚠️ Users only get emails (no in-app alerts)

**Database:**
- ✅ `notifications` table exists in schema.sql (lines 113-130)
- ❌ Table is not being used (no code inserts to it)

**What's Missing:**
- ❌ No tests for `EmailService` or `NotificationListener`
- ❌ No webhook support (only email, but PRD says "email and optionally webhook")
- ❌ Email SMTP config requires env vars (`MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD`) — not in `.env.example`
- ❌ No persistent notification storage (emails sent but not logged to `notifications` table)
- ❌ Frontend notification viewer component
- ❌ No WebSocket/SSE for real-time notification updates

**Files:**
- `backend/src/main/java/com/ibpa/notification/service/EmailService.java`
- `backend/src/main/java/com/ibpa/notification/listener/NotificationListener.java`
- `backend/src/main/java/com/ibpa/notification/event/SlaBreachEvent.java`

---

### 3. Audit Logs ✅ (Backend Complete, Frontend Basic, Needs Tests)

**Backend Implementation:**
- ✅ `AuditLog` entity with all fields (actor, action, entityType, entityId, metadata, timestamp)
- ✅ `AuditService.log()` method for creating audit entries
- ✅ `AuditService.getEntityAuditTrail()` for querying by entity
- ✅ `WorkflowAuditListener` listens for `WorkflowAdvancedEvent` and logs automatically
- ✅ `AuditController` with GET `/api/audit/{entityType}/{entityId}` endpoint
- ✅ Role protection: `@PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")`

**Frontend Implementation:**
- ✅ `AuditTrailViewer` component displays audit logs
- ✅ Integrated into `WorkflowInstancePage`
- ✅ Shows action, timestamp, metadata in styled cards
- ✅ API client in `api/audit.ts`

**What's Missing:**
- ❌ No tests for `AuditService` or `AuditController`
- ⚠️ `WorkflowAuditListener` logs `actorId: null` (has ponytail comment: "actor tracking added when auth context wired")
- ❌ No audit log for other critical actions:
  - User login/logout
  - Workflow definition created/published
  - Task approval/rejection
  - Only workflow advancement is logged
- ❌ No IP address or user agent capture (schema has fields but not used)
- ❌ No audit search/filter UI (can only view one entity's trail)

**Files:**
- `backend/src/main/java/com/ibpa/audit/service/AuditService.java`
- `backend/src/main/java/com/ibpa/audit/listener/WorkflowAuditListener.java`
- `backend/src/main/java/com/ibpa/audit/controller/AuditController.java`
- `frontend/src/features/audit/AuditTrailViewer.tsx`

---

## Configuration Status

### Backend (`application.yml`)
- ✅ Spring Mail configured (lines 43-53)
- ✅ RabbitMQ configured (lines 37-41)
- ✅ Redis configured (lines 31-35)
- ✅ Prometheus metrics enabled (lines 75-83)
- ⚠️ Mail credentials are env vars but not in `.env.example`

### Frontend
- ✅ Audit API client exists
- ❌ No notification API client
- ❌ No routes for notification inbox

---

## Test Coverage

**Current Tests:** 5 files, 11 tests passing
- ✅ `AuthServiceTest`
- ✅ `AuthControllerTest`
- ✅ `WorkflowEngineServiceTest`
- ✅ `WorkflowGenerationServiceTest`
- ✅ `HealthControllerTest`

**Missing Tests (Tier 2):**
- ❌ `AuditServiceTest`
- ❌ `AuditControllerTest`
- ❌ `EmailServiceTest`
- ❌ `NotificationListenerTest`
- ❌ `SlaCheckSchedulerTest`
- ❌ Integration test: SLA breach → email sent
- ❌ Integration test: workflow advanced → audit log created

**Test directories exist but are empty:**
- `backend/src/test/java/com/ibpa/audit/service/` (exists, no files)
- `backend/src/test/java/com/ibpa/notification/scheduler/` (exists, no files)

---

## Database Schema Status

✅ **All Tier 2 tables exist in `docs/schema.sql`:**
- `audit_logs` (lines 95-110)
- `notifications` (lines 113-130)
- `workflow_tasks.sla_deadline` and `sla_breached` columns (lines 79-80)
- `workflow_analytics` (lines 132-146)

⚠️ **`notifications` table is defined but not used by code**

---

## What Needs to Happen to Declare Tier 2 "Complete"

### High Priority (Blocks "Done" Status)
1. **Write tests for all Tier 2 modules**
   - `SlaCheckSchedulerTest` (mock time, verify breach detection)
   - `AuditServiceTest` (log creation, retrieval)
   - `EmailServiceTest` (mock JavaMailSender)
   - Integration test: full SLA breach flow

2. **Fix actor tracking in audit logs**
   - Extract current user from Spring Security context
   - Remove ponytail comment, actually implement it

3. **Add email config to `.env.example`**
   ```
   MAIL_HOST=smtp.gmail.com
   MAIL_PORT=587
   MAIL_USERNAME=
   MAIL_PASSWORD=
   ```

4. **Build frontend notification inbox**
   - Notification bell icon in header
   - Dropdown/page showing recent notifications
   - Mark as read functionality

5. **Use `notifications` table**
   - `NotificationListener` should INSERT to database, not just send email
   - Add `NotificationController` with GET /api/notifications/me

### Medium Priority (Polish)
6. Expand audit logging to cover:
   - Workflow definition created/published
   - Task approval/rejection
   - User login events

7. Add webhook support to notification engine (PRD says "optionally")

8. Make SLA scheduler idempotent (check `slaBreached` before marking)

9. Add task list highlighting for breached tasks in UI

### Low Priority (Stretch)
10. Capture IP address and user agent in audit logs
11. Add audit log search/filter UI
12. WebSocket notifications for real-time updates

---

## Definition of "Done" for Tier 2

Per `CLAUDE.md` §3 and `PRD.md` §10:

- [ ] Feature works end-to-end through the UI
- [ ] Has tests with ≥70% coverage on Tier 2 packages
- [ ] Is demoable without apologies
- [ ] API docs updated (OpenAPI/Swagger)
- [ ] PRD Decisions Log updated

**Current Status:**
- ✅ Backend works end-to-end (SLA + email + audit)
- 🟡 Frontend partial (audit yes, notifications no)
- ❌ No tests for Tier 2 modules
- 🟡 Demoable with caveats (need SMTP config, no notification UI)
- ✅ API docs auto-generated (springdoc)
- ❌ PRD not updated

---

## Recommended Next Steps

### Option A: Finish Tier 2 Properly (2-3 sessions)
1. Write all Tier 2 tests (1 session)
2. Build notification inbox UI (1 session)
3. Fix actor tracking, add email config, polish (1 session)
4. Update PRD Decisions Log
5. Demo Tier 2 end-to-end

### Option B: Move to Tier 3 (Accept Tech Debt)
- Document what's incomplete in PRD §12
- Add `// TODO(tier2):` comments in code
- Accept that Tier 2 is "functional but not polished"
- Revisit during Phase 4 cleanup

---

## Files Modified/Created (Tier 2)

**Backend (12 files):**
- `com.ibpa.audit.entity.AuditLog`
- `com.ibpa.audit.repository.AuditLogRepository`
- `com.ibpa.audit.service.AuditService`
- `com.ibpa.audit.controller.AuditController`
- `com.ibpa.audit.listener.WorkflowAuditListener`
- `com.ibpa.notification.service.EmailService`
- `com.ibpa.notification.listener.NotificationListener`
- `com.ibpa.notification.scheduler.SlaCheckScheduler`
- `com.ibpa.notification.event.SlaBreachEvent`
- `com.ibpa.workflow.entity.WorkflowTask` (added slaDeadline fields)
- `com.ibpa.workflow.model.WorkflowNode` (added slaMinutes)
- `com.ibpa.workflow.service.WorkflowEngineService` (SLA deadline logic)

**Frontend (2 files):**
- `features/audit/AuditTrailViewer.tsx`
- `features/editor/NodePropertiesPanel.tsx` (SLA input)

**Configuration:**
- `application.yml` (spring.mail section)
- `docs/schema.sql` (Tier 2 tables)

---

## Summary Table

| Module | Backend | Frontend | Tests | Status |
|--------|---------|----------|-------|--------|
| SLA Monitoring | ✅ 90% | ✅ 80% | ❌ 0% | 🟡 Functional, untested |
| Notification Engine | 🟡 60% | ❌ 0% | ❌ 0% | 🟡 Email works, no UI |
| Audit Logs | ✅ 85% | ✅ 70% | ❌ 0% | 🟡 Works, needs tests + actor |

**Overall Tier 2 Completion:** ~70%

---

## Test Run Output

```
Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: 13.770 s
```

All existing tests pass, but none cover Tier 2 functionality.

---

**Recommendation:** Do not start Tier 3 until Tier 2 tests are written and notification UI is built. Per CLAUDE.md: "Tier 2 must be stable before any Tier 3 work begins."
