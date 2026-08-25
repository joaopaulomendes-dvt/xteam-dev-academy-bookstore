## MODIFIED Requirements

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
