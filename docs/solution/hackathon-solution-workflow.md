# Bookstore Hackathon Solution Workflow — OpenSpec Step-by-Step Guide

> **Context:** legacy bookstore API (Java 11 + Jersey/Grizzly + MongoDB) with no documentation, no OpenAPI and known technical debt. Teams of 3, 3 hours, 3 milestones. The whole workflow uses the OpenSpec harness already present in the repo (`/opsx-*` commands, skills, the `api-architect` agent and the GitHub MCP).

---

## Pre-flight: OpenCode and SDD in 10 minutes (for first-time users)

> Optional section if you already know the harness. It explains what OpenCode is, what Spec-Driven Development (SDD) is and what already ships in this repo — the minimum to run the M1–M3 script with confidence.

### What OpenCode is
OpenCode is an open-source AI coding agent that runs in the terminal (TUI). Instead of autocompleting code, you **chat**: the agent reads the repo, proposes changes, edits files and runs commands (`mvn`, `git`, `curl`) — always asking for your permission before writing or executing anything. Everything this guide calls a "prompt in chat" happens inside OpenCode, open at the repo root.

### Setup in 5 steps (do it before M1)
1. At the repo root, run `opencode` — the interface opens already loading the configuration from `.opencode/opencode.jsonc`.
2. Run `/connect`, choose **Azure Cognitive Services** and enter the hackathon API Key (it enables the `gpt-5-mini` and `gpt-5.1-codex-mini` models).
3. Alternative outside the TUI: `opencode auth login --provider azure-cognitive-services` + `opencode models azure-cognitive-services --refresh`; check the `resourceName` in `.opencode/opencode.jsonc`.
4. For M3: create a GitHub PAT and enable the GitHub MCP (`"enabled": true` + token in `.opencode/opencode.jsonc`) — that is what reads `FEAT-010.md` from the event repo.
5. `/help` lists the available commands; `Esc` interrupts the agent at any time.

### What already ships in the harness (none of this needs to be created)
| Item | Where it lives | What it is for |
|---|---|---|
| `/opsx-*` commands | `.opencode/commands/opsx-*.md` | 6 slash commands that guide the OpenSpec cycle: `explore`, `propose`, `apply`, `sync`, `update`, `archive` |
| Skills | `.opencode/skills/` | Loadable workflows: 6 OpenSpec ones + 2 Java upgrades (11→17→21), used in M2 |
| `api-architect` agent | `.opencode/agents/api-architect.agent.md` | Documentation-specialist subagent — it only writes to `docs/**`, never `src/**` (used in M1) |
| GitHub MCP | `.opencode/opencode.jsonc` | Connects the agent to the GitHub API to fetch FEAT-010 in M3 |
| `openspec/` directory | `openspec/specs/`, `openspec/changes/` | The system's "truth": current specs per capability + proposed/archived changes |

### What SDD (Spec-Driven Development) is
SDD inverts the traditional order: before writing code, you write a **reviewable specification**. OpenSpec implements it with a lifecycle per change:

```
/opsx-explore ──► /opsx-propose ──► HUMAN REVIEW ──► /opsx-apply ──► /opsx-archive
 (understand)      (generates       (you read/adjust)  (implements)   (spec becomes
                    artifacts)                          item by item)  the truth)
```

Each `/opsx-propose` generates 4 artifacts in `openspec/changes/<change-name>/`:
- `proposal.md` — the why and the scope of the change;
- `specs/<capability>/spec.md` — the requirements **delta** (diff): what becomes true;
- `design.md` — technical decisions and trade-offs;
- `tasks.md` — an implementable checklist, ticked item by item during apply.

**Why this scores in the hackathon:** (1) intent is reviewed before expensive code is written; (2) every fix traces back to a TD in the register; (3) `/opsx-archive` updates the spec, keeping docs and code in sync; (4) reviewing the artifacts instead of applying blindly is literally the "Prompting & AI Efficiency" KPI.

### Lightning glossary
| Term | Meaning |
|---|---|
| TUI | Terminal UI — OpenCode's chat interface in the terminal |
| Agent | The AI assistant; there are modes (build/plan/explore) and specialist subagents (e.g. `api-architect`) |
| Skill | A loadable workflow that teaches the agent how to run a type of task |
| MCP | Model Context Protocol — standardized integration with external tools (here: GitHub) |
| Change | A change in the OpenSpec lifecycle (proposed → applied → archived) |
| Capability | Unit of specification (e.g. `book-inventory`, `author-management`) |
| Delta | The difference proposed to the current spec — adds/modifies/removes requirements |
| TD | Tech Debt — numbered item in the register in `docs/TECHNICAL.md` (TD-001..TD-015) |

---

## 0. Overview Map: Milestones × KPIs × Tools

| Milestone | Goal | Deliverables (commit mandatory) | KPIs impacted | OpenSpec tool |
|---|---|---|---|---|
| **M1** Understanding & Documentation | Discover, document and map technical debt | `docs/openapi.yaml`, `docs/FUNCTIONAL.md`, `docs/TECHNICAL.md` with the embedded TD-001..TD-015 tech-debt register | Documentation (10%) + feeds Value (50%) | Chat exploration + `api-architect` agent (no change) |
| **M2** Refactoring & Stabilization | Fix bugs, apply guidelines, Java 21, ≥70% coverage | Branch `refactor/milestone-2` + `docs/CHANGELOG-milestone-2.md` (PR), JUnit tests passing | Quality (10%) + Test Culture (10%) | 1 change: `refactor-stabilize-bookstore` (`/opsx-propose` → `/opsx-apply`) |
| **M3** Evolution & Delivery | New feature **FEAT-010 — Author Management** (fetched via the GitHub MCP) | Branch `feat/feat-010-author-management` (stacked), updated docs, release `docs/CHANGELOG-feat-010.md` with spec + tasks + QA checklist | Value (50%) + Efficiency (20%) | 1 change: `add-author-management` (`/opsx-propose` → `/opsx-apply` → `/opsx-archive`) |

**Suggested time budget (3h):** M1 ≈ 45 min · M2 ≈ 75 min · M3 ≈ 60 min.

**Challenge rules (apply to the whole workflow):**
- A milestone only counts with a confirmed **commit** of all deliverables.
- All documentation in **markdown**.
- Code ships compiling (`mvn package`) and with **passing tests** (`mvn test`).
- Unit tests must be written in **JUnit** (JaCoCo already configured in `pom.xml`).
- Git: every change on a **feature branch**; the PR explains what it changes (company policy).
- The clock never stops — adjust scope, never quality.

---

## MILESTONE 1 — Understanding & Documentation (≈45 min)

### Goal
Discover the solution, understand its structure, document it (OpenAPI + functional + technical) and **highlight the technical debt** (official hint from slide 13).

### Why there is no OpenSpec change here
M1 is discovery and knowledge capture — exactly the `/opsx-explore` mode. An OpenSpec change comes in when there is a *change* to propose (M2 and M3). The `refactor/milestone-2` branch is opened already in M1 and shared with M2.

### Step 1.1 — Setup (5 min)
```bash
docker-compose up -d          # starts the API (8080) + MongoDB (27017)
curl http://localhost:8080/api/books/health
```

### Step 1.2 — Guided exploration in chat (15 min)
**Dialogue mechanics:** only **Prompt 1** is pasted as-is — it opens the `/opsx-explore` session and sets the first direction. From then on the Plan agent (explore mode) drives: it investigates, reports what it found and **asks questions** ("want me to detail X? where do we go next?"). Prompts 2–5 are your **queued answers** to those questions — use each one when the agent opens the next thread (or asks an equivalent question), adapting the wording to what was actually asked. The sequence below is the suggested discovery agenda, not a script to paste blindly:

> **Prompt 1:** `/opsx-explore` map this API's architecture: entrypoint, layers, dependencies, data model and MongoDB integration. Present an ASCII diagram of the request flow.

> **Prompt 2:** list all existing HTTP endpoints with method, path, parameters, payload, response and status codes returned — including implicit and inconsistent behaviors (e.g., wrong statuses, ignored fields).

> **Prompt 3:** identify and classify the code's bugs and risks by severity (e.g., String comparison with `==`, `_id` inside `$set`, NPE on invalid category, hardcoded Mongo URI, one Mongo client per operation). Cite file:line.

> **Prompt 4:** compare the code with `COMPANY_GUIDELINES.md` and list every non-conformity (Java 11 prohibited, missing OpenAPI/RFC 7807, logging, 70% minimum coverage, README).

> **Prompt 5:** consolidate the technical debt as a **numbered register TD-001..TD-015** (ID, severity, file:line evidence, milestone where it will be resolved) in a "Tech Debt Register" section **inside `docs/TECHNICAL.md`** — not in a separate file.

**What to expect:** an ASCII architecture map; an endpoint table with the 4 resources (Create/Update/Get/List Book); a bug list with evidence; a gap analysis vs. guidelines; the TD register written into `docs/TECHNICAL.md`.

### Step 1.3 — Generate the deliverables with the specialist agent (20 min)
The harness ships the `api-architect` subagent (it only writes to `docs/**`, never to `src/**`):

> **Prompt 6:** @api-architect scan `src/main/java` and generate `docs/openapi.yaml` (OpenAPI 3.1 with all endpoints, payloads, parameters and error responses) and `docs/TECHNICAL.md` (architecture, integrations, project structure and the Tech Debt Register from the previous step). Also document the current non-conforming behaviors as "known issues".

> **Prompt 7:** based on openapi.yaml, write `docs/FUNCTIONAL.md` for a Product Owner: business rules for each operation (creation with mandatory title, upsert on PUT, valid categories with the 6 fixed names, filtering by category/name, author not implemented), in business language.

### Step 1.4 — Milestone commit (5 min)
```bash
git checkout -b refactor/milestone-2   # branch shared with M2
git add docs/ && git commit -m "M1: OpenAPI 3.1 + documentação funcional/técnica + registro de débito técnico"
```

**M1 checklist:** ☐ `docs/openapi.yaml` ☐ `docs/FUNCTIONAL.md` ☐ `docs/TECHNICAL.md` w/ TD-001..TD-015 register ☐ commit

---

## MILESTONE 2 — Refactoring, Upgrade & Stabilization (≈75 min)

### Goal
Fix the baseline bugs, apply `COMPANY_GUIDELINES.md`, migrate Java 11 → 21, reach ≥70% coverage with JUnit, and deliver the PR changelog on the `refactor/milestone-2` branch (opened in M1).

### Step 2.1 — Propose the change (10 min)
> **Prompt 8:** `/opsx-propose refactor-stabilize-bookstore` — fix the critical bugs from the TD register in `docs/TECHNICAL.md` (Mongo update, ID comparison, category NPE, HTTP statuses), externalize `MONGODB_URI`, reuse the MongoClient, add structured `ErrorResponse {"message"}` errors via try/catch in the controllers, migrate to Java 21 and raise coverage to ≥70% with JUnit.

The command runs the complete OpenSpec cycle: it creates the change and generates `proposal.md` → `specs/<capability>/spec.md` (delta) → `design.md` → `tasks.md`. **Review the artifacts before applying** — this is where the "Prompting & AI Efficiency" KPI is won.

### Step 2.2 — Implement via apply (45 min)
The `refactor/milestone-2` branch already exists (created in M1) — no new branch here.

> **Prompt 9:** `/opsx-apply refactor-stabilize-bookstore` — execute the tasks in order, one at a time, marking each one complete in `tasks.md`. After each block, run `mvn test` and only move on when green.

During the apply, use the upgrade skills bundled with the harness when the version task arrives:
> **Prompt 9b:** use the `java-11-to-java-17-upgrade` skill and then `java-17-to-java21-upgrade` to update the POM, Dockerfile and language resources.

**Recommended execution order inside the apply:**
1. Critical bugs (update/`$set`, ID `equals`, category NPE, `MONGODB_URI`).
2. HTTP semantics (PUT→200/404, POST without title→400, missing resource→404) + `ErrorResponse {"message":"..."}` with try/catch in the controllers (a complete RFC 7807 ExceptionMapper remains an improvement beyond the reference).
3. `MongoClient` singleton with try-with-resources / filtering in the query instead of in memory.
4. Java 21 (POM, multi-stage Dockerfile with temurin-21).
5. JUnit tests: controller (status/contract) + service (mocked) up to ≥70% — confirm with `mvn verify` → `target/site/jacoco/index.html`.

### Step 2.3 — PR with changelog (10 min)
> **Prompt 10:** generate `docs/CHANGELOG-milestone-2.md` in PR style (branch `refactor/milestone-2` → `main`): summary, changes by severity mapped to the TD IDs, before/after tests with coverage, how to test locally (curl) and a checklist. Open the PR describing the proposal, risks and evidence (tests + coverage).

```bash
git add -A && git commit -m "M2: refactor + Java 21 + ErrorResponse + cobertura >=70% (refactor-stabilize-bookstore)"
```

**M2 checklist:** ☐ critical bugs fixed ☐ guidelines applied ☐ Java 21 ☐ `mvn test` green ☐ JaCoCo ≥70% ☐ PR + `docs/CHANGELOG-milestone-2.md` ☐ commit

---

## MILESTONE 3 — Evolution: FEAT-010 Author Management via the GitHub MCP (≈60 min)

### Goal
Implement the new requirement **FEAT-010 — Book Author Management System** (Authors as a first-class entity: Create, Soft-delete, List, Get; 1-N relationship with Books; book filtering by author). The requirement file **is not in the local repo** — it must be fetched from the hackathon repository on GitHub **via the GitHub MCP** (configured in `.opencode/opencode.jsonc` with a PAT, as described in the README).

> **Connection with M1:** the TODO in `BookController.java:40` ("filter by author not implemented") is exactly the gap FEAT-010 solves. The M1 discovery becomes a direct input for M3 — mention that in the proposal.

### Step 3.1 — Fetch the requirement via the GitHub MCP (5 min)

> **Prompt 11:** using the GitHub MCP, locate and read the `FEAT-010.md` file at the root of the main branch of the `<ORG>/xteam-dev-academy-bookstore` repository and return: description, goals, required operations (Create, Soft-delete, List, Get) and the proposed Author schema. Do not implement anything yet.

*(Replace `<ORG>/xteam-dev-academy-bookstore` with the event repo's real owner/name. If the MCP fails, fallback: `gh api repos/<ORG>/<REPO>/contents/FEAT-010.md`.)*

**What to expect:** the requirement's content — an Author model with `name` (required, max 255), `birthDate`, `nationality`, `email`, `active`, timestamps; CRUD operations with soft-delete; books filterable by author.

### Step 3.2 — Propose the change from the requirement (10 min)

> **Prompt 12:** `/opsx-propose add-author-management` — based on the FEAT-010 fetched via the GitHub MCP: create the Author model and collection with the proposed schema, REST endpoints (POST /api/authors, GET /api/authors, GET /api/authors/{id}, DELETE /api/authors/{id} as soft-delete), the 1-N Author–Book relationship (existing books reference authorId), and extend GET /api/books/single?author=... to filter by author (resolves the existing TODO). Follow the guidelines: kebab-case, plural, `ErrorResponse`, JUnit ≥70% on the new code.

Review `proposal.md`, `specs/`, `design.md`, `tasks.md` — the design must decide: migrating the `author` string field → `authorId`, the soft-delete strategy (`active:false` + `deletedAt`) and compatibility with the M1 contracts.

### Step 3.3 — Implement + quality gate (35 min)
```bash
git checkout -b feat/feat-010-author-management   # stacked on refactor/milestone-2
```

> **Prompt 13:** `/opsx-apply add-author-management` — implement the tasks in order with JUnit tests for every new endpoint (including 400, 404 and soft-delete), keeping `mvn test` green and coverage ≥70% on the new code.

> **Prompt 13b:** update `docs/openapi.yaml`, `docs/FUNCTIONAL.md` and `docs/TECHNICAL.md` with the new endpoints and the Author model.

### Step 3.4 — Release + QA checklist + archive (10 min)

> **Prompt 14:** generate `docs/CHANGELOG-feat-010.md` in PR style (branch `feat/feat-010-author-management` → `refactor/milestone-2`): summary, feature specification, executed tasks, technical decisions, test summary and a QA checklist (happy + error scenarios per endpoint, soft-delete verification, filtering by author, and regression of the 4 original endpoints). Then run `/opsx-archive add-author-management` to archive the completed change.

```bash
git add -A && git commit -m "M3: FEAT-010 author management + docs atualizadas + release/QA checklist"
git push && gh pr create --base refactor/milestone-2   # stacked PR; cascade merge to main
```

**M3 checklist:** ☐ FEAT-010 read via the GitHub MCP ☐ change proposed/reviewed ☐ Author endpoints implemented ☐ filter by author ☐ JUnit tests ≥70% on new code ☐ docs (`openapi.yaml`, `FUNCTIONAL.md`, `TECHNICAL.md`) updated ☐ `docs/CHANGELOG-feat-010.md` w/ QA checklist ☐ `/opsx-archive` ☐ final commit/PR

---

## Prompt Script Summary (cheat sheet)

| # | Phase | Prompt |
|---|---|---|
| 1–5 | M1 explore | `/opsx-explore` architecture → endpoints → bugs → guidelines → TD register in `docs/TECHNICAL.md` |
| 6–7 | M1 docs | `@api-architect` generates openapi.yaml + TECHNICAL.md; then FUNCTIONAL.md |
| 8 | M2 propose | `/opsx-propose refactor-stabilize-bookstore` |
| 9 | M2 apply | `/opsx-apply` + Java upgrade skills |
| 10 | M2 PR | `docs/CHANGELOG-milestone-2.md` + PR |
| 11 | M3 fetch | GitHub MCP reads `FEAT-010.md` from the repo |
| 12 | M3 propose | `/opsx-propose add-author-management` |
| 13 | M3 apply | `/opsx-apply` + docs update |
| 14 | M3 release | `docs/CHANGELOG-feat-010.md` + QA checklist + `/opsx-archive` |

## Anti-patterns (they lose points)
- Skipping the review of the OpenSpec artifacts and applying blindly (AI efficiency drops).
- Committing a milestone without all deliverables (the milestone does not count).
- Breaking `mvn test` at the end of a milestone (the hidden validation fails you).
- Implementing FEAT-010 without a spec/plan (official hint from slide 13: "start with a Plan and a Specification").
- Leaving coverage <70% or docs outdated in M3 (the M2 quality gate keeps applying).

> **Note — commit messages:** the `git commit -m` messages in the blocks above are kept exactly as executed in the reference solution (in Portuguese), so a participant's history can be compared 1:1 with the reference branch (`debrief`).
