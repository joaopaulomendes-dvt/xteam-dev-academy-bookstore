# Functional Documentation

This document captures business rules, domain logic, and endpoint expectations for the Bookstore API so Product Owners can understand behaviour.

**Base URL** (hardcoded by the application): `http://0.0.0.0:8080/api`

## Core resources
- **Book**: Inventory item with metadata such as title, author, category, quantity, publisher, etc.
- **Category**: Static list defined in code (`Category.STATIC_CATEGORIES`) and seeded into MongoDB. Category names are used by clients, while integers are stored internally.

## Primary endpoints

- **GET /api/books/health-check**
  - Health probe that returns 200 when the service is running.

- **GET /api/books**
  - Lists books in the database.
  - Supports query parameters:
    - `category`: category name (case-insensitive) — invalid names now result in RFC 7807 Problem Details (400 Bad Request).
    - `title`: exact title match; when provided only books with that title are returned.
  - Filtering is performed directly in MongoDB via query filters (not in-memory), so the results align with the requested criteria.

- **GET /api/books/{id}**
  - Retrieves a single book by its ObjectId hex string.
  - Returns 404 Problem Details when the book cannot be found.

- **POST /api/books**
  - Creates a new book using `CreateBookDTO` payload. The `title` field is required; other fields are optional.
  - On success returns 201 plus the created `Book` object.
  - Validation failures (missing title, invalid category name) now yield RFC 7807 Problem Details with `status=400`.

- **PUT /api/books**
  - Updates a book's `quantity` and `active` flag via `UpdateBookDTO`. The DTO accepts both `id` and legacy `Id` JSON, so existing clients continue to work.
  - Returns 200 with the updated `Book`. If the supplied id is missing or the book is not found the API returns Problem Details (400 or 404 respectively).
  - Deactivating a book (setting `active=false`) also updates `inactiveDate` to the current timestamp.

## Domain logic & rules

- **Category validation**
  - Category names are matched against `Category.STATIC_CATEGORIES`. Invalid names are rejected immediately with a 400 Bad Request Problem Details payload.
  - Categories must match both the code list and the seeded MongoDB data.

- **Create vs update**
  - `createBook` always generates a new ObjectId, stores the full document, and returns the inserted record.
  - `updateBook` uses MongoDB's `findOneAndUpdate` with `$set` for `quantity`, `active`, and `inactiveDate`. It returns 404 if the document is absent.

- **Read behaviour & performance**
  - The service now uses MongoDB filters (`Filters.eq`) for category, title, and id lookups, avoiding the earlier in-memory scans.
  - A shared `MongoClient` (via `MongoConnection`) is kept for the lifetime of the application.

- **Error reporting & traceability**
  - All error responses are RFC 7807 Problem Details instances (`application/problem+json`). They include `type`, `title`, `status`, `detail`, `instance`, and a `traceId` injected by `TraceIdFilter` (also emitted via the `X-Trace-Id` response header).

## Edge cases and quirks

- Movie-level filtering: invalid `category` names now return 400 rather than silently returning the full list.
- Missing body/title or id fields return Problem Details with descriptive messages so clients can adapt.
- The `author` query parameter was removed; clients should rely on `title` or the new `/books/{id}` endpoint.
- Books marked inactive automatically gain `inactiveDate`, preventing silent soft-delete issues.

## Acceptance criteria (Product Owner view)

1. All endpoints should return structured JSON. Success responses use standard media types (`application/json`) and errors use `application/problem+json` with RFC 7807 fields.
2. GET `/api/books` accepts `category` and `title` filters (400 for invalid category, 200 otherwise).
3. GET `/api/books/{id}` returns 200 when found, 404 Problem Details when missing.
4. POST `/api/books` demands `title` and returns the created book (201); validation issues return 400 Problem Details.
5. PUT `/api/books` updates `quantity` and `active`; missing `id` or missing book yields Problem Details (400/404).

## Suggested improvements under evaluation

1. Expand `BookControllerTest` coverage to include 400 and 404 flows so regression is obvious.
2. Consider moving category metadata into MongoDB for a single source of truth once larger data migration is feasible.
3. Introduce Swagger UI/Redoc in non-production environments for easier spec consumption.

## Examples

- **Create request**
  ```json
  {
    "title": "The Pragmatic Programmer",
    "author": "Andrew Hunt",
    "categoryId": "programming",
    "quantity": 10
  }
  ```
- **Create success response**
  ```json
  {
    "id": "610c0f9f1a2b3c4d5e6f7890",
    "title": "The Pragmatic Programmer",
    "author": "Andrew Hunt",
    "categoryId": 1,
    "quantity": 10,
    "active": true
  }
  ```
- **Problem Details sample**
  ```json
  {
    "type": "about:blank",
    "title": "Bad Request",
    "status": 400,
    "detail": "Title is required",
    "instance": "/books",
    "traceId": "abc-123"
  }
  ```
