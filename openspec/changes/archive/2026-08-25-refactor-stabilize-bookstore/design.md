# Design — refactor-stabilize-bookstore

## Context

Legacy single-module Jersey/Grizzly app (`com.bookstore`) with controller → service layers and
direct MongoDB access in `BookService`. No DI framework; a test constructor on `BookController`
accepts a `BookService`. Fixes must stay within this shape — introducing a repository layer or a DI
framework is out of scope for the 3-hour hackathon window.

## Goals / Non-Goals

- Goals: fix TD-001..TD-014 defects (TD-015 deferred), enforce company guidelines (Java 21, RFC 7807
  errors, served OpenAPI + Swagger UI, trace id + JSON access log, ≥70% coverage), true partial
  update semantics, keep endpoint paths unchanged.
- Non-Goals: RESTifying paths (`/books/single` stays), pagination, TD-015 (category duplication),
  the author filter (a functional gap — lands with FEAT-010 in M3), structured logging framework
  beyond the single-line JSON access log, always-on integration tests.

## Decisions

| # | Decision | Rationale | Alternatives considered |
|---|----------|-----------|-------------------------|
| D1 | `ErrorResponse` as RFC 7807 problem-details (`type`/`title`/`status`/`detail`/`instance` UUID) with static factories, served as `application/problem+json` | Company guideline §5 requires RFC 7807 with trace id | Simple `{message}` envelope (rejected: fails guideline) |
| D2 | Global `GenericExceptionMapper<Exception>` registered in `ResourceConfig`; 500 hides internals | Validation-only inline handling would leave Mongo/runtime failures raw | Per-endpoint try/catch (proven incomplete) |
| D3 | `UpdateBookDTO` uses `Integer`/`Boolean`; service `$set` only supplied fields; controller rejects payloads with neither field | Wrapper defaults (null) make omitted fields detectable; fixes silent overwrite | JSON merge-patch (bigger contract change) |
| D4 | `inactiveDate` written only on explicit `active=false`; reactivation does not clear it | Matches discontinue semantics; simplest defensible rule | Clear on reactivate (undocumented change) |
| D5 | Static shared `MongoClient` in `BookService`, resolved from `mongo.uri` property → `MONGO_URI` env → default; package-private test constructor | Driver client is thread-safe and pooled; property enables local/IT runs | Per-call creation (leak, TD-002) |
| D6 | Update flow: existence check via `find(_id)`, then `$set` **without** `_id` | Fixes TD-004 while preserving the id-in-body contract | Full document replace (data-loss risk) |
| D7 | Unknown category at create → `categoryId = 0`; unknown at list → empty result | Kills NPE (TD-006) and wrong-catalog bug (TD-005) with least contract change | 400 on unknown category (breaks clients) |
| D8 | Query filters pushed to MongoDB (`Document("categoryId", …)` / `_id` / `title`) | TD-010; also makes by-ID lookup correct | Keep in-memory filtering |
| D9 | `OpenApiController` serves classpath `openapi.yaml` (fallback: `docs/openapi.yaml`); Swagger UI is a static HTML page with CDN assets; spec also copied to `src/main/resources` | Zero extra dependencies; spec travels inside the fat JAR | swagger-ui JAX-RS artifact / resource-copy plugin |
| D10 | `TraceIdFilter` (request+response filter): UUID per request, `X-Trace-Id` echo, one JUL `INFO` JSON line per request | Guideline §6 with JDK-only pieces | Logback/Logstash encoder (new dependency) |
| D11 | Java 21 via `maven.compiler.release=21`, surefire 3.2.5, Docker `temurin-21` | Company guideline | Java 17 (allowed, not preferred) |
| D12 | Coverage: unit tests with Mockito-mocked Mongo types; IT `BookstoreIT` with Testcontainers, opt-in via `BOOKSTORE_IT=1` (surefire `api.version=1.44` pin for modern Docker) | Guideline §7 without slowing the fast gate | Testcontainers always-on (needs Docker everywhere) |

## Risks / Trade-offs

- Status-code changes (404→400 invalid input, 201→200 update) and the RFC 7807 error body may
  surprise existing clients — accepted; documented as breaking in the changelog and OpenAPI.
- `resources/openapi.yaml` duplicates `docs/openapi.yaml`; sync noted in TECHNICAL.md (accepted at
  hackathon scale).
- `UpdateBookDTO.Id` rename is a wire-format change (`Id`→`id`) — accepted (guideline violation).

## Migration Plan

Single PR on `refactor/milestone-2`. Deploy note: set `MONGO_URI` env (compose aligned); clients of
the update endpoint must send `id` (lowercase), expect 200/400/404 and partial semantics.

## Open Questions

None blocking.
