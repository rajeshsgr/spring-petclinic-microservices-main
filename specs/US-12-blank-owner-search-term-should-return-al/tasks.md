---

description: "Task list for US-12 Blank Owner Search Term Returns All Owners"
---

# Tasks: Blank Owner Search Term Returns All Owners

**Input**: Design documents from `specs/US-12-blank-owner-search-term-should-return-al/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/owner-search.md, quickstart.md

**Tests**: Requested. FR-006 requires the test `shouldReturnAllOwnersWhenTermIsBlank` to be widened. The approach is test-first: write the test, run it, and change production code only if it fails (plan.md §Implementation Approach, research.md R1).

**Organization**: Tasks are grouped by user story. US1 is the only story that adds work. US2 and US3 are non-regression guards that existing tests already cover; their tasks check that coverage and leave those tests unchanged.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1, US2, US3)

## Path Conventions

- Module: `spring-petclinic-customers-service/` (the only module touched, Constitution III)
- Controller: `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/OwnerResource.java`
- Web test: `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerResourceTest.java`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Confirm the baseline before changing anything. No project initialization is needed: the module, dependencies and test setup already exist (research.md R3).

- [ ] T001 Run the baseline gate `./mvnw -B verify -pl spring-petclinic-customers-service -am` from the repository root and record that it passes before any edit (baseline for FR-007 / SC-003)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: None. The feature adds no entities, endpoints, packages or dependencies (plan.md Constitution Check). `Owner` and `OwnerRepository` stay unchanged (data-model.md).

**Checkpoint**: Baseline green; user story work can begin.

---

## Phase 3: User Story 1 - Spaces-only search lists every owner (Priority: P1) 🎯 MVP

**Goal**: A whitespace-only `lastName` term on `GET /owners` (literal or URL-encoded, any length) returns all owners through `findAll()`. It never applies the prefix filter and is never rejected as too long (FR-001, FR-002, FR-003, FR-006).

**Independent Test**: Run `./mvnw -B -pl spring-petclinic-customers-service -am verify -Dtest='OwnerResourceTest#shouldReturnAllOwnersWhenTermIsBlank*' -Dsurefire.failIfNoSpecifiedTests=false`. Every case (`%20`, `%20%20%20`, literal `"   "`, 40 × `%20`) returns 200 with the full stubbed list, calls `findAll()` once and never calls `findByLastNameStartingWithIgnoreCase`.

### Tests for User Story 1 ⚠️

> **NOTE**: Write this test FIRST and run it. Per research.md R1 it is expected to pass against the current code. If it fails, T003 fixes the code.

- [ ] T002 [US1] Widen `shouldReturnAllOwnersWhenTermIsBlank` in spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerResourceTest.java so that it covers these 4 cases, each as its own request:
  - `GET /owners?lastName=%20`
  - `GET /owners?lastName=%20%20%20`
  - `GET /owners` with `.param("lastName", "   ")` (literal spaces)
  - `GET /owners?lastName=` followed by 40 × `%20` (longer than the 30-char limit; must be 200, not 400)

  For each case:
  - Stub `ownerRepository.findAll()` to return a known non-empty list (for example, the existing `davis()` helper plus a second owner).
  - Expect status 200 and a JSON array length equal to the stubbed list size.
  - Call the existing `verifyFindAllOnly()` helper.

  Keep the method name `shouldReturnAllOwnersWhenTermIsBlank` (FR-006). Preferred shape: a `@ParameterizedTest` with a `@MethodSource` that supplies `RequestBuilder`s, because literal spaces need `.param` and encoded forms need a raw URI. Fallback: a plain `@Test` with several `mvc.perform` calls and `clearInvocations(ownerRepository)` between them (research.md R2). Add no new dependencies. Classify terms as defined in data-model.md (Search term classification, `Owner.lastName`).

### Implementation for User Story 1

- [ ] T003 [US1] Run the T002 test. If every case passes, leave spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/OwnerResource.java unchanged (expected outcome, research.md R1). If a case fails, make the smallest fix in `OwnerResource.findAll` so the blank check runs on the trimmed term before the length check. Keep the existing `trim()` (do not switch to `strip()`; research.md R1). The `MAX_LAST_NAME_SEARCH_LENGTH` limit for `Owner.lastName` searches applies only to non-blank terms, as data-model.md defines (Search term validation rules). Do not change the path, the parameter name or the response shape (FR-004, FR-005, contracts/owner-search.md).

**Checkpoint**: The blank-term test passes in all 4 cases. US1 is fully functional and verifiable on its own.

---

## Phase 4: User Story 2 - Missing and empty terms keep listing every owner (Priority: P2)

**Goal**: An absent or empty `lastName` term still returns all owners (non-regression).

**Independent Test**: `shouldReturnAllOwnersWhenTermIsAbsent` and `shouldReturnAllOwnersWhenTermIsEmpty` in `OwnerResourceTest` pass unchanged.

- [ ] T004 [P] [US2] Confirm that `shouldReturnAllOwnersWhenTermIsAbsent` and `shouldReturnAllOwnersWhenTermIsEmpty` in spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerResourceTest.java are still present and unmodified after T002/T003, and that they pass. Do not edit or remove them (Constitution IV).

**Checkpoint**: US1 and US2 both work on their own.

---

## Phase 5: User Story 3 - Non-blank search behaves exactly as before (Priority: P2)

**Goal**: Non-blank terms keep the existing behaviour: trimmed, case-insensitive last-name prefix match, the 30-char limit (400 above it) and the same response fields (FR-004, FR-005, SC-003).

**Independent Test**: The existing non-blank tests in `OwnerResourceTest` pass unchanged: `shouldTrimTermAndSearchByLastNamePrefix`, `shouldAcceptTermOfExactlyThirtyCharacters`, `shouldRejectTermLongerThanThirtyCharactersWithoutQuerying`, `shouldApplyLengthLimitAfterTrimming` and `shouldReturnSameOwnerFieldsAsUnfilteredList`.

- [ ] T005 [P] [US3] Confirm that the non-blank tests listed above in spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerResourceTest.java are unmodified and pass. If T003 changed `OwnerResource.java`, review the diff against the non-blank rows of the behaviour table in contracts/owner-search.md and the `Owner.lastName` search rules in data-model.md. Any change to non-blank handling (trimming, prefix and case rules, length limit) is a regression and must be reverted.

**Checkpoint**: All user stories work on their own.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Final verification and scope check

- [ ] T006 Run the full gate `./mvnw -B verify -pl spring-petclinic-customers-service -am` from the repository root. Required result: `BUILD SUCCESS`, 0 failures, no tests skipped or removed (FR-007, SC-004, quickstart.md §1)
- [ ] T007 Check scope with `git status` / `git diff --stat`: only spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/OwnerResourceTest.java (and, only if T003 needed it, spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/OwnerResource.java) changed. No protected files changed (Jenkinsfile, `.github/`, `docker-compose.yml`, root pom versions, `docs/architecture.md`; Constitution V). No new dependencies. Do not commit (run rules).

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies
- **Foundational (Phase 2)**: Empty
- **US1 (Phase 3)**: Depends on T001
- **US2 (Phase 4) / US3 (Phase 5)**: Depend on T003, because they check that no regression followed the US1 change
- **Polish (Phase 6)**: Depends on T003, T004 and T005

### User Story Dependencies

- **US1 (P1)**: Independent. This is the only story with new work.
- **US2 (P2)**: Verification only. Its tests already exist and need no work from US1, but they should be re-run after US1 because T002/T003 touch the same files.
- **US3 (P2)**: Verification only. Same as US2.

### Within User Story 1

- T002 (test) → T003 (run; fix the code only if red)

### Task graph

```text
T001 → T002 → T003 → { T004 ∥ T005 } → T006 → T007
```

### Parallel Opportunities

- T004 and T005 only read and run tests. Neither edits files, so they can run in parallel.
- T002 and T003 must run in sequence: T003 needs T002's result.

---

## Parallel Example: After User Story 1

```bash
# US2 and US3 non-regression checks together (read/run only):
Task: "T004 [US2] Confirm absent/empty-term tests unchanged and passing in OwnerResourceTest.java"
Task: "T005 [US3] Confirm non-blank prefix/length/fields tests unchanged and passing in OwnerResourceTest.java"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. T001: baseline green
2. T002: widen the blank-term test
3. T003: run it; change `OwnerResource` only if it fails
4. **STOP and VALIDATE**: all 4 blank cases pass. This is the MVP and meets FR-006.

### Incremental Delivery

1. US1 → blank terms covered (MVP)
2. US2 + US3 → non-regression confirmed
3. Polish → full `verify` gate and scope check

---

## Notes

- Expected outcome: test-only change, with `OwnerResource.java` unchanged (research.md R1).
- `@MockitoBean` mocks reset after each parameterized invocation, so `verifyFindAllOnly()`'s `times(1)` holds for every case (research.md R2).
- Do not create, switch, merge or push branches. Do not commit.
