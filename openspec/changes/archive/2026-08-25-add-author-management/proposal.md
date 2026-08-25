## Why

The Product Owner approved FEAT-010 (Book Author Management System): authors are currently a plain
string field on books — no profiles, no de-duplication, no way to manage author metadata, and book
filtering by author is not implemented (the legacy TODO in `BookController`, documented as a known
limitation in `docs/FUNCTIONAL.md`). With the solution stabilized in Milestone 2, the
catalog can now evolve to treat authors as first-class entities.

## What Changes

- New `Author` entity (MongoDB `authors` collection): `name` (required, max 255), `birthDate`,
  `nationality`, `email`, `active`, `createdAt`, `updatedAt`.
- New REST endpoints under `/api/authors`: create (201/400 — `name` required, max 255 chars per
  FEAT-010), list active (200), get by id (200/404), soft-delete (204/404) — soft-delete sets
  `active=false`, records `deletedAt` and refreshes `updatedAt`.
- Books gain an optional `authorId` reference (1-N Author→Books); the legacy `author` string field
  is preserved for backward compatibility.
- Book filtering by author: `GET /api/books?authorId={id}` (combinable with `?category=`) and
  `GET /api/books/single?author={id}` — resolving the legacy TODO.

## Capabilities

### New Capabilities
- `author-management` — author entity lifecycle and book-by-author filtering.

### Modified Capabilities
- `book-inventory` — list/get gain author filters; create accepts `authorId`.

## Impact

- Files: new `Author.java`, `AuthorService.java`, `AuthorController.java`, `CreateAuthorDTO.java`;
  modified `Book.java`, `CreateBookDTO.java`, `BookService.java`, `BookController.java`,
  `BookstoreApp.java`; tests for all of the above; docs (`openapi.yaml`, `FUNCTIONAL.md`,
  `TECHNICAL.md`, `README.MD`, `docs/CHANGELOG-feat-010.md`).
- Compatibility: additive — existing endpoints and payloads unchanged; `authorId` optional.
- Data: no migration required; books without `authorId` keep working (authorId null).
