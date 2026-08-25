# Design — add-author-management

## Context

Stabilized M2 codebase: Jersey/Grizzly, `BookService` with shared `MongoClient` from `MONGO_URI`,
mock-injectable package-private constructors, `ErrorResponse {"message"}` error envelope, tests
with Mockito-mocked Mongo types. No DI framework; controllers registered explicitly in
`BookstoreApp`.

Source requirement: `FEAT-010.md` (Product Requirement — Approved for Development).

## Goals / Non-Goals

- Goals: Author entity + CRUD with soft-delete (`active=false` + `deletedAt`), optional
  `Book.authorId` link, book filtering by author (list by `authorId`, single by author id),
  tests + docs keeping the M2 quality gate.
- Non-Goals: author update endpoint (not required by FEAT-010; may follow), validating that
  `authorId` references an existing author at book create (spec allows dangling refs), migrating
  legacy `author` strings to entities, pagination.

## Decisions

| # | Decision | Rationale | Alternatives considered |
|---|----------|-----------|-------------------------|
| D1 | Separate `AuthorService` mirroring `BookService` structure (shared client, test constructor) | Consistency with M2 patterns; no framework introduced | Merge into BookService (mixed concerns) |
| D2 | Soft-delete = `active=false` + `deletedAt=now` + `updatedAt` refresh; record preserved | FEAT-010 explicit; keeps book links intact | Hard delete (breaks history) |
| D3 | `Book.authorId` optional `String` (ObjectId hex); legacy `author` string kept | Backward compatible; no data migration | Migrate author strings to ids (out of scope) |
| D4 | List filter: single MongoDB query combining `categoryId` + `authorId` | One round-trip; reuses M2 query-push pattern | Two queries then intersect |
| D5 | `/books/single?author={id}` queries the `authorId` relation (first match) | Resolves the legacy TODO on the new author–book relation | Query the legacy `author` string (keeps the old coupling) |
| D6 | Invalid/unknown author id on GET/DELETE → 404 (no 400/404 split) | Minimal contract; ObjectId validity treated as lookup miss | 400 for malformed ids (split hairs) |
| D7 | `GET /authors` returns only active authors, no pagination | FEAT-010 scope | Include inactive with flag (not requested) |
| D8 | Author `name` validated in controller: blank or > 255 chars → 400 (255 exactly accepted) | FEAT-010 schema rule; single validation point, no extra dependency | Bean Validation (new dependency) |

## Risks / Trade-offs

- Dangling `authorId` references allowed at create (documented; QA checklist covers it).
- Duplicate author names allowed (no uniqueness in FEAT-010 schema) — documented edge case.

## Migration Plan

Feature branch `feat/feat-010-author-management` stacked on `refactor/milestone-2`. No data
migration; `authors` collection is created on first insert.

## Open Questions

None blocking.
