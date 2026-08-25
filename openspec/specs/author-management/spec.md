# author-management Specification

## Purpose
Author management capability: authors as first-class entities with profiles, soft deletion, and
book-to-author linking with filtering.

## Requirements

### Requirement: Create an author
The system SHALL create an author profile when a non-blank name of at most 255 characters is
provided.

#### Scenario: Create successfully
- **WHEN** a client posts `{"name":"Kent Beck", ...}` to `/api/authors`
- **THEN** the author is persisted with a generated id, `active=true`, `createdAt`/`updatedAt` set,
  and returned with status 201

#### Scenario: Reject missing name
- **WHEN** the payload has no `name` (or blank)
- **THEN** status 400 with a structured error body, nothing persisted

#### Scenario: Reject overly long name
- **WHEN** the payload `name` exceeds 255 characters
- **THEN** status 400 with a structured error body, nothing persisted

### Requirement: List authors
The system SHALL return all active authors.

#### Scenario: Soft-deleted excluded
- **WHEN** a client calls `GET /api/authors`
- **THEN** only authors with `active=true` are returned, status 200

### Requirement: Get an author
The system SHALL retrieve a single author by identifier.

#### Scenario: Found
- **WHEN** a client calls `GET /api/authors/{id}` for an existing author
- **THEN** the author is returned with status 200

#### Scenario: Not found
- **WHEN** the id is unknown or invalid
- **THEN** status 404 with a structured error body

### Requirement: Soft-delete an author
The system SHALL soft-delete an author, preserving the record and book links.

#### Scenario: Delete successfully
- **WHEN** a client calls `DELETE /api/authors/{id}` for an existing author
- **THEN** the author is marked `active=false`, `deletedAt` recorded and `updatedAt` refreshed,
  status 204, and the author
  disappears from `GET /api/authors`

#### Scenario: Delete unknown author
- **WHEN** the id is unknown or invalid
- **THEN** status 404 with a structured error body

#### Scenario: Books unaffected
- **WHEN** an author linked to books is soft-deleted
- **THEN** those books remain unchanged and retrievable
