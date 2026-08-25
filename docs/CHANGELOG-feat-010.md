# PR: FEAT-010 — Book Author Management System

**Branch**: `feat/feat-010-author-management` → `refactor/milestone-2`
**Type**: New Feature · **Priority**: High
**Spec**: `FEAT-010.md` (Product Requirement — Approved for Development)
**Change (OpenSpec)**: `add-author-management`

---

## Summary

Authors become first-class entities. Previously a plain string on `Book`, authors now have a
dedicated model and `authors` MongoDB collection, REST endpoints with soft-delete, and books can
reference an author via an optional `authorId` (1-N), enabling filtering by author.

---

## Feature Specification

### Author Schema

```json
{
  "id": "String (ObjectId hex)",
  "name": "String (required, max 255)",
  "birthDate": "Date (optional)",
  "nationality": "String (optional)",
  "email": "String (optional)",
  "active": "Boolean (default true)",
  "createdAt": "Date (auto)",
  "updatedAt": "Date (auto)",
  "deletedAt": "Date (auto on soft-delete, else null)"
}
```

### New Endpoints

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/authors` | Create author (201/400) |
| `GET` | `/api/authors` | List active authors (soft-deleted excluded) |
| `GET` | `/api/authors/{id}` | Get author (200/404) |
| `DELETE` | `/api/authors/{id}` | Soft-delete author (204/404) |

### Extended Endpoints

| Method | Path | Change |
|--------|------|--------|
| `GET` | `/api/books?authorId={id}` | Filter books by author (combinable with `?category=`) |
| `GET` | `/api/books/single?author={id}` | Get a book by author id via the `authorId` relation (resolves legacy TODO) |
| `POST` | `/api/books` | Accepts optional `authorId` linking to an author |

---

## Implementation Tasks

- [x] `Author` model POJO with full schema + Javadoc
- [x] `AuthorService`: createAuthor, listAuthors (active only), getAuthor, deleteAuthor (soft)
- [x] `AuthorController` at `/api/authors` with validation + structured errors
- [x] `CreateAuthorDTO` request payload
- [x] `Book.authorId` field persisted and echoed; legacy `author` string retained
- [x] `BookService.getBookList(category, authorId)` — single combined MongoDB query
- [x] `BookService.getBook(id, name, author)` — author-name lookup
- [x] `BookstoreApp` registers `AuthorController`
- [x] Tests: `AuthorControllerTest` (10), `AuthorServiceTest` (9), extended book tests
- [x] Docs updated: `openapi.yaml` (v0.2.0 + Authors), `FUNCTIONAL.md`, `TECHNICAL.md`, `README.MD`

---

## Technical Design Decisions

| Decision | Rationale |
|----------|-----------|
| Soft-delete via `active=false` + `deletedAt` (+ `updatedAt` refresh) | Preserves history with an explicit deletion timestamp; linked books unaffected |
| `authorId` optional on Book | Backward compatible; no data migration |
| Legacy `author` string kept | Existing clients keep working |
| Combined query (categoryId + authorId) | One DB round-trip, reuses M2 pattern |
| Dangling `authorId` allowed at create | Not required by spec; documented edge case |
| Invalid/unknown author id → 404 | Minimal contract |

---

## Test Summary

| Class | Tests |
|-------|-------|
| `AuthorControllerTest` | 11 |
| `AuthorServiceTest` | 9 |
| `BookControllerTest` | 19 |
| `BookServiceTest` | 28 |
| **Total (unit)** | **67** |

**Coverage**: 89% line (465/519), 83% branch (111/134) — JaCoCo gate ≥70% enforced (`mvn verify`).
**Integration**: `BookstoreIT` 5/5 green (Testcontainers, `BOOKSTORE_IT=1`).

---

## QA Checklist

### Author endpoints

- [ ] `POST /api/authors` valid name → 201, id + timestamps set, `active=true`, `deletedAt=null`
- [ ] `POST /api/authors` without/blank name → 400 RFC 7807 problem (`application/problem+json`, `detail`: "Author 'name' is required.")
- [ ] `GET /api/authors` → only active authors
- [ ] `GET /api/authors/{id}` valid → 200 with profile
- [ ] `GET /api/authors/{id}` unknown/invalid → 404
- [ ] `DELETE /api/authors/{id}` valid → 204; `GET /api/authors/{id}` still 200 with `active=false` and `deletedAt` set; author absent from `GET /api/authors`
- [ ] `DELETE /api/authors/{id}` unknown/invalid → 404
- [ ] After soft-delete, books linked to the author remain retrievable

### Book filtering & linking

- [ ] `GET /api/books?authorId={id}` → only that author's books
- [ ] `GET /api/books?authorId={id}&category=Programming` → both filters
- [ ] `GET /api/books?authorId={unknown}` → empty list
- [ ] `GET /api/books/single?author={id}` → 200 with a book linked to that author id
- [ ] `POST /api/books` with `authorId` → created book echoes `authorId`
- [ ] `POST /api/books` without `authorId` → created normally (backward compat)

### Regression (M2 behavior preserved)

- [ ] `GET /api/books/health` → 200
- [ ] `GET /api/books` → all books
- [ ] `GET /api/books?category=Programming` → category filter, unknown → empty
- [ ] `POST /api/books` without title → 400
- [ ] `PUT /api/books` without id → 400; unknown book → 404; valid → 200 persists
- [ ] All 59 unit tests pass (`mvn verify`)

### Edge cases

- [ ] Duplicate author names allowed (no uniqueness)
- [ ] Name of exactly 255 chars → 201 (boundary); 256 chars → 400 (FEAT-010 schema rule)
- [ ] `authorId` pointing to non-existent author accepted (dangling reference)

---

## How to Test Locally

```bash
docker-compose up -d

AUTHOR=$(curl -s -X POST http://localhost:8080/api/authors \
  -H "Content-Type: application/json" \
  -d '{"name":"Kent Beck","nationality":"American","email":"kent@example.com"}')
echo "$AUTHOR"
AUTHOR_ID=507f1f77bcf86cd799439022   # from response

curl -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d "{\"title\":\"TDD\",\"author\":\"Kent Beck\",\"authorId\":\"$AUTHOR_ID\",\"categoryId\":\"Programming\",\"quantity\":2}"

curl "http://localhost:8080/api/books?authorId=$AUTHOR_ID"
curl -X DELETE "http://localhost:8080/api/authors/$AUTHOR_ID" -i   # 204
```
