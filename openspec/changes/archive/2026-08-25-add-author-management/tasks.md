# Tasks — add-author-management

## 1. Model & persistence

- [x] 1.1 `Author` model POJO (id, name, birthDate, nationality, email, active, createdAt, updatedAt)
- [x] 1.2 `AuthorService` with shared `MongoClient`: createAuthor, getAuthor, listAuthors (active only), deleteAuthor (soft)
- [x] 1.3 `Book.authorId` field + persistence (create stores it; reads map it)

## 2. API

- [x] 2.1 `CreateAuthorDTO`; `AuthorController` at `/api/authors`: POST (201/400 — `name` required, ≤ 255 chars per FEAT-010), GET (200), GET /{id} (200/404), DELETE /{id} (204/404)
- [x] 2.2 Register `AuthorController` in `BookstoreApp`
- [x] 2.3 `CreateBookDTO.authorId`; `BookController.listBook` accepts `?authorId=` combined with `?category=`
- [x] 2.4 `/books/single?author={id}` returns a matching book via the `authorId` relation (200) or 404 — resolves the legacy TODO

## 3. Tests

- [x] 3.1 `AuthorControllerTest`: create ok/blank name/name > 255 (boundary 255 ok); list; get ok/unknown; delete ok/unknown
- [x] 3.2 `AuthorServiceTest`: create sets timestamps/active; list filters active; get by id/unknown; soft-delete flags + updates timestamp
- [x] 3.3 Extend book tests: `authorId` on create; list combined filter; single by author name found/not found
- [x] 3.4 `mvn verify` green with coverage gate ≥70%

## 4. Documentation & release

- [x] 4.1 `docs/openapi.yaml`: authors paths, Author schemas, `authorId` params/fields
- [x] 4.2 `docs/FUNCTIONAL.md`: author operations + book-by-author filtering rules
- [x] 4.3 `docs/TECHNICAL.md`: new components; author-filter gap resolved; FEAT-010 noted
- [x] 4.4 `README.MD` endpoints table update
- [x] 4.5 `docs/CHANGELOG-feat-010.md` (PR-style: spec, tasks, QA checklist)
- [x] 4.6 Archive OpenSpec change; commit milestone 3
