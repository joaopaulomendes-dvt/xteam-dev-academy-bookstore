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
- ⚠️ **Known issue**: an unrecognized category name returns **all** books
  instead of an empty list.

### 2. Get a Book — `GET /api/books/single?id=&name=`

- Lookup by exact title (`name`) works.
- ⚠️ **Known issue**: lookup by `id` is broken (implementation compares strings
  by reference) — for business purposes, use title lookup until fixed.
- ⚠️ **Known issue**: when nothing is found the API answers `200` with an empty
  body instead of a clear "not found".
- ⚠️ Filtering by `author` is **not available** yet (returns an error).

### 3. Create a Book — `POST /api/books`

- `title` is mandatory; the API rejects the request without it.
- Category must match one of the 6 fixed names.
- New books are active by default.
- ⚠️ **Known issue**: a request without title currently returns 404 rather than
  a validation error (400).

### 4. Update / Discontinue a Book — `PUT /api/books`

- Requires the book `id` in the payload.
- Only `quantity` and `active` can be changed.
- Setting `active = false` discontinues the book and auto-records `inactiveDate`.
- ⚠️ **Known issue (high impact)**: the update currently **fails to persist**
  due to a database write defect; treat updates as unavailable until the fix
  lands. It also reports "created" (201) rather than "updated" (200).

---

## Issue Tracker (business impact)

| # | Area | Description | Impact |
|---|------|-------------|--------|
| 1 | Update | Update does not persist (write defect) | Critical — updates lost |
| 2 | Get by ID | ID lookup never matches | High — must use title lookup |
| 3 | Create | Missing title returns 404 instead of 400 | Medium — misleading error |
| 4 | List | Unknown category returns all books | Medium — wrong results |
| 5 | Create | Unknown category name crashes the request | Medium — creates fail |
| 6 | Errors | Clients receive raw technical errors | Medium — integration friction |
| 7 | Author | No author filtering/management | Low — planned evolution |
