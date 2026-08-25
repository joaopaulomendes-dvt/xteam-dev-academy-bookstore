# Hackathon Bookstore — Executed Workflow (Reference Solution)

> This document correlates, in a didactic way, the workflow planned in
> [`hackathon-openspec-workflow.md`](hackathon-openspec-workflow.md) with the **reference
> solution implemented** in the `xteam-dev-academy-bookstore-base/` repository (`debrief` branch).
> Each hackathon milestone became **exactly one commit**, with the planned deliverables —
> the timeline is linear and auditable: no later "patches".

---

## 1. Timeline: milestones × commits × branches

```
main (022d046) ── legacy baseline (Java 11, no docs, known bugs)
   │
   ├── 033a3a0  M1: OpenAPI 3.1 + functional/technical documentation + tech-debt register
   │            └─ branch: refactor/milestone-2 (opened in M1, shared with M2)
   │
   ├── 0f2d687  M2: refactor + Java 21 + ErrorResponse + coverage >=70% (refactor-stabilize-bookstore)
   │            └─ branch: refactor/milestone-2 → target PR: main
   │
   └── 3e4715c  M3: FEAT-010 author management + updated docs + release/QA checklist
                └─ branch: feat/feat-010-author-management (stacked) → target PR: refactor/milestone-2
```

| Milestone | Commit | Branch | Deliverables in the commit | Size |
|---|---|---|---|---|
| M1 | `033a3a0` | `refactor/milestone-2` | `docs/openapi.yaml`, `docs/FUNCTIONAL.md`, `docs/TECHNICAL.md` (with TD-001..TD-015) | 3 files, +513 lines — **`docs/` only** |
| M2 | `0f2d687` | `refactor/milestone-2` | Refactored code + Java 21 + tests + OpenSpec (`refactor-stabilize-bookstore`) + `docs/CHANGELOG-milestone-2.md` | 25 files, +2555/−395 |
| M3 | `3e4715c` | `feat/feat-010-author-management` | Full FEAT-010 + OpenSpec (`add-author-management`, archived) + `docs/CHANGELOG-feat-010.md` with QA checklist | 29 files, +2022/−185 |

**Golden rule of the workflow, confirmed in every commit:** compiling (`mvn package`), green
tests (`mvn test`), documentation in markdown, one commit per milestone with *all* deliverables.

---

## 2. MILESTONE 1 — Understanding & Documentation → commit `033a3a0`

### Why this commit only contains `docs/`

The workflow (Step 1.4) defines `git add docs/ && git commit` — M1 is **discovery and knowledge
capture**, with no code change. An OpenSpec change only comes in when there is a *change* to
propose (M2/M3). That is why commit `033a3a0` contains exclusively the three documents.

### Step-by-step correlation

| Workflow step (prompt) | Executed action | Evidence in commit `033a3a0` |
|---|---|---|
| 1.1 Setup (`docker-compose up`) | Start API+Mongo and confirm health | Pre-condition recorded in `TECHNICAL.md` § Build & Run |
| Prompt 1 — architecture | ASCII diagram of the request flow | `docs/TECHNICAL.md:8-44` (High-Level Architecture) |
| Prompt 2 — endpoints | Table of the 4 resources with their real behaviors | `docs/TECHNICAL.md:68-77` (Endpoints *as implemented* — e.g. "author → throws", "404 when title missing") |
| Prompt 3 — bugs with file:line | Debt items cited with precise evidence | `docs/TECHNICAL.md:122-144` (every TD has `file:line`) |
| Prompt 4 — gap vs. `COMPANY_GUIDELINES.md` | Non-conformities mapped (Java 11, no RFC 7807, no served OpenAPI, 1 test) | TD-001, TD-008, TD-014 + Integrations section (end of `TECHNICAL.md`) |
| Prompt 5 — TD-001..TD-015 register | Tech Debt Register **inside** `TECHNICAL.md`, numbered, with severity/evidence/target milestone | `docs/TECHNICAL.md:122-144` — exactly TD-001..TD-015 |
| Prompt 6 — `@api-architect` generates OpenAPI + TECHNICAL | **OpenAPI 3.1** spec of the API *as it is*, with "known issues" annotated per endpoint | `docs/openapi.yaml:1` (`openapi: 3.1.0`, `version: 0.1.0`); known issues TD-003/TD-004/TD-005/TD-006/TD-012/TD-013 inline in the paths |
| Prompt 7 — FUNCTIONAL for the PO | Business rules of the 4 resources in business language + impact issue tracker | `docs/FUNCTIONAL.md:67-114` (Operations & Business Rules; Issue Tracker) |
| 1.4 Milestone commit | Commit with `docs/` only on the shared branch | `git show --stat 033a3a0` → 3 files under `docs/` |

### Didactic modeling decisions in M1

- **The "filter by author" gap is recorded as a *functional gap*** (Issue Tracker in
  `FUNCTIONAL.md`, item 7), **not** as a TD item — the `BookController` TODO becomes a direct
  input for FEAT-010 in M3 (exactly the "M1→M3 connection" the workflow asks for on line 114).
- The register stops at **TD-015** (duplicated categories, target "Later") — 15 items, as the
  workflow requires.

---

## 3. MILESTONE 2 — Refactoring & Stabilization → commit `0f2d687`

### Step-by-step correlation

| Workflow step (prompt) | Executed action | Evidence in commit `0f2d687` |
|---|---|---|
| Prompt 8 — `/opsx-propose refactor-stabilize-bookstore` | Full OpenSpec cycle: `proposal.md` → `specs/book-inventory/spec.md` (delta) → `design.md` → `tasks.md` | `openspec/changes/archive/2026-08-25-refactor-stabilize-bookstore/{proposal,design,tasks}.md` + `specs/book-inventory/spec.md`; parent spec created at `openspec/specs/book-inventory/spec.md` |
| Prompt 9 — `/opsx-apply` (tasks in order, `mvn test` green after each block) | Tasks 1.x–6.x executed and **marked `[x]` in `tasks.md`** | `tasks.md` (45 lines, every item `[x]`); code+tests below |
| 9.1 Critical bugs (tasks 1.1–1.4) | `_id` out of `$set`; direct `_id` lookup (end of `==`); NPE→category 0; unknown category→empty list | `BookService.java` (TD-003/TD-004/TD-005/TD-006) |
| 9.2 HTTP semantics + errors (tasks 3.1–3.5) | PUT 200/400/404; POST without title 400; `/single` 404; `ErrorResponse` + global `GenericExceptionMapper` | `BookController.java`, `ErrorResponse.java`, `GenericExceptionMapper.java` (TD-008/TD-012/TD-013) |
| 9.3 Singleton Mongo client + filtering in the query (tasks 2.1–2.4) | Shared static client; URI `mongo.uri`→`MONGO_URI`→default; filters pushed to MongoDB; compose aligned | `BookService.java`, `docker-compose.yml` (TD-002/TD-009/TD-010) |
| Prompt 9b — Java upgrade skills | `maven.compiler.release=21`; multi-stage Dockerfile `temurin-21` | `pom.xml:11`, `Dockerfile:2,10` (TD-001) |
| 9.5 Tests up to ≥70% (tasks 5.1–5.4) | 39 unit tests JUnit 5 + Mockito (controller 17 + service 22); JaCoCo **gate** ≥70%; opt-in Testcontainers IT | `BookControllerTest.java`, `BookServiceTest.java`, `BookstoreIT.java`, `pom.xml` (`jacoco:check` execution) |
| Prompt 10 — PR-style changelog | `docs/CHANGELOG-milestone-2.md` (branch→main, changes mapped to TD IDs, before/after tests, curl, checklist) + README + docs updated | `docs/CHANGELOG-milestone-2.md`, `README.MD`, `docs/{openapi,FUNCTIONAL,TECHNICAL}.md`, `src/main/resources/openapi.yaml` (spec served inside the JAR) |
| 2.3 Milestone commit | M2 commit on the same branch (no new branch) | `git show --stat 0f2d687` |

### Real M2 metrics (audited)

- **Tests**: 39 unit (0 failures) · `BookstoreIT` 4/4 (Testcontainers, opt-in).
- **JaCoCo coverage**: 73% line unit-only on `mvn verify` (gate ≥70% ✔);
  86% line / 79% branch combined with the integration run.

### A reference decision beyond the minimum (provided for by the workflow)

The workflow (line 93) suggests `ErrorResponse {"message"}` via try/catch and leaves the
**complete RFC 7807 ExceptionMapper "as an improvement beyond the reference"** — the solution
delivers the full version: problem-details `type/title/status/detail/instance` as
`application/problem+json` with a global mapper (decisions D1/D2 in `design.md`), meeting
`COMPANY_GUIDELINES.md` §5.

---

## 4. MILESTONE 3 — Evolution FEAT-010 → commit `3e4715c`

### Step-by-step correlation

| Workflow step (prompt) | Executed action | Evidence in commit `3e4715c` |
|---|---|---|
| Prompt 11 — fetch `FEAT-010.md` via the GitHub MCP | Requirement read (Author schema: `name` required max 255, `birthDate`, `nationality`, `email`, `active`, timestamps; CRUD with soft-delete) | Source citation in `openspec/.../add-author-management/design.md:10` ("Source requirement: `FEAT-010.md`") and in the specs |
| Prompt 12 — `/opsx-propose add-author-management` | Change with `proposal.md` → `specs/{author-management,book-inventory}/spec.md` → `design.md` → `tasks.md`; the proposal **cites the M1→M3 connection** (the TODO functional gap) | `openspec/changes/archive/2026-08-25-add-author-management/`; `proposal.md:3-6` references the M1 discovery |
| Design decides (workflow line 128) | Soft-delete = `active:false` + **`deletedAt`** (+`updatedAt`); `author` string→`authorId` keeping compatibility; M1 contracts preserved (additive) | `design.md` decisions D2/D3/D5 |
| 3.3 Stacked branch | `feat/feat-010-author-management` on top of `refactor/milestone-2` | Local branch points to `3e4715c` |
| Prompt 13 — `/opsx-apply` | Tasks 1.x–3.x: `Author` model, `AuthorService`, `AuthorController` (POST 201/400, GET list/get, soft DELETE 204/404), `Book.authorId`, author filters, new tests (400/404/soft-delete/255-boundary) | `model/Author.java`, `service/AuthorService.java`, `controller/{AuthorController,CreateAuthorDTO}.java`, `BookController.java`, `BookService.java`, `Author{Controller,Service}Test.java`, `BookstoreIT.java` |
| Prompt 13b — update docs | `openapi.yaml` (v0.2.0 + `/authors` + `authorId` + `deletedAt`), `FUNCTIONAL.md` (§5 Author Operations), `TECHNICAL.md` (Author components) | `docs/` and `src/main/resources/openapi.yaml` in the commit |
| Prompt 14 — release + QA + `/opsx-archive` | `docs/CHANGELOG-feat-010.md` (PR-style: spec, tasks, decisions, tests, **QA checklist** with happy/error scenarios, soft-delete, filtering and regression of the 4 original endpoints); change **archived** and parent specs updated | `docs/CHANGELOG-feat-010.md`; `openspec/changes/archive/2026-08-25-add-author-management/`; `openspec/specs/{author-management,book-inventory}/spec.md` |
| 3.4 Final commit | M3 commit | `git show --stat 3e4715c` |

### Implementation details worth highlighting (didactic)

- **Filtering by author uses the relation, not the legacy string**: `GET /api/books?authorId={id}`
  (combinable with `?category=`) and `GET /api/books/single?author={id}` query the `authorId`
  field — resolving the baseline TODO on the new 1-N model.
- **Auditable soft-delete**: `active=false` + `deletedAt` + `updatedAt` refresh; the record
  remains reachable via `GET /api/authors/{id}` (200) and disappears from the listing.
- **QA checklist on the real contract**: the error scenarios expect the RFC 7807 problem
  (`application/problem+json`, `detail` field) — consistent with the M2 error contract.

### Real M3 metrics (audited)

- **Tests**: 67 unit (0 failures) · `BookstoreIT` 5/5 (includes the full author lifecycle).
- **JaCoCo coverage**: 89.6% line (465/519) · 82.8% branch (111/134) — gate ≥70% ✔.

---

## 5. Master traceability table (workflow → commit)

| Prompt # (workflow) | Phase | Artifact produced | Commit |
|---|---|---|---|
| 1–5 | M1 explore | ASCII diagram, endpoint table, bugs w/ evidence, gap analysis, TD register | `033a3a0` (content of `TECHNICAL.md`) |
| 6–7 | M1 docs | `docs/openapi.yaml` (3.1), `docs/TECHNICAL.md`, `docs/FUNCTIONAL.md` | `033a3a0` |
| 8 | M2 propose | OpenSpec `refactor-stabilize-bookstore` (proposal/spec/design/tasks) | `0f2d687` |
| 9 + 9b | M2 apply | Refactored code, Java 21 (POM+Docker), 39 tests, JaCoCo gate | `0f2d687` |
| 10 | M2 PR | `docs/CHANGELOG-milestone-2.md` + docs/README updated | `0f2d687` |
| 11 | M3 fetch | FEAT-010 requirement (cited in the change) | `3e4715c` |
| 12 | M3 propose | OpenSpec `add-author-management` (proposal/specs/design/tasks) | `3e4715c` |
| 13 + 13b | M3 apply | Author CRUD + soft-delete + `authorId` + filters + tests + docs | `3e4715c` |
| 14 | M3 release | `docs/CHANGELOG-feat-010.md` + QA checklist + archived change + parent specs | `3e4715c` |

---

## 6. Deviations and documented decisions (planned vs. executed)

| Topic | Planned workflow | Reference solution | Nature of the deviation |
|---|---|---|---|
| Error contract | `ErrorResponse {"message"}` via try/catch; RFC 7807 "beyond the reference" | Full RFC 7807 (`detail`, not `message`) with a global `GenericExceptionMapper` | Improvement provided for by the workflow itself (line 93) |
| Environment variable | "externalize `MONGODB_URI`" | `MONGO_URI` (compose standard realigned in `docker-compose.yml`) | Name normalization; equivalent behavior (property → env → default) |
| TD register | TD-001..TD-015 | Exactly TD-001..TD-015; the author filter treated as a functional gap in `FUNCTIONAL.md` | Strict adherence to the workflow (Prompt 5) |
| Branches/PRs | feature branches + PRs (M2→main, M3 stacked) | Local branches `refactor/milestone-2` and `feat/feat-010-author-management` at the correct commits; PRs not opened (GitHub CLI without credentials in the preparation environment) | An environment operational pending item, not a solution gap — the PR content lives in the CHANGELOGs |
| Commits | 1 per milestone, suggested messages | Messages identical to the workflow's (lines 66, 102, 144 — kept in Portuguese exactly as executed; see the note at the end of the workflow) | Strict adherence |

---

## 7. How to audit/reproduce the validation

```bash
cd xteam-dev-academy-bookstore-base
git log --oneline main..debrief            # 3 commits: M1, M2, M3 (timeline above)
git show --stat 033a3a0                    # M1: docs/ only
git show --stat 0f2d687                    # M2: refactor + OpenSpec + changelog
git show --stat 3e4715c                    # M3: FEAT-010 + archive + QA

# Quality gates (JDK 21 / Docker)
mvn verify                                 # 67 unit tests + JaCoCo gate ≥70% (89.6% line)
BOOKSTORE_IT=1 mvn test -Dtest=BookstoreIT # 5/5 integration (Testcontainers)
```

---

## 8. Final checklists (all ✔)

**M1** — ✔ `docs/openapi.yaml` (3.1) ✔ `docs/FUNCTIONAL.md` ✔ `docs/TECHNICAL.md` w/ TD-001..TD-015 ✔ commit `033a3a0`

**M2** — ✔ critical bugs fixed ✔ guidelines applied (RFC 7807, served OpenAPI, trace id) ✔ Java 21 ✔ `mvn test` green (39) ✔ JaCoCo ≥70% (73% unit / 86% combined) ✔ changelog `docs/CHANGELOG-milestone-2.md` ✔ commit `0f2d687` (PR: content in the changelog; opening pending credentials)

**M3** — ✔ FEAT-010 read (MCP, cited in the change) ✔ change proposed/reviewed ✔ Author endpoints ✔ filter by author (`authorId`) ✔ tests ≥70% on new code (89.6% global) ✔ docs updated ✔ `docs/CHANGELOG-feat-010.md` w/ QA checklist ✔ `/opsx-archive` (change in `openspec/changes/archive/`) ✔ commit `3e4715c`

**Anti-patterns avoided:** OpenSpec artifacts reviewed before apply (decisions documented in the `design.md` files); no milestone committed incomplete; `mvn test` green at the end of every milestone; FEAT-010 with prior spec/plan; coverage and docs up to date in M3.
