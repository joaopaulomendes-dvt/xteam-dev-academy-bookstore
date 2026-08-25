# Tasks — refactor-stabilize-bookstore

## 1. Bug fixes (critical)

- [x] 1.1 Fix `getBook` by-ID lookup: query MongoDB by `_id` directly (removes `==` comparison, TD-003)
- [x] 1.2 Fix update: `$set` without `_id`, existence check, return persisted book (TD-004)
- [x] 1.3 Unknown category at create → assign no category instead of NPE (TD-006)
- [x] 1.4 Unknown category at list → empty result (TD-005)

## 2. Configuration & resources

- [x] 2.1 `BookService`: resolve URI from `mongo.uri` property → `MONGO_URI` env → default (TD-009)
- [x] 2.2 Share one `MongoClient`; package-private constructor for test injection (TD-002)
- [x] 2.3 Push list/get filters into MongoDB queries; no full-collection scans (TD-010)
- [x] 2.4 `docker-compose.yml`: set `MONGO_URI` (align with code)

## 3. HTTP contract, errors & guidelines

- [x] 3.1 `ErrorResponse` as RFC 7807 problem-details (`application/problem+json`), factories + trace id (TD-008)
- [x] 3.2 Global `GenericExceptionMapper` covering unexpected failures; registered in `BookstoreApp`
- [x] 3.3 POST without title → 400 (TD-012); PUT without id → 400; update success → 200; unknown book → 404; `/single` not found → 404 (TD-013)
- [x] 3.4 `UpdateBookDTO` wrapper types; partial `$set`; empty update → 400; `inactiveDate` only on explicit `active=false`
- [x] 3.5 Rename `UpdateBookDTO.Id` → `id` (TD-007)
- [x] 3.6 Graceful Grizzly shutdown hook (TD-011)
- [x] 3.7 `OpenApiController`: serve spec at `GET /api/openapi.yaml` + Swagger UI at `GET /api/swagger-ui`; spec packaged in `src/main/resources` (TD-007)
- [x] 3.8 `TraceIdFilter`: `X-Trace-Id` header + single-line JSON access log

## 4. Java 21 upgrade

- [x] 4.1 `pom.xml`: `maven.compiler.release=21`, surefire 3.2.5 (+ `api.version` pin), compiler 3.11.0 (TD-001)
- [x] 4.2 `Dockerfile`: build `maven:3.9-eclipse-temurin-21`, run `eclipse-temurin:21-jre`

## 5. Tests & coverage (TD-014)

- [x] 5.1 `BookControllerTest`: list (no filter/known/unknown category), create (ok/no title), update (both fields/partial/no field/no id/unknown book), single (by id/by name/not found/author 400)
- [x] 5.2 `BookServiceTest`: mocked Mongo — list with/without filters, getBook by id/name/missing, upsert create, partial updateBook (only-quantity/only-active/empty/no-clear), category validation
- [x] 5.3 `BookstoreIT` (Testcontainers, `BOOKSTORE_IT=1`): health, partial update end-to-end, empty update 400, trace id + docs endpoints
- [x] 5.4 `mvn verify` green with JaCoCo gate ≥70% line coverage

## 6. Documentation

- [x] 6.1 Update `docs/openapi.yaml` to the corrected contract (RFC 7807 errors, partial update, docs endpoints)
- [x] 6.2 Update `docs/FUNCTIONAL.md` and `docs/TECHNICAL.md` (component details, build/run, TD register marked fixed)
- [x] 6.3 Write `docs/CHANGELOG-milestone-2.md` (PR-style) and update `README.MD`
- [x] 6.4 Commit milestone 2 on `refactor/milestone-2`
