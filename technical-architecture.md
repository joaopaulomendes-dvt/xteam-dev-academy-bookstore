# Technical Architecture & Tech Debt Mapping

Reference date: Systems observed in `src/main/java/com/bookstore` + `mongo-init`.

## Current Architecture
```
         ┌──────────────────┐
         │  HTTP Client     │
         │ (Swagger. Not yet.)
         └────────┬─────────┘
                  │
                  ▼
         ┌──────────────────┐
         │   Grizzly Server │
         │  (`BookstoreApp`)│
         └────────┬─────────┘
                  │
                  ▼
         ┌──────────────────┐             ┌──────────────────┐
         │ BookController   │◀────────────│ REST Resource(s) │
         │ (/api/books,     │             │ (JAX-RS annotations│
         │ /books/single)   │             │ for GET/POST/PUT)  │
         └────────┬─────────┘             └──────────────────┘
                  │
                  ▼
         ┌──────────────────┐
         │ BookService      │
         │ (listBooks,      │
         │ upsertBook,      │
         │ getBook)         │
         └────────┬─────────┘
                  │
         ┌────────┴────────┐
         │ MongoDB Atlas   │
         │ (bookstore.books│
         │  collection)    │
         └─────────────────┘
```

### Components
- **BookstoreApp**: A Grizzly HTTP server (fixed at `http://0.0.0.0:8080/api/`) that registers `BookController`. No health, metrics, or shutdown hooks.
- **BookController**: Exposes JAX-RS endpoints under `/api/books` and forwards requests to `BookService`. Each request instantiates `BookService` (no dependency injection). Validation is minimal (only presence of `title` for create, `id` for updates). All responses return 200/201 regardless of backend failures.
- **BookService**: The single aggregation of business logic: it lists books, validates categories, upserts records, and retrieves single books. It creates a new `MongoClient` per call, accesses `bookstore.books`, and maps documents to the POJO.
- **Category.STATIC_CATEGORIES**: Hard-coded list of six categories mirrored by `mongo-init/01-init-bookstore.js`. It is the authoritative domain lookup for category name ↔ ID.
- **MongoDB**: Backend storage (containerized at `mongodb:27017`). Reads happen via `find()`; writes via `insertOne` or `updateOne` with `new ObjectId()`.

### Dependencies & Integrations
- **MongoDB**: accessed directly via the Mongo Java driver; no abstraction or repository layer. Each business method opens and closes `MongoClient` manually. Configuration is inlined (URI, db, collection).
- **Jersey/JAX-RS**: exposes the API through annotations; JSON serialization handled by JSON-B.
- **Deployment**: Docker Compose orchestrates the Java API together with Mongo; there is no service discovery, configuration management, or environment differentiation inside the code.

## Testing & Observability Gaps
1. **No automated tests**: There are no unit or integration test suites under `src/test/java`, so the 70% coverage expectation in the guidelines is unmet.
2. **No OpenAPI description**: Despite the standard requiring an OpenAPI 3.0 spec and accessible endpoint, the service exposes no documentation or UI. The README likewise lacks an API doc reference.
3. **No error handling**: Controllers throw raw exceptions (e.g., `RuntimeException` for unimplemented author filtering) and always return 200/201; the RFC 7807 requirement for structured errors is unaddressed.
4. **Observability**: No logging configuration, no trace IDs, and no JSON log formatting are implemented, violating the logging standards.

## Technical Debt (Prioritized)
1. **Schema & documentation debt (High)**
   - *Evidence*: No OpenAPI 3.0 spec, no `/v3/api-docs` endpoint (see `BookController` and README). Violates COMPANY_GUIDELINES.md §2.
2. **Error handling and validation debt (High)**
   - *Evidence*: Controller throws `RuntimeException` for author filter, lacks RFC 7807 response structures, always returns 200/201; also, `BookService` uses `validateCategory` without null checks (NPE). Violates §5 of guidelines (no structured error) and general robustness.
3. **Testing Debt (Medium)**
   - *Evidence*: No tests present; no reliance on Testcontainers or mocks (§7). The build only compiles/fails at runtime if Mongo unavailable.
4. **Versioning & build tool debt (Medium)**
   - *Evidence*: Project uses Java 11 (see `README.md` and `pom.xml`), despite guidelines stating default Java 21 for new projects (§1). Maven is acceptable but the Java version is outdated.
5. **Operational debt (Medium-Low)**
   - *Evidence*: Hard-coded Mongo URI, no graceful shutdown, no logging/trace, and no JSON logging (§6). The code doesn't integrate with observability or resilience features.

## Tech Debt Remediation Suggestions
1. **Add OpenAPI**: Generate `/openapi.json` and host Swagger UI (maybe via a new resource). Document endpoints, request/response shapes, HTTP status codes, and authentication requirements.
2. **Enforce validation and error format**: Convert controller responses to RFC 7807 `ProblemDetail` objects, return proper HTTP statuses, and add defensive null-checking around categories and DTO fields.
3. **Introduce tests**: Add unit tests for `BookService` and integration tests that spin up Mongo (Testcontainers) plus jersey resources to fulfill the 70% coverage mandate.
4. **Upgrade to Java 21**: Align POM and README with guidelines, ensure the build uses LTS, and plan necessary dependency updates.
5. **Centralize config & logging**: Externalize Mongo connection strings, add structured JSON logger with trace IDs (e.g., using MDC), and add lifecycle hooks for server shutdown.

This document should be used alongside `functional-docs.md` when evaluating the impact of upcoming improvements. Once the tooling is restored, we can create the planned OpenSpec change describing these debts and the functional details.
