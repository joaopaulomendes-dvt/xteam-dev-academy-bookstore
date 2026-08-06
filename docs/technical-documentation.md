# Technical Documentation

This document summarizes the Bookstore API implementation, architecture, file structure, integration points (MongoDB), runtime details and an explicit list of current technical debt items to address.

Project overview

- Language & runtime: Java 11
- Build: Maven (pom.xml)
- Runtime container: Grizzly + Jersey (Jakarta JAX-RS)
- Database: MongoDB (mongo image in docker-compose)

How to run

- Recommended: docker-compose up (docker-compose.yml starts API and MongoDB).
- Build locally: mvn package -> target/bookstore-java-0.1.0-SNAPSHOT.jar
- Run jar: java -jar target/bookstore-java-0.1.0-SNAPSHOT.jar (note: the BookService defaults mongoUri to mongodb://mongodb:27017, so running locally without Docker requires mapping hostname or changing config)

Key files and responsibilities

- src/main/java/com/bookstore/BookstoreApp.java
  - Application entrypoint. Registers resources and starts a Grizzly HTTP server at hardcoded base URI http://0.0.0.0:8080/api/.
  - No graceful shutdown handling.

- src/main/java/com/bookstore/controller/BookController.java
  - JAX-RS resource exposing /books endpoints (list, single, create, update, health).
  - Accepts CreateBookDTO and UpdateBookDTO payloads and delegates to BookService.

- src/main/java/com/bookstore/service/BookService.java
  - Business/service layer that interacts with MongoDB using the Java MongoDB client.
  - Methods: getBookList(category), listBooks(), upsertBook(...), validateCategory(...), getBook(Id, name).
  - Contains hardcoded MongoDB URI, DB name (bookstore) and collection name (books).
  - Opens a new MongoClient for each operation and closes it at the end (no connection pooling reuse within the app lifecycle).

- src/main/java/com/bookstore/model/*
  - Book.java: domain model for persisted book documents.
  - Category.java: in-code static category list (Category.STATIC_CATEGORIES). Also matches seed in mongo-init.

- src/main/java/com/bookstore/controller/CreateBookDTO.java
  - Request DTO for POST /books

- src/main/java/com/bookstore/controller/UpdateBookDTO.java
  - Request DTO for PUT /books — note: property name is capitalized "Id" (not conventional "id") which causes inconsistent naming.

- docker-compose.yml
  - service: api (builds Dockerfile) and mongodb (mongo:7.0). Environment variable MONGODB_URI is set for the api container.

- mongo-init/01-init-bookstore.js
  - Seeds categories in the bookstore DB and creates an index on id.

Data model and MongoDB integration

- Database: bookstore
- Collections used by code:
  - books (primary collection used by the app)
  - categories (created by the init script, but not read by the code — code uses static in-memory categories)

- Document mapping (listBooks -> Book):
  - _id (ObjectId) -> Book.id (hex string)
  - title, author: strings
  - quantity: integer (default 0)
  - categoryId: integer (default 0)
  - description, language, publisher: strings
  - active: boolean
  - inactiveDate, publisherDate: stored as DB Date -> mapped to java.util.Date

Runtime and performance considerations

- The service reads the entire books collection into memory for list and single operations. For small seed data this is fine, but this will not scale and will cause high memory and latency for large collections.
- MongoClient is created and closed per method call (listBooks, upsertBook). The MongoDB Java driver manages connection pooling internally, but creating/closing MongoClient frequently is inefficient. Instantiating a singleton MongoClient for application lifetime is recommended.
- Filtering is performed in-memory. Best practice: push filters to MongoDB using queries and indexes for category, title, _id.

Security and operational considerations

- There is no authentication, authorization, or input sanitization.
- Base URI and Mongo URI are hardcoded in code; environment/configuration approach is recommended.
- No structured logging or health endpoints beyond a minimal /books/health that returns 200.
- No graceful shutdown: the main class does not hook JVM shutdown to stop the server cleanly.

Tests

- Unit tests exist and mock BookService; they do not require MongoDB. No integration tests that run against a real MongoDB instance are present in the repository.

Current technical debt (explicit list)

1. Id equality bug (high)
   - Location: BookService.getBook (line compares b.getId() == Id).
   - Impact: lookup by id can fail intermittently; causes incorrect results for GET /books/single?id=.
   - Fix: replace == with .equals(String) and guard against nulls. Add unit test verifying lookup by id.

2. Author filter throws exception (high)
   - Location: BookController.getBook throws RuntimeException when author query param provided.
   - Impact: client can accidentally cause 500 responses; endpoint not stable for additional query filters.
   - Fix: Either implement author filtering or return 400/422 with a clear error message stating the feature is not supported.

3. Hardcoded configuration (medium)
   - Items: Base URI in BookstoreApp, mongoUri in BookService.
   - Impact: Hard to run jar locally or configure ports/host in other environments.
   - Fix: externalize configuration (env vars, application.properties). Respect MONGODB_URI environment variable provided by docker-compose.

4. Inefficient Mongo usage & resource management (medium)
   - Items: MongoClient created/closed for each operation; filtering done in-memory.
   - Impact: poor performance, extra CPU & GC pressure, inability to scale.
   - Fix: create a singleton/shared MongoClient, rework list/get functions to use Mongo queries (filters & projections). Add indexes on _id, categoryId, title.

5. Update semantics are limited and inconsistent (medium)
   - Items: PUT upsert only updates quantity, active, inactiveDate; create vs update behavior ambiguous; controller returns 201 for update.
   - Impact: clients may expect full updates; status codes are inconsistent.
   - Fix: define clear contract (PATCH for partial update, PUT for full replace, POST for create). Use appropriate HTTP status codes (200/204 for update, 201 for create).

6. Validation and error handling (medium)
   - Items: Missing title results in 404; no structured error responses for validation; exceptions bubble up as 500.
   - Impact: poor client experience, hard to debug.
   - Fix: add validation layer (Bean Validation / manual checks), return structured ErrorResponse with correct status codes (400, 422, 404).

7. DTO naming inconsistency (low)
   - Items: UpdateBookDTO uses "Id" capitalized; other models use "id".
   - Impact: inconsistent JSON property names; potential issues with serialization/deserialization or client expectations.
   - Fix: rename to id and update usages; update tests.

8. Use of legacy Date API (low)
   - Items: java.util.Date used for publisherDate and inactiveDate.
   - Impact: less expressive/timezone issues; modern code should prefer java.time.Instant/OffsetDateTime.
   - Fix: migrate to java.time types and adjust JSON binding.

9. Static categories in code vs DB (low)
   - Items: Categories are defined both in Category.STATIC_CATEGORIES and seeded in Mongo init script; code does not read categories collection.
   - Impact: duplication of source-of-truth; risk of mismatch across deploys.
   - Fix: centralize categories in DB and read from categories collection; apply caching if needed.

10. No graceful shutdown & limited observability (low)
    - Items: BookstoreApp lacks shutdown hook, no structured logs, no metrics or health checks beyond basic /books/health.
    - Impact: operational issues when stopping the process and limited ability to monitor runtime health.
    - Fix: add shutdown hook to stop Grizzly server, configure logging (slf4j + logback), and add readiness/liveness endpoints.

Prioritized recommended roadmap (short term -> mid term)

Short term (sprint 1)
- Fix id equality bug and add tests (critical for correctness).
- Change POST/PUT validation to return 400 with meaningful error body.
- Prevent author query param from causing 500: respond 400 with a clear message or implement simple author filter.
- Externalize Mongo URI via env var and prefer the docker-compose MONGODB_URI.

Mid term
- Implement singleton MongoClient and rewrite list/get to use Mongo filters and projections.
- Add indexes for categoryId, title and ensure _id is properly used for id queries.
- Decide API semantics for PUT/PATCH and standardize status codes.

Longer term
- Migrate date/time to java.time.
- Move category source-of-truth into MongoDB and remove duplicated static list.
- Add authentication/authorization.
- Add structured logging, metrics and richer health checks; add integration tests that run against a Testcontainer or docker-compose during CI.

Appendix: Quick code pointers

- Fix equals bug: in BookService.getBook replace if (b.getId() == Id) with if (b.getId() != null && b.getId().equals(Id)).
- Use environment variable in BookService: System.getenv("MONGODB_URI") with fallback to current value.
- Use try-with-resources or better: create a single MongoClient and reuse during application lifecycle.

End of technical documentation.
