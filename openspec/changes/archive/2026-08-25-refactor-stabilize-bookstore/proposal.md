## Why

Milestone 1 documented a tech-debt register (`docs/TECHNICAL.md`, TD-001..TD-015) showing the legacy
Bookstore API violates company guidelines and contains defects that break core operations: updates
do not persist (TD-004), by-ID lookups never match (TD-003), Java 11 is prohibited (TD-001), and
there is effectively no test coverage (TD-014). Milestone 2 must stabilize the solution and enforce
the company code policies before any new feature work.

## What Changes

- Fix critical defects: update `$set` including immutable `_id` (TD-004), string ID comparison with
  `==` (TD-003), NPE on unknown category at create (TD-006), unknown category returning all books
  (TD-005).
- True partial updates: `UpdateBookDTO` uses wrapper types; only supplied `quantity`/`active` are
  applied; a payload with neither field returns 400; `inactiveDate` only touched when `active=false`
  is explicitly set.
- Externalize MongoDB connection: `mongo.uri` system property, then `MONGO_URI` env var, then a
  safe default (TD-009); share one `MongoClient` across operations (TD-002).
- Enforce HTTP semantics: 400 for invalid payloads (missing title / missing id), 200 for updates,
  404 for missing resources, 404 for `/books/single` misses (TD-012, TD-013).
- Company error policy (TD-008): RFC 7807 problem-details error body (`type`/`title`/`status`/
  `detail`/`instance` trace id) as `application/problem+json`, produced by a global
  `ExceptionMapper` so unexpected failures (e.g. MongoDB outages) also return structured errors —
  no stack traces reach clients.
- Company documentation policy (TD-007): serve the OpenAPI spec at `GET /api/openapi.yaml` and a
  Swagger UI at `GET /api/swagger-ui`.
- Company observability policy: per-request trace id (`X-Trace-Id` header) with single-line JSON
  access logging.
- Rename `UpdateBookDTO.Id` → `id` (TD-007); graceful Grizzly shutdown (TD-011); push filters into
  MongoDB queries instead of loading the full collection (TD-010).
- Upgrade Java 11 → 21 (pom + Dockerfile) per `COMPANY_GUIDELINES.md` (TD-001).
- Grow the JUnit 5 suite to ≥70% line coverage (TD-014) with a JaCoCo gate, plus an opt-in
  Testcontainers integration test suite (`BOOKSTORE_IT=1`).

## Capabilities

### New Capabilities
- `book-inventory` — book catalog operations (list/get/create/update) with contract, error
  behavior, documentation endpoints and observability rules.

### Modified Capabilities
- None (no main specs exist yet; this change seeds the first capability spec).

## Impact

- Files: `pom.xml`, `Dockerfile`, `docker-compose.yml`, `BookstoreApp.java`, `BookController.java`,
  `BookService.java`, `UpdateBookDTO.java`, new `ErrorResponse.java`, `GenericExceptionMapper.java`,
  `TraceIdFilter.java`, `OpenApiController.java`, `resources/openapi.yaml`, tests under
  `src/test/java/com/bookstore/**`, docs (`openapi.yaml`, `FUNCTIONAL.md`, `TECHNICAL.md`,
  `README.MD`, `CHANGELOG-milestone-2.md`).
- Compatibility: error status codes change (404→400 on invalid input; 201→200 on update) and the
  error body/media type become RFC 7807; update payload semantics become genuinely partial; payload
  field `Id` renamed to `id`. No endpoint paths change.
- Coverage enforced via JaCoCo gate ≥70%.
