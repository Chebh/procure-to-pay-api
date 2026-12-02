# Runtime Validation Report

**Generated**: 2026-12-01
**Target**: `C:\Users\User\Desktop\procure-to-pay-api`

## Summary

| Step | Status | Exit Code | Details |
|---|---|---:|---|
| Startup | PASS | 0 | Current source started on port 8080 and connected to PostgreSQL. |
| Integration tests | PASS | 0 | 4 test files, 12 tests; all passed with JDK 25 and the normal fork. |
| HTTP E2E | PARTIAL | 0 | Swagger UI and OpenAPI respond; auth, admin, and purchasing routes appear in OpenAPI. An unauthenticated protected request returned 401. |

**Overall**: PARTIAL — integration tests and PostgreSQL startup pass; authenticated HTTP workflows have not been retested against the running server.

## Environment and test stack

- Docker: unavailable; `docker info` reported that the daemon was not responding.
- Node.js: available (`v24.15.0`).
- Application type: JSON REST API; browser-based Playwright testing is not applicable.
- Infrastructure tier: H2 in-memory database fallback for integration tests. PostgreSQL-specific behavior is validated separately against the local database.
- PostgreSQL: Flyway applied V2–V5 successfully; schema history is at V5, `app_users` and `invoices` exist, and the PostgreSQL audit immutability trigger rejects both updates and deletes in a rolled-back verification transaction.
- Previous Java debug session: stopped at the user's request to run the current version.
- The previous JAR dated 2026-11-28 did not include the new endpoints; the current source has since been started on port 8080.

## Test evidence

Command:

```powershell
$env:JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd test -q
```

Result: exit code 0; 12 passed, 0 failed, 0 errors, 0 skipped.

Covered journeys include requester requisition submission and manager decisions,
optimistic-lock conflicts, bootstrap/admin account management and authorization,
buyer/finance purchasing flow, persisted invoice mismatch results, and audit reads.

## Issues and gaps

- A previous test invocation forked the system Java 17 runtime, which cannot load
  Java 21 test classes. With `JAVA_HOME` and `PATH` set to JDK 25, all tests passed
  using the standard fork.
- The Java launch tool reported that the session started, but the session ended
  shortly afterward. Port probes returned curl exit code 7; launch console output
  was unavailable in the unattended session. A later Maven launch succeeded.
- The ignored local `.env` still used old Spring property names, while current
  application configuration expects `DATABASE_USERNAME`, `DATABASE_PASSWORD`,
  and `APP_JWT_SECRET`. This mismatch is a likely explanation for launch/auth
  failures; the keys were updated locally without printing secret values.
- A subsequent Maven startup was observed compiling but its session was lost
  before a startup result could be collected. A later launch succeeded and its
  OpenAPI document included the new routes.
- Before stopping it, the old JAR did not expose `/api/auth/register` or
  `/api/v1/admin/users`; the registration probe returned 401 and created no
  account.
