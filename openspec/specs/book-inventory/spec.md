# book-inventory Specification

## Purpose
Book inventory capability: creating, listing, retrieving, and updating books with well-defined
contracts, error behavior, and data-integrity rules.

## Requirements

### Requirement: List books
The system SHALL return all books, optionally filtered by category name and/or author id, in a
single database query.

#### Scenario: List without filter
- **WHEN** a client calls `GET /api/books` without filters
- **THEN** all books are returned with status 200

#### Scenario: Filter by known category
- **WHEN** a client calls `GET /api/books?category=Programming`
- **THEN** only books in the Programming category are returned with status 200

#### Scenario: Filter by unknown category
- **WHEN** a client calls `GET /api/books?category=Unknown`
- **THEN** an empty list is returned with status 200 (never the full catalog)

#### Scenario: Filter by author
- **WHEN** a client calls `GET /api/books?authorId={authorId}`
- **THEN** only books whose `authorId` matches are returned, status 200

#### Scenario: Combine filters
- **WHEN** a client calls `GET /api/books?authorId={id}&category=Programming`
- **THEN** only books matching both filters are returned, status 200

### Requirement: Get a single book
The system SHALL support retrieval by identifier, exact title, or author id.

#### Scenario: Get by id
- **WHEN** a client calls `GET /api/books/single?id={existingId}`
- **THEN** the book with that identifier is returned with status 200

#### Scenario: Get by author id
- **WHEN** a client calls `GET /api/books/single?author={authorId}`
- **THEN** a book whose `authorId` matches is returned with status 200

#### Scenario: Book not found
- **WHEN** a client queries by id, name, or author that matches no book
- **THEN** status 404 is returned with a structured error body

### Requirement: Create a book
The system SHALL create a book when a title is provided, optionally linked to an author entity.

#### Scenario: Create successfully
- **WHEN** a client posts a payload with a non-blank `title`
- **THEN** the book is persisted, receives a generated id, defaults `active=true`, and is returned with status 201

#### Scenario: Create with unknown category name
- **WHEN** the payload contains a `categoryId` that matches no known category
- **THEN** the book is created with no category assigned (no server error)

#### Scenario: Create with authorId
- **WHEN** the payload includes `authorId`
- **THEN** the created book stores that reference and echoes it in the response

#### Scenario: Create without authorId
- **WHEN** the payload omits `authorId`
- **THEN** the book is created with no author reference (backward compatible)

#### Scenario: Reject missing title
- **WHEN** the payload has no `title`
- **THEN** status 400 is returned with a structured error body, and nothing is persisted

### Requirement: Update a book
The system SHALL update the supplied fields of an existing book identified by id; omitted fields
keep their current values.

#### Scenario: Update persists
- **WHEN** a client sends `PUT /api/books` with an existing book `id`
- **THEN** changes are persisted to MongoDB and the updated book is returned with status 200

#### Scenario: Partial update keeps omitted values
- **WHEN** an update supplies only `quantity`
- **THEN** `active` (and every other field) keeps its stored value

#### Scenario: Discontinue sets inactiveDate
- **WHEN** an update sets `active=false`
- **THEN** `inactiveDate` is recorded automatically

#### Scenario: Reject missing id
- **WHEN** the update payload has no `id`
- **THEN** status 400 is returned with a structured error body

#### Scenario: Reject empty update
- **WHEN** the payload has an `id` but neither `quantity` nor `active`
- **THEN** status 400 is returned with a structured error body, and nothing is persisted

#### Scenario: Unknown book
- **WHEN** the update payload references an id that does not exist
- **THEN** status 404 is returned with a structured error body

### Requirement: Structured error responses
All error responses SHALL be RFC 7807 problem-details documents (`type`, `title`, `status`,
`detail`, `instance` trace id) serialized as `application/problem+json`, including errors caused by
unexpected failures; raw stack traces SHALL NOT be exposed to clients.

#### Scenario: Error body shape
- **WHEN** any 4xx/5xx response is returned, including unhandled runtime failures
- **THEN** the body is an RFC 7807 problem document and the media type is `application/problem+json`

### Requirement: Configurable MongoDB connection
The system SHALL resolve the MongoDB URI from the `mongo.uri` system property, then the `MONGO_URI`
environment variable, then the default `mongodb://mongodb:27017`, and SHALL reuse a single shared
client per service for database access.

#### Scenario: Custom URI
- **WHEN** the service starts with `MONGO_URI=mongodb://localhost:27017`
- **THEN** database operations connect to that URI

#### Scenario: System property override
- **WHEN** the `mongo.uri` system property is set
- **THEN** it takes precedence over the environment variable

### Requirement: Java 21 runtime
The project SHALL compile and run on Java 21 (LTS), in both the Maven build and the Docker image.

#### Scenario: Build on Java 21
- **WHEN** `mvn verify` runs on JDK 21
- **THEN** compilation, tests, and the coverage report complete successfully

### Requirement: Test coverage policy
The business logic SHALL maintain at least 70% line coverage measured by JaCoCo.

#### Scenario: Coverage gate
- **WHEN** the test suite runs
- **THEN** combined line coverage of `src/main/java` business logic is ≥70%

### Requirement: API documentation endpoints
The system SHALL serve the OpenAPI specification and a Swagger UI viewer over HTTP.

#### Scenario: Fetch the OpenAPI spec
- **WHEN** a client calls `GET /api/openapi.yaml`
- **THEN** the current OpenAPI specification is returned with status 200 as YAML

#### Scenario: Open Swagger UI
- **WHEN** a client opens `GET /api/swagger-ui`
- **THEN** an HTML page rendering the spec is returned with status 200

### Requirement: Request tracing and JSON access log
Every request SHALL carry a unique trace id, echoed on the response, and access logs SHALL be
single-line JSON.

#### Scenario: Trace id header
- **WHEN** any API request completes
- **THEN** the response carries an `X-Trace-Id` header with a unique identifier

#### Scenario: JSON access log
- **WHEN** any API request completes
- **THEN** one single-line JSON log record is emitted containing at least timestamp, method, path,
  status, duration, and trace id
