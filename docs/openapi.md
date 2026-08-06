# Bookstore API — OpenAPI (Markdown conversion)

This Markdown file summarizes the OpenAPI 3.1 definition stored in `docs/openapi.yaml`.

## Info & Servers

- Title: Bookstore API
- Description: Minimal Bookstore API (inventory) discovered from source code. Base path is `/api` (hardcoded in the application).
- Version: 0.1.0
- Server: `http://0.0.0.0:8080/api/`

## Paths

### GET /books/health-check
- Summary: Health check
- Description: Returns 200 OK when the service is ready
- Responses:
  - 200: Service is healthy

### GET /books
- Summary: List books
- Description: Returns all books and allows filtering by category name or title via query string
- Query parameters:
  - `category` (string): Category name (matches `Category.STATIC_CATEGORIES`)
  - `title` (string): Exact title match
- Responses:
  - 200: Returns an array of `Book` objects
  - 400: Problem Details when validation fails (e.g., unknown category)

### POST /books
- Summary: Create a book
- Request body: `CreateBookDTO` (title required)
- Responses:
  - 201: Created book (`Book` response example)
  - 400: Problem Details for validation errors (missing title, invalid category)
  - 500: Problem Details for unexpected server errors

### PUT /books
- Summary: Update a book's quantity/active status
- Request body: `UpdateBookDTO` (id required)
- Responses:
  - 200: Updated `Book`
  - 400: Problem Details (missing id or invalid payload)
  - 404: Problem Details (book not found)
  - 500: Problem Details (unexpected server error)

### GET /books/{id}
- Summary: Get a book by id (path parameter)
- Path parameter:
  - `id` (string): ObjectId hex string
- Responses:
  - 200: Book found
  - 404: Problem Details (book not found)
  - 400: Problem Details (invalid or missing id)

## Components

### Schemas
- `Book`: domain model fields such as `id`, `title`, `author`, `categoryId`, `quantity`, `description`, `language`, `active`, `inactiveDate`, `publisher`, `publisherDate`.
- `CreateBookDTO`: required `title` plus optional fields `author`, `categoryId`, `quantity`, `description`, `language`, `active`, `inactiveDate`, `publisher`, `publisherDate`.
- `UpdateBookDTO`: `id`, `quantity`, `active` (id is required). Deserializes both `Id` and `id` (via `@JsonbProperty`).
- `ProblemDetails`: RFC 7807 payload with `type`, `title`, `status`, `detail`, `instance` plus optional `traceId`.

### Examples
- `BookExample`: sample book object (The Pragmatic Programmer)
- `BookArrayExample`: array containing the Book example
- `CreateBookExample`: request payload for creating a book
- `UpdateBookExample`: payload for updating quantity/active
- `ProblemCategory`: problem details when category is unknown
- `ProblemValidation`: problem details when a required field is missing
- `ProblemNotFound`: problem details for 404 cases
- `ProblemServer`: generic internal server error example

## Notes
- Error responses now use the `application/problem+json` media type.
- `/books/{id}` replaces `/books/single`; `author` filtering is not supported.
- `TraceIdFilter` attaches an `X-Trace-Id` header and MDC entry so Problem Details include a trace identifier.
