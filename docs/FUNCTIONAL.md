# Bookstore API — Functional Documentation

**Audience**: Product Owners, Business Managers
**Version**: 0.1.0 (legacy baseline — Milestone 1)
**Last Updated**: 2026-08-25

---

## Overview

The Bookstore API manages the book inventory of a bookstore. It is integrated by a
web application via HTTP calls and supports four core operations:

- **Create** a book
- **Update** a book (stock quantity / availability)
- **Get** a single book
- **List** books

---

## Business Concepts

### Book

A **Book** is the core entity. Attributes:

| Attribute | Description | Required |
|-----------|-------------|----------|
| Title | The name of the book | Yes |
| Author | Free-text author name | No |
| Category | One of 6 fixed categories (see below) | No |
| Quantity | Copies in stock | No (defaults to 0) |
| Description | Short description | No |
| Language | Book language | No |
| Active | Whether the book is available | No (defaults to true) |
| Inactive Date | When the book was discontinued | Auto-set on discontinue |
| Publisher | Publisher name | No |
| Publisher Date | Original publication date | No |

### Categories

Fixed set — new categories require a code change:

| ID | Name |
|----|------|
| 1 | Fiction |
| 2 | Non-Fiction |
| 3 | Science |
| 4 | Biography |
| 5 | Children |
| 6 | Programming |

> ⚠️ In create/update payloads the field is called `categoryId` but it must
> contain the category **name** (e.g. `"Programming"`).

### Book Lifecycle

```
[Created] → [Active] ⇄ (quantity updates) → [Discontinued]
```

A book is **discontinued** by setting `active = false`; the system then records
the current date as `inactiveDate`. Discontinued books remain stored.

---

## Operations & Business Rules

### 1. List Books — `GET /api/books?category=`

- Without filters: returns every book regardless of status.
- With a valid category name: returns only books of that category.
- With an unrecognized category name: returns an **empty** list (never the full catalog).
- With `authorId`: returns only books linked to that author profile; combinable with `category`.

### 2. Get a Book — `GET /api/books/single?id=&name=&author=`

- Lookup works by exact title (`name`), by `id`, and by author (`author` takes an
  **author id** and matches the book-author link).
- When nothing is found the API answers `404` with a clear message.

### 3. Create a Book — `POST /api/books`

- `title` is mandatory; a request without it is rejected with a validation error (400).
- Category must match one of the 6 fixed names; an unknown name creates the book
  with no category assigned.
- An optional `authorId` links the book to an author profile (books without it keep working).
- New books are active by default.

### 4. Update / Discontinue a Book — `PUT /api/books`

- Requires the book `id` in the payload (400 when missing) plus **at least one** of
  `quantity`/`active` (400 when neither is sent).
- Only `quantity` and `active` can be changed, and **only the fields sent are changed** —
  omitted fields keep their current values (true partial update).
- Setting `active = false` discontinues the book and auto-records `inactiveDate`.
  Reactivating (`active = true`) does not erase the discontinuation date.
- Updating an unknown book answers 404.

---

## Issue Tracker (business impact)

| # | Area | Description | Impact |
|---|------|-------------|--------|
| 1 | Update | ~~Update does not persist~~ **FIXED (M2)** — changes persist, returns 200 | Resolved |
| 2 | Get by ID | ~~ID lookup never matches~~ **FIXED (M2)** — direct id query | Resolved |
| 3 | Create | ~~Missing title returns 404~~ **FIXED (M2)** — returns 400 | Resolved |
| 4 | List | ~~Unknown category returns all books~~ **FIXED (M2)** — returns empty list | Resolved |
| 5 | Create | ~~Unknown category name crashes~~ **FIXED (M2)** — creates with no category | Resolved |
| 6 | Errors | ~~Raw technical errors~~ **FIXED (M2)** — RFC 7807 problem-details for all failures incl. unexpected ones | Resolved |
| 7 | Author | ~~No author filtering/management~~ **SHIPPED (M3/FEAT-010)** — author profiles + book filtering | Resolved |

---

## 5. Author Operations (FEAT-010)

### 5.1 Create an Author — `POST /api/authors`

- `name` is mandatory (400 when missing) and limited to **255 characters** (400 beyond that).
- Optional: `birthDate`, `nationality`, `email`.
- New authors are active; `createdAt`/`updatedAt` are set automatically.

### 5.2 List Authors — `GET /api/authors`

- Returns only active authors (soft-deleted excluded).

### 5.3 Get an Author — `GET /api/authors/{id}`

- 200 with the profile; 404 when unknown.

### 5.4 Soft-Delete an Author — `DELETE /api/authors/{id}`

- Marks the author inactive, records the deletion date (`deletedAt`) and refreshes
  `updatedAt`; the record is preserved.
- The author disappears from listings; linked books are unaffected.

### 5.5 Filter Books by Author

- `GET /api/books?authorId={id}` — books linked to that author (combinable with `?category=`).
- `GET /api/books/single?author={id}` — a book linked to that author id.

> **Note**: duplicate author names are allowed; `authorId` at book create is not validated
> against existing authors (dangling references possible).
