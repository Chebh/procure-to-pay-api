# procure-to-pay-api

Spring Boot REST API for requisition approval, purchase orders, goods receipts,
supplier invoices, three-way matching, payment approval, and audit history, backed
by PostgreSQL.

## Run locally

The application requires a PostgreSQL database and a JWT signing secret of at least
32 UTF-8 bytes. Configure `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`,
and `APP_JWT_SECRET` before starting it. `APP_JWT_ISSUER` defaults to
`procure-to-pay-api`. `APP_JWT_AUDIENCE` defaults to the same value.

For local development, an optional `.env` file in the project directory can
contain `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `APP_JWT_SECRET`,
and (optionally) `APP_SECURITY_BOOTSTRAP_TOKEN`. Use these exact names. The file is
gitignored; environment variables take precedence.

Flyway creates the schema on startup. The application validates that schema with
Hibernate and does not create or update production tables automatically.

## Authentication and authorization

Register requester accounts with `POST /api/auth/register` and authenticate using
`POST /api/auth/login`. Login returns a signed JWT for use as
`Authorization: Bearer <token>`. Tokens use `APP_JWT_SECRET`, the configured issuer,
and the configured audience (`APP_JWT_AUDIENCE`, default `procure-to-pay-api`).
The one-time `POST /api/auth/bootstrap` endpoint creates the first administrator
when configured with `APP_SECURITY_BOOTSTRAP_TOKEN`. Thereafter, only an
administrator can create or list accounts at `/api/v1/admin/users`.

Accepted roles are `REQUESTER`, `APPROVER`, `MANAGER`, `BUYER`, `FINANCE`, `ADMIN`,
and `AUDITOR`. Requesters manage their own draft requisitions and submit them.
Managers and approvers can view requisitions and decide submitted requests. Buyers
create, issue, and close purchase orders. Finance records receipts and invoices,
runs three-way matches, and approves matched invoices for payment. Auditors can
read purchase orders, invoices, and audit history. Swagger/OpenAPI documentation
is public; protected routes require authentication and enforce role permissions.

## API endpoints

* `POST /api/auth/register` — register a requester account.
* `POST /api/auth/login` — authenticate and receive a JWT.
* `POST /api/auth/bootstrap` — create the first administrator with the configured
  `X-Bootstrap-Token` header.
* `GET /api/v1/admin/users` and `POST /api/v1/admin/users` — administrator-only
  account listing and creation.
* `POST /api/v1/requisitions` — create a draft with one or more lines.
* `GET /api/v1/requisitions?page=0&size=20` — list visible requisitions (page size
  is capped at 100).
* `GET /api/v1/requisitions/{id}` — read a requisition subject to ownership/role.
* `PUT /api/v1/requisitions/{id}` — edit an owned draft; include the current
  `version` from the requisition response to prevent stale updates.
* `POST /api/v1/requisitions/{id}/submit` — submit a draft for approval.
* `POST /api/v1/requisitions/{id}/decision` — approve or reject a submitted
  requisition. Rejection requires a comment.
* `POST /api/v1/requisitions/{id}/approve` and
  `POST /api/v1/requisitions/{id}/reject` — explicit approval/rejection actions.
* `POST /api/v1/purchase-orders` — create a PO from an approved requisition.
* `GET /api/v1/purchase-orders/{id}` — read a PO.
* `POST /api/v1/purchase-orders/{id}/issue` — issue a draft PO.
* `POST /api/v1/purchase-orders/{id}/close` — close a fully received and invoiced PO.
* `POST /api/v1/goods-receipts` — record partial or complete received quantities.
* `POST /api/v1/invoices` — receive an invoice for an issued PO.
* `GET /api/v1/invoices/{id}` — read an invoice and its match result.
* `POST /api/v1/invoices/{id}/three-way-match` — compare invoice quantities and
  prices to received quantities and the PO.
* `POST /api/v1/invoices/{id}/approve-payment` — approve a matched invoice.
* `GET /api/v1/audit?entityType=INVOICE&entityId={uuid}` — read entity history.

Amounts are non-negative, use ISO 4217 currencies, and are stored to four decimal
places. All lines in a requisition must use the same currency. Creation, submission,
and decisions are recorded in the audit log in the same database transaction.
PostgreSQL blocks updates and deletions of audit rows through a database trigger.
Invoice matching returns `MATCHED`, `QUANTITY_MISMATCH`, `PRICE_MISMATCH`, or
`QUANTITY_AND_PRICE_MISMATCH`; payment approval is only allowed for a matched
invoice.
Concurrent changes that lose an optimistic-lock race receive HTTP 409 with a
`conflict` error.

The integration tests use an in-memory H2 database and a test-only signing key.
Run them with `.\mvnw.cmd test` on Windows using Java 21 or newer. Make sure
`JAVA_HOME` and `PATH` both point to the chosen JDK so the forked test JVM uses
the correct version. On this machine, the local VS Code **Test P2P API (JDK 25)**
task selects the installed JDK for Maven and its forked test JVM.

To run the service on this machine, choose **Terminal → Run Task → Run P2P API
(JDK 25)** in VS Code. This local task uses the Maven wrapper and shows startup
output in the terminal. Wait for `Started P2pApplication` before opening Swagger.
The `.vscode` directory is gitignored, so this task is not shared with other clones.
