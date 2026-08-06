## Purpose

Modernize the Bookstore backend so its infrastructure, error handling, and behaviours align with COMPANY_GUIDELINES.md while keeping the external API contract stable.

## ADDED Requirements

### Requirement: Shared MongoDB client lifecycle
The service SHALL create a single MongoDB client during startup, reuse it for all `BookService` operations, and close it only when the server shuts down.

#### Scenario: Server reuses connection
- **WHEN** the Grizzly server initializes with BookstoreConfig
- **THEN** a single `MongoClient` instance is created and stored by a provider
- **THEN** every endpoint call reuses that client instead of creating a new one
- **THEN** shutdown triggers the provider to close the client exactly once

### Requirement: Discontinue/update semantics
PUT `/api/books` SHALL update only the mutable fields (`quantity`, `active`, `inactiveDate`) and SHALL preserve any client-provided `inactiveDate`.

#### Scenario: Discontinue with provided inactiveDate
- **WHEN** the client submits `active=false` and a custom `inactiveDate`
- **THEN** the response returns `active=false` and the same `inactiveDate`
- **THEN** MongoDB stores that provided date and does not include `_id` in `$set`

#### Scenario: Discontinue without inactiveDate
- **WHEN** the client submits `active=false` without `inactiveDate`
- **THEN** the service sets `inactiveDate` to the current server time
- **THEN** MongoDB reflects the new inactiveDate and `active=false`

#### Scenario: Missing or nonexistent book
- **WHEN** `PUT /api/books` is called with an unknown `id`
- **THEN** the response is `404 Not Found` with an RFC 7807 ProblemDetails body

### Requirement: ID lookup behavior
The `GET /api/books/single` endpoint SHALL match by book ID using string equality and SHALL prefer the `id` parameter when both `id` and `name` are provided.

#### Scenario: Retrieve by id
- **WHEN** a book exists and the client requests `/api/books/single?id=<hex>`
- **THEN** the service returns that book even if the string instances differ
- **THEN** the response status is 200 and body contains the requested book

#### Scenario: Id prioritizes name
- **WHEN** both `id` and `name` query params are supplied
- **THEN** the controller uses the `id` lookup path and ignores the `name` result

### Requirement: Structured errors and logging
Errors SHALL use RFC 7807 `ProblemDetails` bodies and logs SHALL include JSON-formatted entries with a trace identifier for each request.

#### Scenario: Invalid input
- **WHEN** a client omits the required `title` or `id`
- **THEN** the response status is `400 Bad Request` with a ProblemDetails payload describing the missing property
- **THEN** logs include a JSON entry with the trace id for that request

### Requirement: Build/test hygiene
The build SHALL target Java 21, and the repository SHALL enforce JaCoCo coverage ≥70% via CI while exercising unit and integration tests (Testcontainers + real HTTP flows).

#### Scenario: CI run
- **WHEN** `mvn verify` runs on the main branch
- **THEN** the compile target is Java 21 and JaCoCo reports ≥70% line coverage
- **THEN** integration tests run against a Testcontainers Mongo instance covering create/list/get/update flows
