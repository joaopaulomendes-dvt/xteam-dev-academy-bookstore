# PR: Milestone 2 — Refactor, Java 21 Upgrade & Guideline-Driven Stabilization

**Branch**: `refactor/milestone-2` → `main`
**Type**: Refactor + Bug Fix + Breaking Change (status codes, error body, `Id`→`id`, partial update)
**Change (OpenSpec)**: `refactor-stabilize-bookstore`

---

## Summary

Resolves the technical-debt register from Milestone 1 (`docs/TECHNICAL.md`, TD-001..TD-015 —
all items except the deferred TD-015), upgrades the runtime to Java 21, enforces the company
guidelines (RFC 7807 errors, served OpenAPI + Swagger UI, trace id + JSON access log, ≥70%
coverage with a JaCoCo gate, opt-in integration tests), and makes book updates genuinely partial.

---

## Changes

### 🔴 Critical (bug fixes)

| # | Change | Why |
|---|--------|-----|
| TD-004 | Update no longer writes `_id` inside `$set`; existence-checked, returns persisted book | Updates did not persist at all |
| TD-003 | By-ID lookup queries MongoDB directly by `_id` | `==` string comparison never matched |
| TD-006 | Unknown category at create assigns no category (id 0) | Was a NullPointerException |
| TD-005 | Unknown category at list returns empty list | Was returning the full catalog |
| TD-002 | Shared static `MongoClient` (lazy) | Per-call creation leaked resources |

### 🟡 Medium (guidelines & config)

| # | Change | Why |
|---|--------|-----|
| TD-001 | Java 11 → 21 (`maven.compiler.release=21`, Docker `temurin-21`) | Company guidelines prohibit Java 11 |
| TD-009 | URI resolution: `mongo.uri` property → `MONGO_URI` env → default; compose aligned | Hardcoded URI broke local runs |
| TD-010 | List/get filters pushed into MongoDB queries | Full-collection scans in memory |
| TD-008 | RFC 7807 problem-details errors (`type`/`title`/`status`/`detail`/`instance` trace id) as `application/problem+json` — incl. a **global `GenericExceptionMapper`** so unexpected failures (e.g. MongoDB outages) are structured too; no stack traces reach clients | Company error-handling policy |
| — | OpenAPI served at `GET /api/openapi.yaml` + Swagger UI at `GET /api/swagger-ui` (spec packaged in the fat JAR) | Company documentation policy |
| TD-007 | `UpdateBookDTO` wire field renamed `Id` → `id` | camelCase violation |
| — | `TraceIdFilter`: `X-Trace-Id` on every response + single-line JSON access log (ts, method, path, status, durationMs, traceId) | Company observability policy |
| TD-011 | Grizzly shutdown hook | Clean container stop |

### 🟢 Low (HTTP semantics)

| # | Change | Why |
|---|--------|-----|
| TD-012 | POST without title → 400 (was 404) | Correct status for invalid input |
| TD-013 | PUT: 200 on success, 400 without id, 404 unknown book (was 201/404); `/books/single` miss → 404 with body (was 200/null) | Correct statuses for update and missing resources |
| — | **Partial updates**: `UpdateBookDTO` uses wrapper types; only supplied `quantity`/`active` are written; payload with neither → 400; `inactiveDate` only on explicit `active=false` | Omitted fields were silently overwritten with `0`/`false` |

---

## Tests

- **Before**: 1 test (happy-path POST)
- **After**: **39 unit tests** — `BookControllerTest` (17) + `BookServiceTest` (22), JUnit 5 + Mockito
- **Coverage**: 73% line (260/356) unit-only on `mvn verify`; 86% line (305/356) / 79% branch
  (77/98) combined with the integration run — JaCoCo
- **Policy enforcement**: `mvn verify` fails below 70% line coverage (`jacoco:check`)
- **Integration**: `BookstoreIT` (Testcontainers: real MongoDB + Grizzly + HTTP) — 4/4 green;
  opt-in: `BOOKSTORE_IT=1 mvn test -Dtest=BookstoreIT`

```bash
mvn verify                                  # unit + coverage gate + report at target/site/jacoco/
BOOKSTORE_IT=1 mvn test -Dtest=BookstoreIT  # integration (Docker required)
```

---

## Documentation

- `docs/openapi.yaml` — corrected contract + RFC 7807 error schema + docs endpoints (also packaged
  at `src/main/resources/openapi.yaml`)
- `docs/FUNCTIONAL.md` — partial-update business rules; issue tracker resolved
- `docs/TECHNICAL.md` — components/build rewritten; TD register marked fixed
- `README.MD` — endpoints table, env vars, testing instructions

---

## How to Test Locally

```bash
docker-compose up -d

curl http://localhost:8080/api/books/health
curl http://localhost:8080/api/books
curl -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"title":"Clean Code","author":"Robert C. Martin","categoryId":"Programming","quantity":5}'
curl "http://localhost:8080/api/books/single?name=Clean+Code"
# partial update: only quantity changes, active keeps its value
curl -X PUT http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"id":"<book-id>","quantity":3}'
curl -i http://localhost:8080/api/openapi.yaml | head   # served spec (X-Trace-Id visible)
```

---

## Breaking Changes

- Error status codes: invalid input now 400 (was 404); update success now 200 (was 201);
  missing resources now 404 (was 200-empty).
- Error bodies are RFC 7807 problem documents (`application/problem+json`) instead of raw
  exception JSON.
- `UpdateBookDTO` wire field renamed `Id` → `id`; update semantics are genuinely partial
  (previously omitted fields were overwritten with `0`/`false` — that was a defect).
- Update payloads with neither `quantity` nor `active` are rejected with 400.

---

## Checklist

- [x] All TD-001..TD-014 register items fixed (TD-015 deferred)
- [x] Company guidelines enforced (RFC 7807, served OpenAPI + Swagger UI, trace id + JSON log)
- [x] Java 21 compilation and runtime verified (Docker temurin-21)
- [x] 39 unit tests passing; unit-only coverage 73% line (gate ≥70%)
- [x] Integration tests green (Testcontainers, opt-in)
- [x] Docs updated (openapi/FUNCTIONAL/TECHNICAL/README)
