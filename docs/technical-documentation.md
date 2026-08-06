# Technical Documentation

This document summarizes the Bookstore API implementation, architecture, file structure, MongoDB integration, and remaining technical debt items.

## Project overview
- Language & runtime: Java 21 (LTS) on Jakarta/Jersey with Grizzly.
- Build tool: Maven (pom.xml; compiler plugin configured for Java 21 and Logback dependencies for JSON logging).
- Runtime container: Docker image uses Eclipse Temurin 21 runtime.
- Database: MongoDB (docker-compose mounts `mongo-init/01-init-bookstore.js` to seed categories).

## How to run
- Preferred: `docker-compose up` (starts MongoDB service and API; `MONGODB_URI` injected into API).
- Build locally: `mvn clean package` produces `target/bookstore-java-0.1.0-SNAPSHOT.jar`.
- Run the jar: `java -jar target/bookstore-java-0.1.0-SNAPSHOT.jar` (requires MongoDB reachable via `MONGODB_URI`, default `mongodb://mongodb:27017`).

## Key files and responsibilities
- `com.bookstore.BookstoreApp`
  - Application entry point. Configures Jersey `ResourceConfig`, registers JSON-B, `BookController`, `TraceIdFilter`, and the `ProblemDetails` exception mappers.
  - Starts Grizzly server on `http://0.0.0.0:8080/api/` and hooks a shutdown listener that closes the shared `MongoClient`.
- `com.bookstore.controller.BookController`
  - Implements `/books` endpoints using kebab-case paths (`/books`, `/books/{id}`, `/books/health-check`).
  - Exposes list, create, update, and get-by-id endpoints; uses `BookService` for business logic and throws `BadRequestException`/`NotFoundException` to trigger Problem Details responses.
- `com.bookstore.service.BookService`
  - Encapsulates MongoDB access. It reuses a singleton `MongoClient` (via `MongoConnection`) and defines methods such as `getBookList`, `getBooksByTitle`, `getBookById`, `createBook`, and `updateBook`.
  - Uses MongoDB filters (`Filters.eq`) and `findOneAndUpdate` to avoid full collection scans, and logs key events via SLF4J.
- `com.bookstore.persistence.MongoConnection`
  - Holds a lazily initialized singleton `MongoClient` configured by `MONGODB_URI` (fallback `mongodb://mongodb:27017`).
- `com.bookstore.filter.TraceIdFilter`
  - Sets/propagates `X-Trace-Id` headers, seeds MDC for downstream log correlation, and ensures exception mappers populate `traceId` in Problem Details responses.
- `com.bookstore.exception.ProblemDetails` + Exception Mappers
  - `ProblemDetails`: RFC 7807 data structure with `type`, `title`, `status`, `detail`, `instance`, and `traceId`.
  - `WebApplicationExceptionMapper` & `GenericExceptionMapper`: map JAX-RS exceptions (400/404 etc.) and unexpected `Throwable`s to `application/problem+json` responses.
- DTOs (`com.bookstore.dto.CreateBookDTO`, `UpdateBookDTO`)
  - Request models for POST/PUT. `UpdateBookDTO` handles both `id` and legacy `Id` via `@JsonbProperty("Id")`.
- Logging config (`src/main/resources/logback.xml`)
  - Outputs JSON logs via Logstash encoder and includes MDC (traceId) and custom fields `app`/`env` for aggregators.

## Data model and MongoDB integration
- Database: `bookstore`, collection: `books`.
- `MongoConnection` ensures a singleton `MongoClient`; `BookService` reuses `MongoCollection<Document>`.
- Documents map to `Book` objects; fields include `_id`, `title`, `author`, `categoryId`, `quantity`, `description`, `language`, `active`, `inactiveDate`, `publisher`, `publisherDate`.
- Categories remain static and are reseeded via `mongo-init/01-init-bookstore.js` (matching `Category.STATIC_CATEGORIES`).

## Runtime and observability
- JSON logging (Logback + Logstash encoder) to stdout with `traceId` included; `TRACE_ID_HEADER` is `X-Trace-Id`.
- Requests are traced via `TraceIdFilter`, which injects both MDC values and response headers.
- Problem Details responses always include the trace id, the request path (`instance`), and consistent statuses.
- Graceful shutdown closes the Grizzly server and the MongoClient.

## Tests
- Unit tests exist (e.g., `BookControllerTest`) and mock `BookService`. They now cover create and update flows.
- Integration tests currently absent (Testcontainers or docker-compose-based suites remain to be implemented).

## Technical debt (current)
1. **Integration tests and coverage automation** (medium)
   - There are no integration suites running against a real MongoDB instance; coverage enforcement is manual.
   - Plan: add Testcontainers or docker-compose-based integration tests and automate coverage reporting.
2. **Category source-of-truth** (medium)
   - Categories are still hard-coded in `Category.STATIC_CATEGORIES` even though MongoDB also seeds them. The service does not read from the `categories` collection.
   - Plan: Raycast categories from MongoDB to eliminate duplication and allow runtime updates.
3. **Migration to `java.time`** (low)
   - `Book` still uses `java.util.Date` for `inactiveDate` and `publisherDate`.
   - Plan: migrate to `Instant`/`OffsetDateTime` when JSON-B and Mongo mapping can support them safely.
4. **API documentation/UI serving** (low)
   - OpenAPI spec exists in `docs/openapi.yaml`, but no endpoint serves it (e.g., `/openapi.json`). Swagger UI is not packaged.
   - Plan: integrate `swagger-ui` assets or expose the spec via a resource.

## Appendix: helpful pointers
- Problem Details responses are emitted via `WebApplicationExceptionMapper` (400/404) and `GenericExceptionMapper` (500). They use `MDC.get("traceId")` for correlation.
- `TraceIdFilter` adds `X-Trace-Id` to the response, so clients can correlate logs and Problem Details.
- `BookService` uses `requireCategory` to throw `IllegalArgumentException` for unknown categories; the controller catches it and rethrows `BadRequestException` so the mapper can format it correctly.
