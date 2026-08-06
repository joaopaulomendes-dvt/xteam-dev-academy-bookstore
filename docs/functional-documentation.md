# Functional Documentation

This document describes business rules, domain logic, and core operations of the Bookstore API for Product Owners and stakeholders.

Base URL (hardcoded in application):

- http://0.0.0.0:8080/api

Core resources:

- Book: represents an inventory item in the bookstore.
- Category: logical category (static mapping embedded in code and seeded in Mongo init script).

Primary Endpoints (discovered from code)

- GET /api/books/health
  - Purpose: health check that returns 200 OK when service is up.

- GET /api/books
  - Purpose: list books.
  - Query parameters:
    - category (optional): category name string (e.g. "Programming"). When provided the service attempts to map it to an internal category id and returns only books belonging to that category. If the category cannot be mapped the API returns the full list.
  - Behavior:
    - The service retrieves all books from MongoDB and applies the category filter in-memory.
    - If category query param is missing, the full list of books is returned.

- GET /api/books/single
  - Purpose: return a single book by id or by name.
  - Query parameters:
    - id (optional): book id (ObjectId hex string)
    - name (optional): book title
    - author (optional): NOT IMPLEMENTED — if provided the controller throws a RuntimeException (results in a 500 server error). Do not call with author.
  - Behavior:
    - If name is provided the service searches the in-memory list for a book with matching title and returns the first match.
    - If id is provided the service searches the in-memory list and returns the first book with matching id. (Note: current code compares strings with == which is a bug — see technical debt.)
    - If both are provided, name lookup runs first then id lookup may override the result.

- POST /api/books
  - Purpose: create a new book (the controller calls an upsert method with null id).
  - Request body: CreateBookDTO (JSON). Title is required by the controller.
    - Fields: title (string, required), author (string), categoryId (string category name), quantity (int), description, language, active (bool), inactiveDate (date), publisher, publisherDate (date).
  - Responses:
    - 201 Created: book created; returns the created Book object.
    - 400/404 (current code returns 404 when title is missing) — in current implementation the controller returns 404 if title is null. This is a functional quirk: missing required field currently yields 404 instead of 400.

- PUT /api/books
  - Purpose: update (upsert) a book. Controller uses UpdateBookDTO and calls same upsert method.
  - Request body: UpdateBookDTO { Id (string), quantity (int), active (bool) }
  - Behavior:
    - If Id is present: controller calls upsertBook with Id and updates quantity/active (it expects Id to perform update). When active is set to false the service sets inactiveDate to current date.
    - If Id is missing: controller returns 404 (not found).
    - The upsert implementation distinguishes create vs update by whether id param is null. For create it inserts a full document; for update it only sets quantity, active and inactiveDate.

Domain rules and business logic

- Category validation
  - The service maps category name strings (from CreateBookDTO.categoryId) to an integer categoryId by checking Category.STATIC_CATEGORIES. If a provided category name is not found, validateCategory returns null and the upsert does not set categoryId.
  - Categories are defined in code (Category.STATIC_CATEGORIES) and also seeded in mongo-init/01-init-bookstore.js. The code expects the two to match.

- Create vs Update (Upsert)
  - Create (id == null): a new ObjectId is generated, and a document with all provided fields is inserted into MongoDB.
  - Update (id provided): only quantity, active and inactiveDate are written to the DB ($set). Other fields are ignored during update.
  - If an update sets active = false, the service records inactiveDate = now (overwriting any provided date).

- Read behavior
  - All list and single read operations call listBooks(), which streams/copies all documents from Mongo and maps documents to Book objects.
  - Filtering by category or name is performed in-memory by scanning the full list of books rather than with a DB query filter.

Edge cases and current quirks (important for Product Owner)

- Missing required fields: Controller returns 404 when POST request lacks title (should be 400). Behavior visible to clients: create fails with 404 for validation error.
- Unsupported author filter on /single: passing author causes a 500 runtime exception.
- getBook by id uses reference equality (==) to compare strings; this may break id lookup and cause unexpected null returns even when the document exists.
- Category lookup behavior: if category name can't be mapped, code returns the full list rather than an empty list or a validation error. This can be surprising to callers expecting an empty response.
- No authentication: endpoints are publicly accessible.

Acceptance criteria (suggested for Product Owner)

1. GET /api/books returns array of Book; supports optional category filter by name; category filter returns only books in that category (case-insensitive match desirable).
2. GET /api/books/single returns a single Book given id OR name. If not found, returns 404 (or 200 with null — define and standardize). Do NOT accept author until implemented.
3. POST /api/books with valid payload and title -> 201 Created and created Book returned. Validation errors -> 400 with error body explaining missing/invalid fields.
4. PUT /api/books with UpdateBookDTO.Id -> 200 or 204 or 201 (decide status) for successful update; missing Id -> 400 (validation error) not 404.
5. Category names are validated against canonical list; if invalid, return 400 (client error) and do not silently return unfiltered list.

Suggested immediate improvements (functionality for PO to prioritize)

1. Fix id equality bug in getBook so that string equality uses .equals — this is critical for correct reads by id.
2. Change POST/PUT validation responses to return 400 with descriptive ErrorResponse bodies.
3. Implement author filter or remove the query param documentation for /single to avoid clients passing it.
4. Perform category and name filtering at the DB level instead of loading all books into memory — improves performance for larger datasets.
5. Add basic input validation and explicit error responses (400) for invalid payloads.

Examples (aligned with OpenAPI examples)

- Create payload (POST /api/books)
  - { "title": "The Pragmatic Programmer", "author": "Andrew Hunt", "categoryId": "programming", "quantity": 10 }

- Created response (201)
  - { "id": "610c0f9f1a2b3c4d5e6f7890", "title": "The Pragmatic Programmer", "author": "Andrew Hunt", "categoryId": 6, "quantity": 10, "active": true }

Business decisions for PO

- Decide canonical HTTP status codes for create/update (currently controller uses 201 for both create and update).
- Decide whether GET /single should return 404 or 200+null when book is not found — choose one for API consistency.
- Decide how category names should be treated (case sensitivity) and whether new categories can be created via API or must remain a static seeded list.

End of functional documentation.
