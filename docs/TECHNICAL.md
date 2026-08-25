# Bookstore API — Technical Documentation

**Version**: 0.2.0 (post-FEAT-010 — Milestone 3)
**Last Updated**: 2026-08-25

---

## High-Level Architecture

```
┌─────────────────────────────────────────┐
│              HTTP Client                │
└──────────────────┬──────────────────────┘
                   │ HTTP/JSON
┌──────────────────▼──────────────────────┐
│         Grizzly HTTP Server             │
│       (JAX-RS / Jersey 3.1)             │
│                                         │
│  ┌─────────────────┐  ┌──────────────┐  │
│  │  BookController │  │ AuthorCtrl   │  │
│  │  (/api/books)   │  │ (/api/authors)│  │
│  └────────┬────────┘  └──────┬───────┘  │
│           │      ┌───────────┘          │
│  ┌────────▼──────▼───────────────┐      │
│  │ BookService    AuthorService  │      │
│  │ (business logic + MongoDB)    │      │
│  └──────────────┬────────────────┘      │
└─────────────────┼───────────────────────┘
                  │ mongodb-driver-sync 4.11
     ┌────────────▼─────────────┐
     │       MongoDB (27017)    │
     │  db: bookstore           │
     │  collections: books,     │
     │  authors, categories     │
     └──────────────────────────┘
```

**Runtime**: Java 21 (LTS) — upgraded in Milestone 2
**Server**: Embedded Grizzly via `GrizzlyHttpServerFactory`, base `http://0.0.0.0:8080/api/`,
with a shutdown hook for graceful stop (TD-011 fixed)
**API Layer**: JAX-RS 3.1 (Jakarta) via Jersey 3.1 + JSON-B
**Database**: MongoDB, sync driver, URI from `MONGO_URI` env (default `mongodb://mongodb:27017`);
collections `books`, `authors` (and an unused `categories` — see TD-015)
**Build**: Maven, fat JAR via `maven-shade-plugin` (`com.bookstore.BookstoreApp` main class)
**Containers**: multi-stage Dockerfile on Temurin 21 (`maven:3.9-eclipse-temurin-21` →
`eclipse-temurin:21-jre-jammy`) + docker-compose (api + mongodb + init script)

---

## Project Structure

```
├── src/main/java/com/bookstore/
│   ├── BookstoreApp.java        # Entry point; registers controllers + cross-cutting components
│   ├── controller/
│   │   ├── BookController.java   # /api/books (+/health, /single)
│   │   ├── AuthorController.java # /api/authors (FEAT-010)
│   │   ├── CreateBookDTO.java    # POST /books payload (optional authorId)
│   │   ├── CreateAuthorDTO.java  # POST /authors payload
│   │   ├── UpdateBookDTO.java    # PUT /books payload (wrapper types → partial update)
│   │   ├── ErrorResponse.java    # RFC 7807 problem-details factory
│   │   ├── GenericExceptionMapper.java # global Exception → RFC 7807
│   │   ├── TraceIdFilter.java    # X-Trace-Id + JSON access log
│   │   └── OpenApiController.java# GET /api/openapi.yaml + /api/swagger-ui
│   ├── model/
│   │   ├── Book.java             # Book POJO (optional authorId link)
│   │   ├── Author.java           # Author POJO (soft-delete via active/deletedAt)
│   │   └── Category.java         # 6 hardcoded categories (static list)
│   └── service/
│       ├── BookService.java      # Book business logic + MongoDB access
│       └── AuthorService.java    # Author business logic + MongoDB access
├── src/main/resources/openapi.yaml  # spec packaged in the fat JAR (keep in sync with docs/)
├── src/test/java/com/bookstore/
│   ├── controller/               # BookControllerTest, AuthorControllerTest (mocked services)
│   ├── service/                  # BookServiceTest, AuthorServiceTest (mocked Mongo)
│   └── BookstoreIT.java          # Testcontainers integration tests (opt-in)
├── mongo-init/01-init-bookstore.js  # Seeds `categories` collection (unused by code — TD-015)
└── pom.xml                       # Java 21, Jersey 3.1.0, Mongo 4.11, JUnit 5, JaCoCo gate
```

---

## Endpoints (as implemented)

| Method | Path | Handler | Notes |
|--------|------|---------|-------|
| GET | `/api/books/health` | `BookController.health` | Liveness only; no DB check |
| GET | `/api/books?category=&authorId=` | `BookController.listBook` | Filters combined in one Mongo query; unknown category → empty list |
| GET | `/api/books/single?id=&name=&author=` | `BookController.getBook` | `author` takes an author **id** (matches `authorId`); 404 when not found |
| POST | `/api/books` | `BookController.createBook` | 400 when title missing/blank; optional `authorId` |
| PUT | `/api/books` | `BookController.updateBook` | Partial update; 200 / 400 (no id or no field) / 404 unknown |
| POST | `/api/authors` | `AuthorController.createAuthor` | 201; 400 when name missing/blank or > 255 chars |
| GET | `/api/authors` | `AuthorController.listAuthors` | Active authors only (soft-deleted excluded) |
| GET | `/api/authors/{id}` | `AuthorController.getAuthor` | 200 / 404 (unknown or invalid id) |
| DELETE | `/api/authors/{id}` | `AuthorController.deleteAuthor` | Soft-delete → 204 / 404 |
| GET | `/api/openapi.yaml` | `OpenApiController` | Served OpenAPI 3.1 spec |
| GET | `/api/swagger-ui` | `OpenApiController` | Swagger UI page |

---

## Component Details

### `BookService`
- Shares **one `MongoClient`** (lazy static) resolved from the `mongo.uri` system property, then
  the `MONGO_URI` env var, then the default `mongodb://mongodb:27017` (TD-002/TD-009 fixed in M2;
  property override enables local runs and integration tests).
- `getBookList(category, authorId)`: single MongoDB query combining `categoryId` + `authorId`
  filters; unknown category returns an empty list (TD-005/TD-010 fixed).
- `getBook(id, name, author)`: direct query by `title`, `authorId` (author entity id) or `_id` —
  no in-memory scans, no `==` comparisons (TD-003 fixed; author filter added in M3/FEAT-010).
- `upsertBook(...)`: creates books (also with optional `authorId`); updates delegate to
  `updateBook(id, Integer, Boolean)`, which writes a `$set` **containing only supplied fields**
  (partial semantics) and never touches `_id` (TD-004 fixed).
- `validateCategory(name)`: returns `null` when unknown; the create path assigns no category
  (id 0) instead of throwing (TD-006 fixed).

### `Category`
- Static list duplicated in `mongo-init/01-init-bookstore.js` (seeds `categories` collection
  that the code never reads) — divergence risk (TD-015, deferred).

### `AuthorService` (FEAT-010)
- Mirrors `BookService`: shared client, same URI resolution; `authors` collection.
- `deleteAuthor` is soft: `active=false` + `deletedAt` timestamp + `updatedAt` refresh;
  records preserved.

### Cross-cutting components
- `TraceIdFilter` — assigns a UUID trace id per request, echoes `X-Trace-Id`, emits one
  single-line JSON access log (ts, method, path, status, durationMs, traceId).
- `GenericExceptionMapper` — global `ExceptionMapper<Exception>`: any unhandled failure becomes
  an RFC 7807 problem (500 with generic detail); no stack traces reach clients.
- `OpenApiController` — serves the spec at `GET /api/openapi.yaml` (classpath
  `resources/openapi.yaml`, fallback to `docs/openapi.yaml`) and Swagger UI at
  `GET /api/swagger-ui`. Keep `resources/openapi.yaml` in sync with `docs/openapi.yaml`.

### Dependency injection
- None. `BookController`/`AuthorController` default constructors build their services; extra
  constructors accept services (used by tests). `BookstoreApp` registers controllers, the
  `TraceIdFilter`, the `GenericExceptionMapper` and the `OpenApiController`.

---

## Database

- **Engine**: MongoDB 7.0 (docker-compose), database `bookstore`, collections `books` and `authors`.
- **Integration tests**: `BookstoreIT` runs the full app against a real MongoDB via Testcontainers
  (opt-in: `BOOKSTORE_IT=1`, Docker required).
- Documents: `_id` ObjectId + book/author fields; book `categoryId` stored as integer;
  book `authorId` and author `deletedAt` stored as nullable fields.
- Init script also creates `categories` collection (currently unused by the application).

---

## Build & Run

```bash
docker-compose up -d        # api :8080, mongodb :27017
mvn clean package           # fat JAR (Java 21)
mvn verify                  # unit tests + JaCoCo gate ≥70% + report at target/site/jacoco/
BOOKSTORE_IT=1 mvn test -Dtest=BookstoreIT   # integration tests (needs Docker)
```

> Outside Docker, point the services at a local MongoDB with
> `java -Dmongo.uri=mongodb://localhost:27017 -jar app.jar` (or `MONGO_URI` env).

---

## Tech Debt Register

Baseline from Milestone 1 (15 items). TD-001..TD-014 fixed in Milestone 2; TD-015 deferred.
The missing author filter was a functional gap (documented in `docs/FUNCTIONAL.md`, not a TD
item) resolved in Milestone 3 by FEAT-010. Company-guideline compliance (RFC 7807 errors, served
OpenAPI/Swagger UI, trace id + JSON access log, `mongo.uri` property, Testcontainers IT)
delivered in Milestone 2.

| # | Severity | Issue | Evidence | Status |
|---|----------|-------|----------|--------|
| TD-001 | 🔴 High | ~~Java 11 — prohibited~~ **FIXED (M2)**: Java 21 (pom + Dockerfile Temurin 21) | `pom.xml:11`, `Dockerfile:2,10` | Done |
| TD-002 | 🔴 High | ~~MongoClient per call~~ **FIXED (M2)**: shared static client, test-injectable | `BookService.java:47-58` | Done |
| TD-003 | 🔴 High | ~~ID compared with `==`~~ **FIXED (M2)**: direct `_id` MongoDB query | `BookService.java:132-146` | Done |
| TD-004 | 🔴 High | ~~`_id` inside `$set`~~ **FIXED (M2)**: `$set` without `_id`, existence check, merged return | `BookService.java:199-230` | Done |
| TD-005 | 🟡 Medium | ~~Unknown category returns ALL~~ **FIXED (M2)**: empty list | `BookService.java:87-92` | Done |
| TD-006 | 🟡 Medium | ~~NPE unknown category~~ **FIXED (M2)**: assigns no category (id 0) | `BookService.java:241-242` | Done |
| TD-007 | 🟡 Medium | ~~`UpdateBookDTO.Id`~~ **FIXED (M2)**: renamed to `id` | `UpdateBookDTO.java` | Done |
| TD-008 | 🟡 Medium | ~~raw exceptions~~ **FIXED (M2)**: RFC 7807 problem-details (`ErrorResponse`) + global `GenericExceptionMapper` | `ErrorResponse.java`, `GenericExceptionMapper.java` | Done |
| TD-009 | 🟡 Medium | ~~hardcoded URI~~ **FIXED (M2)**: `mongo.uri` property → `MONGO_URI` env → default; compose aligned | `BookService.java:51-52`, `docker-compose.yml:9` | Done |
| TD-010 | 🟡 Medium | ~~in-memory filtering~~ **FIXED (M2)**: filters pushed into MongoDB queries | `BookService.java:82-98` | Done |
| TD-011 | 🟡 Medium | ~~no graceful shutdown~~ **FIXED (M2)**: shutdown hook | `BookstoreApp.java:40-43` | Done |
| TD-012 | 🟢 Low | ~~POST without title → 404~~ **FIXED (M2)**: 400 with structured error | `BookController.java:117-122` | Done |
| TD-013 | 🟢 Low | ~~wrong HTTP statuses (PUT 201 / 404-missing-id; `/single` 200 with empty body)~~ **FIXED (M2)**: PUT 200 / 400 no id / 404 unknown; `/single` → 404 | `BookController.java:79-105,56-70` | Done |
| TD-014 | 🟢 Low | ~~1 happy-path test, no coverage policy~~ **FIXED (M2)**: full JUnit 5 suite + JaCoCo gate ≥70% | `src/test/java/**` | Done |
| TD-015 | 🟢 Low | Categories duplicated (static list vs. unused Mongo `categories` collection) | `Category.java:12-19`, `mongo-init/01-init-bookstore.js` | Later |

---

## Integrations

| Dependency | Type | Details |
|-----------|------|---------|
| MongoDB | Database | Sync driver 4.11, compose service `mongodb:27017` |
| Grizzly HTTP | Server | Embedded, port 8080 |
| Jersey 3.1 | JAX-RS | REST + JSON-B serialization |
| JUnit 5 / Mockito | Test | Unit tests (controller + service) |
| JaCoCo 0.8.10 | Test | Coverage report + `jacoco:check` gate ≥70% line coverage on `mvn verify` |
| Testcontainers | Test | Integration tests against real MongoDB (opt-in, `BOOKSTORE_IT=1`) |
