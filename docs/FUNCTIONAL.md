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

- Without `category`: returns every book regardless of status.
- With a valid category name: returns only books of that category.
- With an unrecognized category name: returns an **empty** list (never the full catalog).

### 2. Get a Book — `GET /api/books/single?id=&name=`

- Lookup works by exact title (`name`) and by `id`.
- When nothing is found the API answers `404` with a clear message.
- Filtering by `author` is **not available** yet (answers `400` with a clear message).

### 3. Create a Book — `POST /api/books`

- `title` is mandatory; a request without it is rejected with a validation error (400).
- Category must match one of the 6 fixed names; an unknown name creates the book
  with no category assigned.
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
| 7 | Author | No author filtering/management | Planned — FEAT-010 (M3) |
