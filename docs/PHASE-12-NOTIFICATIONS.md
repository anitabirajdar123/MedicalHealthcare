# Phase 12 — Notification Module

Outbound email, SMS, WhatsApp and push messaging.

## Key decision: a transactional outbox, not inline sending

`POST /api/v1/notifications` writes a row and returns `201`. A background dispatcher delivers it later.

Sending inline would put a third-party gateway on the critical path of clinical work: a slow SMS provider would stall a discharge, and a failed send would either roll back the surrounding transaction or vanish silently. With an outbox:

- the message survives a restart, because it is a committed database row;
- delivery retries without the caller knowing;
- a gateway outage delays messages instead of failing operations.

**`201 Created` means queued, not delivered.** Delivery state is observable on the resource itself (`status`, `attempts`, `lastError`, `sentAt`).

## Key decision: Spring `@Scheduled` rather than Quartz

The master tech stack lists Quartz; this phase deliberately does not use it, because the durability Quartz provides is already supplied by the outbox table. An undelivered row survives restarts and is picked up by whichever instance polls next, and concurrent instances are separated by `SKIP LOCKED` rather than a scheduler lock. A fixed-delay drain of a database queue does not need a job store.

Quartz earns its keep when business users need cron-defined, reschedulable jobs — a natural fit for a later phase. Swapping the dispatcher onto Quartz is a contained change: `dispatchBatch()` is an ordinary method with no scheduling logic inside it.

## Key decision: multi-instance safety

`NotificationRepository.claimDue` takes a `PESSIMISTIC_WRITE` lock with Hibernate's `-2` lock-timeout hint, which becomes `SKIP LOCKED` on PostgreSQL. A second application instance skips rows the first has already claimed instead of blocking or double-sending. On engines without SKIP LOCKED the hint degrades to ordinary row locking — still correct, just less concurrent.

## Retry behaviour

| Attempt | Delay before next try |
|---:|---|
| 1 | 60s |
| 2 | 120s |
| 3 | 240s |
| 4 | 480s |
| … | doubling, capped at 1h |

After `maxAttempts` (default 5) the message is parked as `FAILED` and left for a human to inspect or requeue via `POST /{id}/retry`. A missing sender for a channel is a configuration fault, not a transient one, so it fails immediately without consuming the retry budget.

## Channels

| Channel | Status |
|---|---|
| EMAIL | **Live** — delivers through the configured SMTP server |
| SMS | **Simulated** — logs the message; no gateway credentials exist |
| WHATSAPP | **Simulated** — logs the message; no gateway credentials exist |
| PUSH | **Simulated** — logs the message; no provider configured |

The simulated channels are honest about it: each logs with a `[SIMULATED …]` prefix and has a single `dispatchToGateway` method as the integration point. Setting `app.notifications.sms-simulated=false` without implementing that method makes sends fail loudly rather than silently pretending to deliver.

Adding a channel means adding one `NotificationSender` implementation — the dispatcher indexes senders by `channel()` and needs no change.

## Templates

Templates hold `{{placeholder}}` variables so wording changes need no deployment. Five are seeded in `V12`: appointment reminders (email and SMS), lab report ready, invoice generated, and low stock alert.

A **missing variable is an error**, not a blank: sending a patient "Dear {{patientName}}" is worse than failing and having the message corrected. `GET /templates/{id}` reports the variables a template expects, so callers can discover them.

A request must supply either a template code or literal content — never both. Silently preferring one would make the sent wording unpredictable.

## Validation

- Recipient format is checked per channel at the API boundary (`@` for email, phone-shaped for SMS/WhatsApp), so a bad address fails immediately instead of after several pointless gateway retries.
- A template must target the same channel as the request.
- Inactive templates are rejected.
- Already-sent messages cannot be retried or cancelled.

## API

| Method | Path | Roles |
|---|---|---|
| POST | `/api/v1/notifications` | admin, clinical and front-desk roles |
| GET | `/api/v1/notifications`, `/{id}` | SUPER_ADMIN, HOSPITAL_ADMIN |
| POST | `/{id}/retry`, `/{id}/cancel` | SUPER_ADMIN, HOSPITAL_ADMIN |
| CRUD | `/api/v1/notifications/templates` | SUPER_ADMIN, HOSPITAL_ADMIN |

## Configuration

All settings live under `app.notifications.*` in `application.yml` and bind to `NotificationProperties`. Set `dispatch-enabled: false` to keep the dispatcher idle (used by tests and useful for maintenance windows).
