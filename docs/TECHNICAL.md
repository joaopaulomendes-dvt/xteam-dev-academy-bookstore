# Bookstore API — Technical Documentation

**Version**: 0.1.0 (legacy baseline — Milestone 1)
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
│  ┌──────────────────────────────────┐   │
│  │         BookController           │   │
│  │  (JAX-RS resource, /api/books)   │   │
│  └──────────────┬───────────────────┘   │
│                 │                        │
│  ┌──────────────▼───────────────────┐   │
│  │           BookService            │   │
│  │  (business logic + MongoDB)      │   │
│  └──────────────┬───────────────────┘   │
└─────────────────┼───────────────────────┘
                  │ mongodb-driver-sync 4.11
┌─────────────────▼───────────────────────┐
│            MongoDB (27017)              │
│          Database: bookstore            │
│         Collection: books               │
└─────────────────────────────────────────┘
```

**Runtime**: Java 11 (⚠️ prohibited by `COMPANY_GUIDELINES.md` — see TD-001)
**Server**: Embedded Grizzly via `GrizzlyHttpServerFactory`, base `http://0.0.0.0:8080/api/`
**API Layer**: JAX-RS 3.1 (Jakarta) via Jersey 3.1 + JSON-B
**Database**: MongoDB, sync driver, hardcoded URI `mongodb://mongodb:27017`
**Build**: Maven, fat JAR via `maven-shade-plugin` (`com.bookstore.BookstoreApp` main class)
**Containers**: multi-stage Dockerfile (Java 11) + docker-compose (api + mongodb + init script)

---

## Project Structure

```
├── src/main/java/com/bookstore/
│   ├── BookstoreApp.java        # Entry point; hardcoded port/base; no graceful shutdown
│   ├── controller/
│   │   ├── BookController.java  # /api/books (+/health, /single)
│   │   ├── CreateBookDTO.java   # POST payload
│   │   └── UpdateBookDTO.java   # PUT payload (field "Id" — camelCase violation)
│   ├── model/
│   │   ├── Book.java            # Book POJO
│   │   └── Category.java        # 6 hardcoded categories (static list)
│   └── service/
│       └── BookService.java     # Business logic + MongoDB access (no repository layer)
├── src/test/java/com/bookstore/controller/
│   └── BookControllerTest.java  # Single happy-path test (POST)
├── mongo-init/01-init-bookstore.js  # Seeds `categories` collection (ignored by code!)
└── pom.xml                      # Java 11, Jersey 3.1.0, Mongo 4.11, JUnit 5, JaCoCo
```

---

## Endpoints (as implemented)

| Method | Path | Handler | Notes |
|--------|------|---------|-------|
| GET | `/api/books/health` | `BookController.health` | Liveness only; no DB check |
| GET | `/api/books?category=` | `BookController.listBook` | In-memory filtering |
| GET | `/api/books/single?id=&name=&author=` | `BookController.getBook` | author → throws |
| POST | `/api/books` | `BookController.createBook` | 404 when title missing |
| PUT | `/api/books` | `BookController.updateBook` | id in body; 201 on "success" |

---

## Component Details

### `BookService`
- Creates a **new `MongoClient` per operation** and closes it after use (no pooling, TD-002).
- URI/database/collection hardcoded (TD-009); ignores `MONGODB_URI` set in docker-compose.
- `getBookList(category)`: maps name→id via static list; **unknown name falls back to all books** (TD-005).
- `getBook(id, name)`: loads the whole collection and compares IDs with `==` (TD-003).
- `upsertBook(...)`: 11 positional parameters; on update, builds `$set` including `_id` →
  **MongoDB rejects the update** (immutable `_id`); returns a partial `Book` losing existing fields.
- `validateCategory(name)`: returns `null` when unknown → **NPE at call site** on create.

### `Category`
- Static list duplicated in `mongo-init/01-init-bookstore.js` (seeds `categories` collection
  that the code never reads) — divergence risk.

### Dependency injection
- None. `BookController` default constructor does `new BookService()`; an extra constructor
  accepts a service (used by the existing test).

---

## Database

- **Engine**: MongoDB 7.0 (docker-compose), database `bookstore`, collection `books`.
- Documents: `_id` ObjectId + book fields; `categoryId` stored as integer.
- Init script also creates `categories` collection (currently unused by the application).

---

## Build & Run

```bash
docker-compose up          # api :8080, mongodb :27017
mvn clean package          # fat JAR (Java 11)
mvn verify                 # tests + JaCoCo report at target/site/jacoco/
```

> Running the JAR outside Docker fails: the Mongo URI hostname `mongodb` only
> resolves inside the compose network (TD-009).

---

## Tech Debt Register

Baseline identified in Milestone 1; remediation planned for Milestone 2 (M2) or later.
The missing author filter is a **functional gap** (documented in `docs/FUNCTIONAL.md`),
tracked for Milestone 3 — it is not a tech-debt item.

| # | Severity | Issue | Evidence | Target |
|---|----------|-------|----------|--------|
| TD-001 | 🔴 High | Java 11 — prohibited by company guidelines (17/21 only) | `pom.xml:11-12`, `Dockerfile:2,10` | M2 |
| TD-002 | 🔴 High | `MongoClient` created/closed per call — leak risk, no pooling | `BookService.java:54,77,101` | M2 |
| TD-003 | 🔴 High | `getBook` compares String IDs with `==` — by-ID lookup never matches | `BookService.java:166` | M2 |
| TD-004 | 🔴 High | Update writes `_id` inside `$set` — MongoDB rejects; updates don't persist | `BookService.java:125-130` | M2 |
| TD-005 | 🟡 Medium | Unknown category name returns ALL books | `BookService.java:43-45` | M2 |
| TD-006 | 🟡 Medium | NPE on create with unknown category (`validateCategory` returns null) | `BookService.java:89-91` | M2 |
| TD-007 | 🟡 Medium | `UpdateBookDTO` field `Id` (capital I) violates camelCase | `UpdateBookDTO.java:4` | M2 |
| TD-008 | 🟡 Medium | No structured/RFC 7807 errors — raw exceptions reach clients | `BookController.java:41` | M2 |
| TD-009 | 🟡 Medium | Hardcoded Mongo URI `mongodb://mongodb:27017`; `MONGODB_URI` env ignored | `BookService.java:15`, `docker-compose.yml:9` | M2 |
| TD-010 | 🟡 Medium | Full collection loaded and filtered in memory; no query filters/pagination | `BookService.java:59,152` | M2 |
| TD-011 | 🟡 Medium | No graceful server shutdown | `BookstoreApp.java:21-24` | M2 |
| TD-012 | 🟢 Low | POST without title returns 404 (should be 400) | `BookController.java:89-91` | M2 |
| TD-013 | 🟢 Low | Wrong HTTP statuses: PUT returns 201 and 404-when-id-missing (should be 200/400/404); `/books/single` returns 200 with empty body when not found | `BookController.java:65-68,44-45` | M2 |
| TD-014 | 🟢 Low | Only 1 test (happy path POST); no coverage policy enforcement (≥70%) | `BookControllerTest.java` | M2 |
| TD-015 | 🟢 Low | Categories duplicated (static list vs. unused Mongo `categories` collection) | `Category.java:12-19`, `mongo-init/01-init-bookstore.js` | Later |

---

## Integrations

| Dependency | Type | Details |
|-----------|------|---------|
| MongoDB | Database | Sync driver 4.11, compose service `mongodb:27017` |
| Grizzly HTTP | Server | Embedded, port 8080 |
| Jersey 3.1 | JAX-RS | REST + JSON-B serialization |
| JUnit 5 | Test | Single happy-path unit test |
| JaCoCo 0.8.10 | Test | Coverage report only (no minimum enforced) |
