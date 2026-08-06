## Why

The legacy Bookstore service still runs on Java 11, opens a fresh `MongoClient` for every request, and has correctness gaps that violate `COMPANY_GUIDELINES.md` (discontinue updates touching `_id`, broken `id` lookups, missing structured errors/logs, zero automated tests). This change modernizes the service so it builds under Java 21, centralizes infrastructure, and fixes those behavior gaps.

## What Changes

- Upgrade the Maven build, Dockerfile, and README to target Java 21 and document the new baseline.
- Introduce a shared configuration/provider that exposes a single `MongoClient`, reusing the connection for all `BookService` operations and closing it on shutdown.
- Refactor `BookService` so discontinue updates never try to set `_id`, preserve client-specified `inactiveDate`, and keep `MongoClient` reuse, plus fix `getBook` ID comparisons to use `Objects.equals`.
- Add RFC 7807 `ProblemDetails` error responses and JSON logs with trace IDs, and document the behavior in an OpenAPI spec.
- Implement unit and integration tests (JaCoCo + Testcontainers) and enforce >=70% line coverage via CI.

## Capabilities

### New Capabilities
- `infrastructure/refactor-legacy-code`: Defines the requirements for centralizing Mongo connectivity, fixing the discontinue and ID lookup bugs, aligning error/logging practices, and raising test/CI coverage while preserving existing behavior.

### Modified Capabilities
- _None – the controlling behaviors are captured by the new capability._

## Impact

- Core Bookstore service code (`BookController`, `BookService`, `BookstoreApp`).
- MongoDB infrastructure and configuration (URI, lifecycle, tests).
- Maven/Java/Docker build toolchain and CI (Java 21 upgrade, JaCoCo coverage enforcement).
- API surface and documentation (OpenAPI, error responses).
