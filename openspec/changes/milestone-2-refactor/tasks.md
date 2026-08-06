## 1. Build and CI Foundations

- [x] 1.1 Update `pom.xml` to target Java 21, refresh dependency versions, and add JaCoCo + Testcontainers dependencies.
- [x] 1.2 Configure JaCoCo to fail the build when line coverage falls below 70% (jacoco:check) and ensure `mvn verify` publishes the report.
- [ ] 1.3 Adjust CI/pipeline scripts to run `mvn verify` under Java 21 and to expose coverage artifacts.

## 2. Infrastructure & Configuration

- [x] 2.1 Add `BookstoreConfig` to centralize Mongo URI, database, and collection settings (env var overrides, defaults).
- [x] 2.2 Implement `MongoClientProvider` that returns a singleton `MongoClient` and closes it during shutdown (`Runtime#addShutdownHook`).

## 3. Service & Controller Fixes

- [x] 3.1 Inject the shared Mongo provider into `BookService` and switch `listBooks`, `getBook`, and `upsertBook` to reuse the shared client.
- [x] 3.2 Refactor the update branch to omit `_id` from `$set`, preserve provided `inactiveDate`, set it to now when missing, and return 404 when the book is absent.
- [x] 3.3 Adjust `getBook` to use `Objects.equals` for `id` comparisons (trimmed) and to prioritize `id` when both `id` and `name` query params exist.
- [x] 3.4 Make `validateCategory` null-safe, returning a 400 ProblemDetails listing valid categories for invalid names.
- [x] 3.5 Keep the `author` query param as a 501 Not Implemented response with ProblemDetails (Milestone 3 will implement the filter).

## 4. Observability & Errors

- [x] 4.1 Add a JAX-RS exception mapper that returns RFC 7807 `ProblemDetails` for validation, not-found, and unexpected errors.
- [x] 4.2 Introduce JSON-structured logging (Logback configuration) that writes trace IDs for every request via MDC.

## 5. Tests and Coverage

- [x] 5.1 Add unit tests for `BookService` covering list filtering, upsert create/update branches, `getBook` paths, and invalid category handling.
- [x] 5.2 Write integration tests (Testcontainers + embedded Grizzly/Jersey) for create, list, get (id/name), and discontinue flows including inactiveDate preservation.
- [ ] 5.3 Run JaCoCo coverage, identify gaps, and add targeted tests so `jacoco:check` passes at ≥70% line coverage.

## 6. Documentation & Release

- [x] 6.1 Publish `openapi.yaml` covering all current endpoints, payloads, error responses, and coverage requirements.
- [x] 6.2 Update `README.md` (Java 21 instructions, testing commands, OpenAPI docs) and Dockerfile base image.
- [ ] 6.3 Verify staging deploy via `docker-compose up`, run smoke tests, and monitor logs for Mongo client reuse traces.
