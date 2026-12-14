---

description: "Task list for US-10 Search owners by last name on the owners list"
---

# Tasks: Search owners by last name on the owners list

**Input**: Design documents from `specs/US-10-search-owners-by-last-name-on-the-owners/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/owners-list-api.md, contracts/owners-list-ui.md, quickstart.md

**Tests**: Requested — FR-012 requires automated tests (prefix, case-insensitivity, non-start term, literal `%`/`_`, no match, empty/blank/absent term, over-long term) against the in-memory HSQLDB `test` profile. Constitution IV requires the new/changed endpoint to be tested. UI behaviour is validated manually via quickstart.md (no JS test tooling exists; none may be added).

**Organization**: Tasks are grouped by user story so each story can be implemented and verified independently.

**Run rules**: The branch `feature/US-10-search-owners-by-last-name-on-the-owners` is already checked out. Do not create/switch/merge/push branches. Only `spring-petclinic-customers-service` and `spring-petclinic-api-gateway` (static UI only) are touched. Do not edit `application.yml`, `docker-compose.yml`, root `pom.xml`, Jenkinsfiles, `.github/`, or `docs/architecture.md` (Constitution V). No new dependencies.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: Which user story this task belongs to (US1, US2, US3)

## Path Conventions

- Customers service main: `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/`
- Customers service tests: `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/`
- Gateway UI: `spring-petclinic-api-gateway/src/main/resources/static/scripts/`

Paths below are written out in full from the repository root.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Confirm a green baseline before changing anything (no project initialisation is needed — both modules exist).

- [ ] T001 Run `./mvnw -B verify -pl spring-petclinic-customers-service -am` and `./mvnw -B verify -pl spring-petclinic-api-gateway -am` from the repo root and record that both pass before any change (baseline for SC-004); also read `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/PetResourceTest.java` as the pattern for the new `@WebMvcTest` class

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Shared pieces that every story's server and UI path goes through.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete.

- [X] T002 [P] Add derived query `List<Owner> findByLastNameStartingWithIgnoreCase(String lastName)` to `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/model/OwnerRepository.java` implementing the match rule for `data-model.md` `Owner.lastName` and `Search term.Match` (Spring Data escapes `%`/`_` itself — no manual escaping, no `@Query`, no `OrderBy`, per research.md R1/R4)
- [X] T003 Extend `findAll()` in `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/OwnerResource.java` with `@RequestParam(name = "lastName", required = false) String lastName`, keeping return type `List<Owner>` and the bare `@GetMapping`: apply `data-model.md` `Search term.Normalisation` (trim; `null` ⇒ `""`), `Search term.Presence` (blank ⇒ `ownerRepository.findAll()` exactly as today), `Search term.Length` (throw `ResponseStatusException(HttpStatus.BAD_REQUEST, "lastName must be at most 30 characters")` before any repository call; use a named constant e.g. `MAX_LAST_NAME_SEARCH_LENGTH = 30` matching `data-model.md` `Owner.lastName`), otherwise call `findByLastNameStartingWithIgnoreCase(term)` from T002 (depends on T002)
- [X] T004 [P] Make `useRequest` additionally return its existing `run` function as `reload` in `spring-petclinic-api-gateway/src/main/resources/static/scripts/utils/useRequest.js` (additive only — keep `loading`, `failed`, `failure` and the mount/abort behaviour unchanged so the six other pages are unaffected)

**Checkpoint**: `GET /owners?lastName=` is handled by the service; the UI helper can re-run a load. User story work can begin.

---

## Phase 3: User Story 1 - Find owners by last-name prefix (Priority: P1) 🎯 MVP

**Goal**: Receptionist types a last-name prefix, presses Search or Enter, and sees only owners whose last name starts with it (case-insensitive), with the same columns as today.

**Independent Test**: With the seed owners loaded, enter "dav" and press Search (or Enter) — only Betty Davis and Harold Davis are shown; "DAVIS"/"davis" give the same result; "vis" gives none.

### Tests for User Story 1 ⚠️

> Write these first; T005/T006 assertions on filtering must fail before T002/T003 are in place (or be confirmed against them immediately if Phase 2 is already done).

- [X] T005 [P] [US1] Create `@WebMvcTest(OwnerResource.class)` + `@ActiveProfiles("test")` class `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerResourceTest.java` mirroring `PetResourceTest` (`@MockitoBean OwnerRepository` and `@MockitoBean OwnerEntityMapper`, since `OwnerResource` depends on both): non-blank term `"  dav "` is trimmed and passed as `"dav"` to `findByLastNameStartingWithIgnoreCase` and `findAll()` is never called; 30-character term → 200 and is passed through; 31-character term (after trim) → 400 with `verifyNoInteractions` on the repository (`data-model.md` `Search term.Length`); `"  " + 30 chars + "  "` → 200 (limit applies after trim per `Search term.Normalisation`); response JSON fields (`id`, `firstName`, `lastName`, `address`, `city`, `telephone`, `pets`) match those of the unfiltered list (FR-007)
- [X] T006 [P] [US1] Create `@SpringBootTest` + `@AutoConfigureMockMvc` + `@ActiveProfiles("test")` + `@Transactional` class `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerSearchIntegrationTest.java` against the real HSQLDB seed data (`OwnerRepository` autowired to insert test-only owners that roll back): `dav` → Betty Davis, Harold Davis and inserted "Davidson", not inserted "McDavid" (FR-004/FR-005); `DAVIS` and `davis` → same as `Davis` (FR-004); `  dav ` → same as `dav`; `vis` → `[]`; `%` and `_` → `[]` on seed data, while inserted "%Smith" is returned only for `%` and inserted "D_vis" is returned for `D_` but not "Davis" (FR-006, `data-model.md` `Search term.Match`); 31-char term → 400

### Implementation for User Story 1

- [X] T007 [US1] Rewrite the search form and loading in `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js` per `contracts/owners-list-ui.md`: remove the `computed` `filteredOwners` and the `matchesQuery` import; keep `query` (bound to the input) and add `submittedTerm` ref; the `useRequest` loader requests `/api/customer/owners` when `submittedTerm` is blank, else `/api/customer/owners?lastName=${encodeURIComponent(submittedTerm)}`, still via `request`/`requireArray`; add `search()` that sets `submittedTerm` from `query.value.trim()` and calls `state.reload()` (T004); form uses `@submit.prevent="search"` with `<button type="submit" class="btn btn-primary">Search</button>` so button and Enter both submit, and typing triggers nothing (FR-001/FR-002); input gets `maxlength="30"` (`data-model.md` `Search term.Length`); term lives only in component refs, never in route/query string or storage (`data-model.md` `Search term.Persistence`, FR-011); table loops over `owners` with columns and row markup unchanged (FR-008, research.md R6) (depends on T004)
- [X] T008 [US1] In the loader in `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js`, clear a new `searchError` ref at the start of each load; catch an `ApiError` with `status === 400`, set `searchError` to "Search term must be 30 characters or fewer." and return without changing `owners`; rethrow every other error so the existing `<load-failure resource="Owner data">` view is used; render `searchError` as a short inline message (e.g. `<div class="text-danger">`) under the input (depends on T007)
- [X] T009 [US1] Delete `spring-petclinic-api-gateway/src/main/resources/static/scripts/utils/matchesQuery.js` after confirming with `grep -rn matchesQuery spring-petclinic-api-gateway/src` that `OwnersPage.js` was its only user (depends on T007)
- [ ] T010 [US1] Run `./mvnw -B verify -pl spring-petclinic-customers-service -am`; T005 and T006 must pass with no skipped tests

**Checkpoint**: Prefix search works end-to-end from the owners screen; User Story 1 is independently usable.

---

## Phase 4: User Story 2 - Clear feedback when nothing matches (Priority: P2)

**Goal**: A search with no matches shows "No owners found" instead of an empty table.

**Independent Test**: Search "Zzzz" → "No owners found" with no owner rows; then search "dav" → message gone, Davis rows shown.

### Tests for User Story 2 ⚠️

- [X] T011 [US2] Add a no-match case to `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerSearchIntegrationTest.java`: `GET /owners?lastName=Zzzz` → 200 with an empty JSON array `[]` (not 404/null) (depends on T006)

### Implementation for User Story 2

- [X] T012 [US2] In `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js`, when `owners` is empty render a single `<tr><td colspan="5">No owners found</td></tr>` in the table body instead of owner rows (exact text `No owners found`, FR-009, SC-005); the row disappears automatically when a later search returns owners (depends on T007)

**Checkpoint**: Empty results are clearly reported; US1 still works.

---

## Phase 5: User Story 3 - Return to the full list (Priority: P3)

**Goal**: Clearing the box (or entering only spaces) and pressing Search restores the full list; opening the screen and any caller that omits the term get exactly today's response.

**Independent Test**: Clear the box (or type spaces) and press Search — the full list identical to first opening the screen is shown; `GET /owners` without a term returns the same content and shape as before.

### Tests for User Story 3 ⚠️

- [X] T013 [P] [US3] Add to `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerResourceTest.java`: absent `lastName`, `lastName=` and `lastName=%20%20%20` each call `ownerRepository.findAll()` exactly once and never `findByLastNameStartingWithIgnoreCase` (`data-model.md` `Search term.Presence`, FR-003) (depends on T005)
- [X] T014 [P] [US3] Add to `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerSearchIntegrationTest.java`: absent, empty and blank `lastName` each return all 10 seed owners, and the three responses are equal to each other (SC-004) (depends on T006)

### Implementation for User Story 3

- [X] T015 [US3] Verify in `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js` that the initial mount loads with an empty `submittedTerm` (request `/api/customer/owners` without query string) and that a blank/whitespace submit sends no `lastName` parameter; ensure re-entering the route re-creates the component with an empty box and full list (no state hoisted to module scope, router query or storage — `data-model.md` `Search term.Persistence`, FR-011); fix if not (depends on T007)

**Checkpoint**: All three stories work independently; unfiltered behaviour is unchanged.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Full verification and validation across stories.

- [ ] T016 Run `./mvnw -B verify -pl spring-petclinic-customers-service -am` and `./mvnw -B verify -pl spring-petclinic-api-gateway -am`; both must end in `BUILD SUCCESS` with no skipped or disabled tests (Constitution IV, SC-004)
- [X] T017 Confirm with `git status`/`git diff --stat` that only `OwnerRepository.java`, `OwnerResource.java`, `OwnerResourceTest.java`, `OwnerSearchIntegrationTest.java`, `OwnersPage.js`, `useRequest.js`, the deleted `matchesQuery.js` and `specs/US-10-search-owners-by-last-name-on-the-owners/tasks.md` changed — no protected files, no `application.yml`, no gateway Java/route change (FR-013, Constitution V); do not commit
- [ ] T018 Walk through `specs/US-10-search-owners-by-last-name-on-the-owners/quickstart.md` sections 2–3 (manual API and UI checks, steps 1–11) where a running stack is available; otherwise record that manual UI validation is pending and list it for the PR description, together with the behaviour change note from plan.md (old live "contains" filter on all fields → last-name prefix on submit)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: none.
- **Foundational (Phase 2)**: after Setup; blocks all stories. T003 depends on T002; T004 is independent.
- **US1 (Phase 3)**: after Phase 2. T005/T006 can be written in parallel; T007 → T008, T009; T010 after T005–T006.
- **US2 (Phase 4)**: after Phase 2 for the server side; T011 extends the file created in T006, T012 extends the page from T007.
- **US3 (Phase 5)**: after Phase 2; T013 extends T005's file, T014 extends T006's file, T015 reviews the page from T007.
- **Polish (Phase 6)**: after all desired stories.

### User Story Dependencies

- **US1 (P1)**: depends only on Foundational.
- **US2 (P2)**: server behaviour (empty array) already comes from Foundational; its UI task and tests build on files created in US1 (T006, T007) but are independently verifiable.
- **US3 (P3)**: server behaviour (blank ⇒ `findAll()`) already comes from Foundational (T003); tests/UI review build on files created in US1 (T005, T006, T007).

### Within Each User Story

- Tests before implementation; server before UI; story complete before moving to the next priority.

### Parallel Opportunities

- Phase 2: T002 (customers-service) ∥ T004 (gateway UI).
- US1: T005 ∥ T006 (different test files); the UI track (T007–T009) can proceed in parallel with the test track.
- US2: T011 (test file) ∥ T012 (UI page).
- US3: T013 ∥ T014 (different test files) ∥ T015 (UI page).

---

## Parallel Example: User Story 1

```bash
# Test track (customers-service):
Task: "T005 Create OwnerResourceTest in spring-petclinic-customers-service/src/test/java/.../customers/web/OwnerResourceTest.java"
Task: "T006 Create OwnerSearchIntegrationTest in spring-petclinic-customers-service/src/test/java/.../customers/web/OwnerSearchIntegrationTest.java"

# UI track (api-gateway), in parallel with the test track:
Task: "T007 Rewrite search form/loading in spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1: baseline verify.
2. Phase 2: repository method, controller parameter, `useRequest.reload`.
3. Phase 3: US1 tests + UI search.
4. **STOP and VALIDATE**: T010 green; search "dav"/"DAVIS"/"vis" on the screen.

### Incremental Delivery

1. Setup + Foundational → endpoint accepts `lastName`.
2. US1 → prefix search on screen (MVP).
3. US2 → "No owners found" message.
4. US3 → full-list recovery and backward-compatibility tests.
5. Polish → full verify of both modules, diff scope check, quickstart.

---

## Notes

- [P] tasks = different files, no dependencies on incomplete tasks.
- Field constraints are canonical in `data-model.md` (`Owner.lastName`, `Search term.*`); tasks cite rather than restate them.
- This run does not commit; when committing later, messages and the PR title must start with `US-10`.
