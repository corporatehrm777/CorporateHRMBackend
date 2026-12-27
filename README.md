# HRMS Backend (`backend/`)

Java 21 + Spring Boot 4.2.1 REST API organised as **Package-by-Feature modules with a layered structure inside each feature** (a modular monolith). Each direct sub-package of `com.hrm.api` is one feature module; `shared` is the kernel every module may use. HTTP evolution, errors, paging and contract-generation rules are documented in [`docs/API_CONVENTIONS.md`](../docs/API_CONVENTIONS.md).

## Package layout

```text
src/main/java/com/hrm/api/
├── HrmApplication.java
├── shared/                  # kernel: no dependency on any feature
│   ├── audit/               # AuditLog, AuditService (append-only trail)
│   ├── config/              # HrmProperties (typed, validated settings), OpenAPI, async + ShedLock scheduling
│   ├── domain/              # BaseEntity (UUID + optimistic lock), AuditableEntity, TenantScopedEntity, Result, DomainError
│   ├── notification/        # EmailNotificationSender port + LOG and SMTP adapters, email templates
│   ├── persistence/         # JPA auditing, transaction ordering, IdCount projection, ConcurrencyRetry
│   ├── security/            # SecurityConfig, JWT, @RequiresPermission, CredentialProtector, OutboundUrlPolicy (SSRF)
│   ├── storage/             # DocumentStorage port + local file-system adapter, UploadPolicy
│   ├── tenancy/             # TenantContext, Hibernate tenant filter aspect, TenantScopeRunner
│   ├── time/                # Clock, TenantClock (tenant time zone), TenantTimeZoneProvider port
│   └── web/                 # GlobalExceptionHandler (RFC 7807), ProblemDetails, PagedResult, Paging, filters
├── <feature>/               # one of the 24 feature modules listed below
│   ├── controller/          # versioned HTTP entry points
│   ├── service/             # use cases + the module's public API (e.g. EmployeeDirectory, LeaveQueryService)
│   ├── repository/          # Spring Data repositories (private to the module)
│   ├── domain/              # JPA entities, enums, domain rules
│   ├── dto/                 # request/response records (Bean Validation on requests)
│   ├── event/               # domain events published to other modules (when the module has any)
│   └── integration/         # outbound adapters (biometrics vendor APIs)
```

The modules are `accesscontrol`, `analytics`, `assets`, `assistant`, `attendance`, `auth`, `biometrics`, `communications`, `employees`, `expenses`, `helpdesk`, `holidays`, `leave`, `metadata`, `onboarding`, `organization`, `payroll`, `performance`, `platform`, `recruitment`, `shifts`, `tenants`, `training` and `workforce`.

Automated-test fixtures live under `src/test`; no demo users, tenants or passwords are compiled into the application jar.

### Rules (enforced by `ArchitectureTest`, ArchUnit)

- The module graph is acyclic; `shared` depends on no feature.
- A module's `repository` package is used only by that module (cross-module reads go through its `service` API).
- Controllers are entry points only and never touch repositories; repositories never depend on services/controllers.
- `domain` does not depend on `service`, `controller`, `repository`, `dto` or Spring Web.
- Constructor injection only; no `System.out`, no generic exceptions, no `java.util.logging`.

Cross-module collaboration uses three mechanisms:

| Mechanism | Example |
|---|---|
| Module API service | `EmployeeDirectory`, `OrganizationDirectory`, `UserAccountService`, `LeaveQueryService`, `AttendanceQueryService` |
| Domain event | `LeaveApprovedEvent` / `LeaveCancelledEvent` -> attendance; `TenantCreatedEvent` -> organization; `PunchesIngestedEvent` -> async recalculation |
| Port (SPI) owned by the lower module | `TenantUsageProvider`, `WorkforcePort`, `TenantTimeZoneProvider` implemented by higher modules |

## Profiles and configuration

| Profile | Purpose | Database |
|---|---|---|
| `dev` (selected by `mvn spring-boot:run`) | local development, Swagger UI, environment-bootstrap admin | H2 file `./App_Data/hrm_dev_v3` (case-insensitive) |
| `test` | automated tests (`@ActiveProfiles("test")`) | H2 in memory |
| `postgresql` (default) | production (PND-014: Hostinger VM, see `deploy/hostinger-vm/`) | PostgreSQL (private `hrm` schema) |
| `sqlserver` | retained, not a deployment target | Microsoft SQL Server |

`postgresql` is the default profile (`spring.profiles.default`), so a packaged jar started without
`SPRING_PROFILES_ACTIVE` connects to PostgreSQL; it never falls back to the dev profile's local settings
or test fixtures.

Production requires these environment variables (startup fails fast if a required value is missing or a secret is shorter than 32 characters). Start from `backend/.env.example`, but load real secrets through the deployment platform rather than committing an env file:

| Variable | Meaning |
|---|---|
| `HRM_JWT_SIGNING_KEY` | HMAC key for access tokens (>= 32 chars, random) |
| `HRM_CREDENTIAL_SECRET` | AES-256-GCM key material for stored integration secrets (>= 32 chars) |
| `HRM_DB_URL`, `HRM_DB_USERNAME`, `HRM_DB_PASSWORD` | PostgreSQL: `jdbc:postgresql://127.0.0.1:5432/hrm` on the VM; managed PostgreSQL with `sslmode=require` |
| `HRM_CORS_ALLOWED_ORIGINS` | comma-separated web origins |
| `HRM_APP_BASE_URL` | externally visible HTTPS frontend origin used in notifications |
| `HRM_BIND_ADDRESS` | defaults to `127.0.0.1`; set `0.0.0.0` only inside a container whose port is not published beyond the host |
| `HRM_DOCUMENTS_ROOT` | document storage directory |

Optional environment variables:

| Variable | Meaning |
|---|---|
| `HRM_BOOTSTRAP_ADMIN_EMAIL`, `HRM_BOOTSTRAP_ADMIN_PASSWORD`, `HRM_BOOTSTRAP_ADMIN_NAME` | first Super Admin, created once at startup (must change the password at first sign-in) |
| `HRM_EMAIL_PROVIDER` | `LOG` (default: emails are logged) or `SMTP` |
| `HRM_SMTP_HOST`, `HRM_SMTP_PORT` (587), `HRM_SMTP_USERNAME`, `HRM_SMTP_PASSWORD`, `HRM_SMTP_AUTH`, `HRM_SMTP_STARTTLS` | SMTP relay (SES, SendGrid, Microsoft 365, ...); STARTTLS is required; startup fails if `SMTP` is chosen without a host |
| `HRM_EMAIL_FROM`, `HRM_EMAIL_FROM_NAME`, `HRM_EMAIL_REPLY_TO` | sender identity |
| `HRM_DEFAULT_TIME_ZONE`, `HRM_DEFAULT_COUNTRY` | seed values for platform settings |
| `HRM_DB_POOL_SIZE`, `HRM_DB_MIN_IDLE` | PostgreSQL/Supabase connection pool bounds (defaults 10 / 2) |
| `HRM_DB_CONNECTION_TIMEOUT_MS`, `HRM_DB_VALIDATION_TIMEOUT_MS`, `HRM_DB_STATEMENT_TIMEOUT_MS` | PostgreSQL connection and query-abuse timeouts |
| `HRM_DB_BASELINE_ON_MIGRATE`, `HRM_DB_BASELINE_VERSION` | use `true` / `10` only for the first start after manually running the consolidated SQL Editor schema |
| `HRM_METRICS_MAX_URI_TAGS` | bounded HTTP route metric cardinality (default 300) |

### Business configuration (no hardcoded business values)

| Where | What | Who changes it |
|---|---|---|
| `platform_settings` table (seeded from `hrm.security` / `hrm.provisioning`) | default time zone and country, password policy, lockout | Super Admin: `GET/PUT /api/v1/platform/settings` |
| `hrm.provisioning.*` | defaults copied into a **new** tenant: states, weekly off, company settings, default attendance policy, default shift, leave types and policies | operators (config); each tenant then edits its own copies |
| Tenant tables | company settings, shifts, policies, rotations, weekly offs, leave types/policies, holiday calendars, notification channels | Company Admin / HR through the API |
| `hrm.limits.*`, `hrm.dashboard.*`, `hrm.biometrics.*`, `hrm.leave.*` | technical limits (max ranges, default query ranges, retry attempts, sync tick, accrual cron) | operators (config) |
| `GET /api/v1/metadata/enums`, `GET /api/v1/reports/catalog` | every enum value with a label, and the report list | read-only; the UI builds its option lists from them |

Technical guardrails are also configuration-driven under `hrm.limits`: page sizes, SQL IN-list batch size, list/history caps, range limits, optimistic-lock retry count and persisted provider-error length. Cryptographic sizes remain algorithm invariants in code (AES-GCM IV/tag and random device-secret entropy).

### Public endpoint and browser security
- Anonymous backend operations are limited to login, refresh, health, dev-only API docs, and signed device push. Self-service account creation is intentionally absent: SRS v0.2 assigns account provisioning to authorized company administrators/onboarding.
- `PublicEndpointRateLimitFilter` applies configurable per-source limits to login, refresh and each device-push endpoint (`hrm.security.public-rate-limits.*`), with a bounded tracker and `429 Retry-After` responses. Production ingress/WAF must additionally enforce distributed connection and volumetric limits.
- The Next.js BFF enforces actual streamed body caps (`HRM_AUTH_BODY_MAX_BYTES`, `HRM_PROXY_BODY_MAX_BYTES`), same-origin mutation checks, a nonce-based Content Security Policy, HttpOnly/Secure/SameSite cookies and `no-store` responses.
- Locked, disabled and unknown accounts return the same login error. JWT and refresh tokens are never returned in browser JSON; the BFF receives them server-to-server and stores them in HttpOnly cookies.
- All JPA/JPQL queries use bound parameters. There is no native or concatenated user-controlled SQL; employee search escapes LIKE metacharacters and remains prefix/index friendly.

### Biometric device push (per-device credentials)

`POST /api/v1/biometrics/devices/{machineId}/punches` is open at the HTTP layer and authenticated per device:

1. An admin issues a secret with `POST /api/v1/biometrics/machines/{id}/push-secret` (32 random bytes, stored AES-256-GCM encrypted, returned once; `DELETE` revokes it, issuing again rotates it).
2. The device sends `X-HRM-Timestamp: <unix seconds>` and `X-HRM-Signature: v1=<hex HMAC-SHA256(secret, timestamp + "." + raw body)>`.
3. The API rejects requests outside `hrm.biometrics.device-signature-tolerance` (default 5 minutes), larger than `max-push-bytes`, or with a bad signature; every failure returns the same 401. Accepted batches return 202 and are de-duplicated like pulled punches.

The old `/api/v1/biometrics/ingest` endpoint (user JWT) was removed; back-office uploads use `POST /api/v1/biometrics/import`.
Providers (PND-007): `GenericRest` pull (mapping-driven: JSON pointers, timestamp format, event value map) and `WebhookPush` (push only). On the Hostinger VM, nginx forwards the push route to the API (`deploy/hostinger-vm/nginx/hrm-https.conf`); it is the only API path reachable without going through the web app.

### Background work

| Job | Trigger |
|---|---|
| Biometric pull sync | every `hrm.biometrics.sync-interval`; each connection syncs when its own interval (or the company auto-sync interval) has elapsed |
| Attendance recalculation | after punches, leave decisions, shift/policy/rotation/weekly-off/holiday changes; bounded by `hrm.limits.auto-recalculation-days`; finalized records are never changed (BR-015); optimistic-lock conflicts are retried `hrm.limits.concurrency-retry-attempts` times |
| Leave accrual and carry forward | `hrm.leave.accrual-cron` (idempotent) or `POST /api/v1/leave/accruals/run` |
| Email | after commit, async, `max-attempts` with back-off; delivery status per recipient |

Swagger UI (`/swagger`) and `/v3/api-docs` are anonymous, so they are enabled only in `dev`.
Health probes: `/actuator/health/liveness`, `/actuator/health/readiness`.

## Database

- Schema upgrades are owned by **Flyway** (`src/main/resources/db/migration/{h2,sqlserver,postgresql}`); Hibernate only validates them (`ddl-auto: validate`).
- New Supabase projects can instead run the consolidated, fail-closed `src/main/resources/db/postgresql/schema.sql` once in SQL Editor, then baseline Flyway at V10 with `HRM_DB_BASELINE_ON_MIGRATE=true`. Existing databases continue using migrations.
- The final PostgreSQL schema contains 88 application/ShedLock tables, 381 foreign keys, normalized candidate keys, four overlap constraints, tenant-leading indexes, and Supabase role revocation. See `docs/POSTGRESQL_SUPABASE.md`.
- `V1__baseline_schema.sql` is the immutable original JPA baseline; later migrations add current modules and indexes. `db/postgresql/schema.sql` is the complete fresh-install state and its test fingerprint prevents drift.
- Never edit an applied migration; add a new, higher-numbered PostgreSQL migration, keep H2/SQL Server test schemas in step where applicable, then regenerate and smoke-test the consolidated SQL Editor file.
- Every entity has a `row_version` column (optimistic locking); concurrent updates return HTTP 409.
- Text search is a prefix match on `lower(column) LIKE 'term%'`, so it is case-insensitive on every database; PostgreSQL backs it with `lower(...) varchar_pattern_ops` indexes (V10).
- The employee directory, attendance records, notifications and audit logs are filtered and paged in SQL (`Pageable`).
- Raw punches, workflow lists, unmapped-punch maintenance and histories are repository-bounded by the configured `hrm.limits.*-limit` values.
- IN-lists are chunked with `hrm.limits.in-clause-chunk-size`, validated below SQL Server's parameter limit.

## Running and testing

```bash
# Unit, integration, security-regression and architecture tests (in-memory H2)
JAVA_HOME=$(/usr/libexec/java_home -v 21) mvn test

# Local API on http://127.0.0.1:5055 (dev profile, demo data)
export HRM_JWT_SIGNING_KEY="$(openssl rand -base64 48)"
export HRM_CREDENTIAL_SECRET="$(openssl rand -base64 48)"
export HRM_BOOTSTRAP_ADMIN_EMAIL='admin@example.test'
export HRM_BOOTSTRAP_ADMIN_PASSWORD='<8+ chars with an uppercase, a lowercase, a digit and a special character>'
export HRM_BOOTSTRAP_ADMIN_NAME='Local Platform Admin'
JAVA_HOME=$(/usr/libexec/java_home -v 21) mvn spring-boot:run

# Packaged jar on PostgreSQL (default profile; requires the environment variables above)
JAVA_HOME=$(/usr/libexec/java_home -v 21) mvn package -DskipTests
java -jar target/hrm-api-1.0.0.jar
```

Health: `GET /actuator/health` (the old `/health` endpoint was removed).
