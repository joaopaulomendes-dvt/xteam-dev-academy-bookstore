# Bookstore API — OpenAPI (converted to Markdown)

This document is a Markdown conversion of docs/openapi.yaml (OpenAPI 3.1) discovered from the codebase. It documents the API surface, parameters, request/response shapes and examples.

## Info

- Title: Bookstore API
- Description: Minimal Bookstore API (inventory) discovered from source code. Base path is `/api` (hardcoded in the application).
- Version: 0.1.0

## Servers

- `http://0.0.0.0:8080/api/`

## Paths

### GET /books/health

- Summary: Health check
- Description: Returns 200 OK when the service is up.
- Responses:
  - 200: Service is healthy

### GET /books

- Summary: List books
- Description: Returns a list of books. Optional `category` query parameter filters by category name.
- Parameters:
  - `category` (query, string): Category name to filter the list (matches Category.STATIC_CATEGORIES)
- Responses:
  - 200: Array of `Book`
    - Content-type: application/json
    - Example (named `sample`): an array with a single book (BookArrayExample)

Example response (from examples):

```json
[
  {
    "id": "610c0f9f1a2b3c4d5e6f7890",
    "title": "The Pragmatic Programmer",
    "author": "Andrew Hunt",
    "categoryId": 1,
    "quantity": 10,
    "description": "A pragmatic approach to programming best practices.",
    "language": "en",
    "active": true,
    "inactiveDate": null,
    "publisher": "Addison-Wesley",
    "publisherDate": "1999-10-20T00:00:00Z"
  }
]
```

### POST /books

- Summary: Create a book
- Request body (application/json): `CreateBookDTO` (required)
  - Required fields: `title`
- Responses:
  - 201: Book created — returns a `Book` object
    - Example: `BookExample`
  - 400: Bad request (for example, missing required fields such as title)
    - Content-type: application/json
    - Schema: `ErrorResponse`
    - Example: `ErrorMissingTitle`
  - 404: Not found (legacy behavior in controller for missing title)
  - 500: Server error
    - Schema: `ErrorResponse`
    - Example: `ErrorServer`

Example create payload (CreateBookExample):

```json
{
  "title": "The Pragmatic Programmer",
  "author": "Andrew Hunt",
  "categoryId": "programming",
  "quantity": 10,
  "description": "A pragmatic approach to programming best practices.",
  "language": "en",
  "active": true,
  "inactiveDate": null,
  "publisher": "Addison-Wesley",
  "publisherDate": "1999-10-20T00:00:00Z"
}
```

Example created response (BookExample):

```json
{
  "id": "610c0f9f1a2b3c4d5e6f7890",
  "title": "The Pragmatic Programmer",
  "author": "Andrew Hunt",
  "categoryId": 1,
  "quantity": 10,
  "description": "A pragmatic approach to programming best practices.",
  "language": "en",
  "active": true,
  "inactiveDate": null,
  "publisher": "Addison-Wesley",
  "publisherDate": "1999-10-20T00:00:00Z"
}
```

### PUT /books

- Summary: Update (upsert) a book
- Description: Updates an existing book when `Id` is provided. If `Id` is missing the controller returns 404.
- Request body (application/json): `UpdateBookDTO` (required)
  - Fields: `Id` (string), `quantity` (integer), `active` (boolean)
- Responses:
  - 201: Book updated/created — returns a `Book` object
    - Example: `BookExample` (upserted)
  - 400: Bad request (invalid payload)
    - Schema: `ErrorResponse`
    - Example: `ErrorInvalidPayload`
  - 404: Id not provided (controller returns 404)
  - 500: Server error
    - Schema: `ErrorResponse`

Example update payload (UpdateBookExample):

```json
{
  "Id": "610c0f9f1a2b3c4d5e6f7890",
  "quantity": 5,
  "active": true
}
```

Example upserted response (BookExample): same as create example above.

### GET /books/single

- Summary: Get a single book
- Description: Returns a single book by `id` or by `name`. The controller accepts query parameters `id` and `name`.
  - Warning: the `author` query parameter is NOT IMPLEMENTED and will cause the server to throw a runtime exception (500). Do NOT pass `author`.
- Parameters:
  - `id` (query, string): Book id (hex string)
  - `name` (query, string): Book title
  - `author` (query, string): NOT IMPLEMENTED (throws 500)
- Responses:
  - 200: Book found (may be `null` in current implementation if not found)
    - Content-type: application/json
    - Schema: `Book` or `null`
    - Examples:
      - `found`: `BookExample`
      - `notFound`: `null`
  - 500: Server error (for example, when author query param is provided)
    - Schema: `ErrorResponse`
    - Example: `ErrorServer`

Example successful response (BookExample): see BookExample above.

## Components

### Schemas

- Book (object)
  - id: string — ObjectId hex string
  - title: string
  - author: string
  - categoryId: integer
  - quantity: integer
  - description: string
  - language: string
  - active: boolean (default: true)
  - inactiveDate: string (format: date-time)
  - publisher: string
  - publisherDate: string (format: date-time)

- CreateBookDTO (object)
  - title: string (required)
  - author: string
  - categoryId: string (category name, the service maps this to internal category id)
  - quantity: integer
  - description: string
  - language: string
  - active: boolean (default: true)
  - inactiveDate: string (date-time)
  - publisher: string
  - publisherDate: string (date-time)

- UpdateBookDTO (object)
  - Id: string (note: capitalized property name)
  - quantity: integer
  - active: boolean

- ErrorResponse (object)
  - message: string
  - code: integer

### Examples (defined in original spec)

- BookExample

```json
{
  "id": "610c0f9f1a2b3c4d5e6f7890",
  "title": "The Pragmatic Programmer",
  "author": "Andrew Hunt",
  "categoryId": 1,
  "quantity": 10,
  "description": "A pragmatic approach to programming best practices.",
  "language": "en",
  "active": true,
  "inactiveDate": null,
  "publisher": "Addison-Wesley",
  "publisherDate": "1999-10-20T00:00:00Z"
}
```

- BookArrayExample: an array containing the BookExample (see GET /books sample)

- CreateBookExample (payload for POST /books)

```json
{
  "title": "The Pragmatic Programmer",
  "author": "Andrew Hunt",
  "categoryId": "programming",
  "quantity": 10,
  "description": "A pragmatic approach to programming best practices.",
  "language": "en",
  "active": true,
  "inactiveDate": null,
  "publisher": "Addison-Wesley",
  "publisherDate": "1999-10-20T00:00:00Z"
}
```

- UpdateBookExample

```json
{
  "Id": "610c0f9f1a2b3c4d5e6f7890",
  "quantity": 5,
  "active": true
}
```

- ErrorMissingTitle

```json
{
  "message": "Validation failed: title is required",
  "code": 400
}
```

- ErrorInvalidPayload

```json
{
  "message": "Invalid payload: unable to parse request body",
  "code": 400
}
```

- ErrorServer

```json
{
  "message": "Internal server error",
  "code": 500
}
```

## Notes and discrepancies discovered in code

- The controller returns HTTP 404 when POST body misses `title` — the more appropriate code is 400 (Bad Request).
- GET /books/single supports `author` query param in signature but throws a RuntimeException if provided (not implemented).
- BookService.getBook compares id strings with `==` (reference equality) which is a bug. This can cause id lookups to fail.
- Filtering and lookups in the service are performed in-memory after retrieving all documents from MongoDB. This may not scale and is inefficient.

If you want, I can also:

- Generate a table of endpoints with method, path, summary, and canonical example curl commands.
- Produce a cleaned-up OpenAPI.md with link anchors and a table of contents.
