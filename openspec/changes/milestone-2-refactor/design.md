## Context

The Bookstore service is currently tied to Java 11, constructs a new `MongoClient` per request, and fails to persist discontinue updates or lookups correctly. We also lack structured log/error handling and automated tests. Proposal.md details why these issues matter.

## Goals / Non-Goals

**Goals:**
- Run the build/test lifecycle on Java 21 and document configuration in Docker/README.
- Centralize Mongo client instantiation in a provider, reuse it across all `BookService` calls, and close it with the app shutdown hook.
- Fix `PUT /api/books` so it only updates mutable fields, preserves client-provided `inactiveDate`, and raises 404 when the book is missing.
- Match `id` lookups by string equality (`Objects.equals`) and prefer `id` over `name` when both are supplied.
- Introduce ProblemDetails responses, JSON logging with trace IDs, and JaCoCo/Testcontainers coverage enforcement.

**Non-Goals:**
- Implementing author-based filtering (the endpoint should continue returning 501 Not Implemented until Milestone 3).
- Changing the external JSON payloads beyond documented fixes.
- Replacing MongoDB with a different datastore.

## Decisions

1. **Java 21 upgrade now** — we will update the Maven compiler settings, the Docker base image, and README recommendations before touching any business logic. Alternative: delay upgrade, but we need the newer LTS baseline to satisfy `COMPANY_GUIDELINES.md` and to build with modern tooling.
2. **MongoClientProvider abstraction** — wrap the configuration (URI, db, collection) in `BookstoreConfig` and expose a provider that lazily creates a single `MongoClient`. Each service class receives this provider via constructor injection, ensuring testability. Alternative options (static singleton, global variable) were rejected because they are harder to test and harder to close cleanly during shutdown.
3. **Discontinue update semantics** — the update branch reads the existing document first, builds a `$set` document containing only `quantity`, `active`, and `inactiveDate`, and never attempts to set `_id`. If `active` transitions to false, preserve any provided `inactiveDate`; otherwise set now. This matches current behavior plus the bug fix. Alternative (always override inactiveDate) would violate the requirement to preserve client-specified values.
4. **ID comparison & priority** — `getBook` should first try `Objects.equals` on the `id`, normalizing whitespace, before falling back to `name`. We will explicitly ignore `name` when `id` is present, matching the requirement that `id` takes precedence.
5. **Error/logging stack** — integrate a simple ProblemDetails mapper (JAX-RS exception mapper) to convert validation and not-found errors to RFC7807 responses. Use SLF4J + Logback (or another JSON-capable backend) with MDC trace IDs to satisfy structured logging.

## Risks / Trade-offs

- [Risk] MongoClientProvider lifetime mistakes could leak connections → Mitigation: add runtime shutdown hook and unit tests ensuring the provider closes the client once.
- [Risk] Java 21 dependency incompatibility (some libs still on 11) → Mitigation: inventory all dependencies, bump those with Java 21 releases, and fallback to alternatives if necessary.
- [Risk] JaCoCo threshold failure due to untested paths → Mitigation: include both unit and integration tests focused on BookService and controller flows; measure coverage early and fill gaps.
- [Risk] Structured logging configuration may not behave the same across environments → Mitigation: start with a minimal JSON pattern (timestamp, level, traceId, message) and keep fallback to plain console when JSON appenders fail.

## Migration Plan

1. Update `pom.xml` and Dockerfile to target Java 21, ensuring local builds succeed before touching business logic (Phase 2 tasks).
2. Implement MongoClientProvider and centralize connections (Phase 3), so the rest of the service can rely on it.
3. Refactor `BookService` and `BookController` to respect the new discontinue semantics and error handling (Phase 4), while running incremental tests.
4. Add unit and integration tests to cover the new behavior and enforce coverage (Phase 5) before merging.
5. Update README/OpenAPI/CI to reflect the new build/test baseline (Phase 6).
6. Deploy to staging via docker-compose and smoke-test the endpoints before merging (Phase 7).

## Open Questions

1. Should the logging JSON format be captured in a dedicated config file (e.g., `logback.xml`) or via programmatic configuration? We currently plan for a minimal static configuration file with MDC-enabled pattern.
2. Do we need to provide a swagger endpoint (e.g., `/openapi.json`) in Milestone 2, or is a static human-readable spec sufficient? Current plan: add `openapi.yaml` that can be served or referenced for documentation without necessarily wiring a runtime endpoint in this milestone.
