---

description: "Task list for US-17 Show a message when the owner search finds nobody"
---

# Tasks: Show a message when the owner search finds nobody

**Input**: Design documents from `specs/US-17-show-a-message-when-the-owner-search-fin/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/owners-page-ui.md, quickstart.md

**Tests**: Included. plan.md and research.md (R5, R6) ask for a Playwright spec at `e2e/tests/owner-search-empty-message.spec.ts`, and `e2e/README.md` requires one spec per feature. No JS unit-test harness is added (no new dependencies). No Java code changes, so no new JUnit tests are needed.

**Organization**: Tasks are grouped by user story. All production changes are in one file (`OwnersPage.js`) and all tests are in one spec file, so tasks that touch the same file run in order.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1, US2, US3)

## Path Conventions

- Front-end component: `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js` (referred to below as `OwnersPage.js`, full path given in each task)
- E2E tests: `e2e/tests/owner-search-empty-message.spec.ts`
- Do NOT change `scripts/utils/useRequest.js`, `scripts/api/client.js`, any Java code, routes, config or protected files (FR-008, constitution V)

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Confirm the starting point. No new project, dependency or tooling is needed.

- [ ] T001 Run the baseline build gate `./mvnw -B verify -pl spring-petclinic-api-gateway -am` from the repo root and confirm `BUILD SUCCESS` before any change (module `spring-petclinic-api-gateway/pom.xml`)
- [ ] T002 [P] Confirm the e2e tooling works by running `npm install` (if `e2e/node_modules` is missing) and `npx playwright test --list` in `e2e/`, using the existing `e2e/package.json` and `e2e/playwright.config.ts` only (no new packages)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Add the UI-only "search performed" state that every story depends on.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [ ] T003 Add the new component-local flag per `data-model.md` → `Owner search state.searchPerformed` in `setup()` of `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js`: declare `const searchPerformed = ref(false);` next to the existing refs, and in `search()` set `searchPerformed.value = true;` before `state.reload()` (research.md R1). Do not set it in the `useRequest` loader or on mount, and never reset it to `false`
- [ ] T004 Create the Playwright spec skeleton `e2e/tests/owner-search-empty-message.spec.ts` with `import { test, expect } from '@playwright/test';`, a `test.describe('US-17 owner search empty-result message', …)` block, and a `beforeEach` that does `page.goto('/owners')` and waits for `page.getByLabel('Last name')` to be visible. Follow `e2e/README.md` and `contracts/owners-page-ui.md` locators (`getByLabel`, `getByRole`, `getByText`), no CSS chains, no `waitForTimeout`, read-only against sample data

**Checkpoint**: Flag exists and is set by searches; test file exists. User story work can begin.

---

## Phase 3: User Story 1 - See that a search found nobody (Priority: P1) 🎯 MVP

**Goal**: After a submitted search finishes with zero owners, the results area shows exactly "No owners found" with no owner rows.

**Independent Test**: Open `/owners`, search for `Zzzzzz`, check "No owners found" is shown and no owner rows are listed; then search `Qqqqqq` and check it is still shown (spec US1, contract C3).

### Tests for User Story 1

> Write these first and confirm the logic they describe before implementation.

- [ ] T005 [US1] In `e2e/tests/owner-search-empty-message.spec.ts` add test "search with no match shows No owners found": fill `getByLabel('Last name')` with `Zzzzzz`, click `getByRole('button', { name: 'Search' })`, assert `getByText('No owners found', { exact: true })` is visible and `getByRole('link', { name: 'George Franklin' })` has count 0 (contract C3, SC-001)
- [ ] T006 [US1] In `e2e/tests/owner-search-empty-message.spec.ts` add test "a second no-match search still shows the message": search `Zzzzzz`, assert message visible, then search `Qqqqqq`, assert message is visible again after it finishes (spec US1 scenario 2)

### Implementation for User Story 1

- [ ] T007 [US1] In `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js` import `computed` from `'vue'` and add the derived value per `data-model.md` → `Owner search state.showNoOwnersMessage` (built from `Owner search state.searchPerformed`, `Owner search state.loading`, `Owner search state.failed`, `Owner search state.searchError` and `Owner search state.owners`; research.md R2). Return `showNoOwnersMessage` from `setup()`
- [ ] T008 [US1] In the template of `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js` change only the `v-if` of the existing `<tr><td colspan="5">No owners found</td></tr>` row from `owners.length === 0` to `showNoOwnersMessage`. Keep the row's position and its exact text per `data-model.md` → Validation rules (message text) (research.md R4)

**Checkpoint**: Searching `Zzzzzz` shows "No owners found". US1 is functional and testable on its own.

---

## Phase 4: User Story 2 - Matching and cleared searches do not show the message (Priority: P1)

**Goal**: Searches that return owners, and cleared (empty / whitespace) searches that list everyone, never show the message.

**Independent Test**: Search `Franklin` → George Franklin listed, no message. Clear the field and submit → all owners listed, no message (spec US2, contract C4, C5).

### Tests for User Story 2

- [ ] T009 [US2] In `e2e/tests/owner-search-empty-message.spec.ts` add test "matching search lists owner without message": search `Franklin`, wait for `getByRole('link', { name: 'George Franklin' })` to be visible, then assert `getByText('No owners found', { exact: true })` has count 0 (contract C4; research.md R6: anchor on a visible element before checking absence)
- [ ] T010 [US2] In `e2e/tests/owner-search-empty-message.spec.ts` add test "clearing the search lists all owners without message": search `Zzzzzz`, assert message visible, then `fill('')` the Last name field and click Search, wait for the George Franklin link to be visible, assert message count 0 (contract C5, spec US2 scenario 2)
- [ ] T011 [US2] In `e2e/tests/owner-search-empty-message.spec.ts` add test "matching search after a no-match search hides the message": search `Zzzzzz`, assert message visible, then search `Franklin`, wait for George Franklin link, assert message count 0 (spec US2 scenario 3)

### Implementation for User Story 2

- [ ] T012 [US2] Review `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js` and confirm that the `showNoOwnersMessage` computed from T007 is false whenever `owners` is non-empty, and that `search()` still trims the term into `submittedTerm` and the loader still calls `OWNERS_URL` without `lastName` for an empty term, so a whitespace-only search behaves like a cleared one (FR-002, FR-004, FR-007; `data-model.md` → `Owner search state.submittedTerm`). Make no further code change unless this check fails

**Checkpoint**: US1 and US2 both work; the message never appears next to real results.

---

## Phase 5: User Story 3 - No message before any search (Priority: P2)

**Goal**: On first load (or after navigating away and back), the message is hidden until a search is submitted, even if the list is empty.

**Independent Test**: Open or reload `/owners` without searching and check "No owners found" is not shown (spec US3, contract C1, C9).

### Tests for User Story 3

- [ ] T013 [US3] In `e2e/tests/owner-search-empty-message.spec.ts` add test "first load shows no message": after the `beforeEach` navigation, wait for `getByRole('link', { name: 'George Franklin' })` to be visible, then assert `getByText('No owners found', { exact: true })` has count 0 (contract C1)
- [ ] T014 [US3] In `e2e/tests/owner-search-empty-message.spec.ts` add test "returning to the page resets the state": search `Zzzzzz`, assert message visible, navigate to Home (`getByRole('link', { name: 'Home' })` or `page.goto('/')`), then back via `page.goto('/owners')`, wait for the George Franklin link, assert message count 0 (contract C9)

### Implementation for User Story 3

- [ ] T015 [US3] Review `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js` and confirm the initial load runs through `useRequest`'s mount path and never calls `search()`, so `data-model.md` → `Owner search state.searchPerformed` stays `false` on first load and on every new visit (component re-created per route entry; research.md R1, FR-003). Make no further code change unless this check fails

**Checkpoint**: All three user stories work independently.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Edge cases, scope checks and the build gate.

- [ ] T016 Review the edge cases in `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js` against `contracts/owners-page-ui.md` C2, C7 and C8: message hidden while loading (`data-model.md` → `Owner search state.loading`), on a 400 (`data-model.md` → `Owner search state.searchError`; `owners` must not be cleared on 400, research.md R3) and on request failure (`data-model.md` → `Owner search state.failed`); validation message and `<load-failure>` stay unchanged (FR-005, FR-006)
- [ ] T017 [P] Run `npx playwright test --list` in `e2e/` and confirm `owner-search-empty-message.spec.ts` lists all 7 tests with no compile errors (quickstart.md §2)
- [ ] T018 Run `./mvnw -B verify -pl spring-petclinic-api-gateway -am` from the repo root and confirm `BUILD SUCCESS` with no skipped tests (FR-009, quickstart.md §1)
- [ ] T019 [P] Run `git diff --stat` and confirm only `spring-petclinic-api-gateway/src/main/resources/static/scripts/pages/OwnersPage.js`, `e2e/tests/owner-search-empty-message.spec.ts` and files under `specs/US-17-show-a-message-when-the-owner-search-fin/` changed (FR-008; no `useRequest.js`, Java, config or protected-file edits). Do not commit
- [ ] T020 (Optional, needs a running stack) Walk through the manual browser check in `specs/US-17-show-a-message-when-the-owner-search-fin/quickstart.md` §3 steps 1–7 against `http://localhost:8085/owners`, and if available run `BASE_URL=http://localhost:8085 npx playwright test tests/owner-search-empty-message.spec.ts` in `e2e/`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies.
- **Foundational (Phase 2)**: Depends on Setup. Blocks all user stories.
- **US1 (Phase 3)**: Depends on Phase 2. Delivers the computed + template change (T007, T008) that US2 and US3 rely on.
- **US2 (Phase 4)**: Depends on Phase 2; its implementation check (T012) depends on T007. Tests T009–T011 can be written as soon as T004 is done.
- **US3 (Phase 5)**: Depends on Phase 2; its implementation check (T015) depends on T003. Tests T013–T014 can be written as soon as T004 is done.
- **Polish (Phase 6)**: Depends on all stories.

### Story completion order

```text
T001/T002 → T003, T004 → US1 (T005–T008) → US2 (T009–T012) → US3 (T013–T015) → Polish (T016–T020)
```

### Within Each User Story

- Write the e2e tests first, then the implementation or review task.
- All e2e tests share `e2e/tests/owner-search-empty-message.spec.ts`, and all code tasks share `OwnersPage.js`, so tasks on the same file run in order.

### Parallel Opportunities

- T001 and T002 (Maven build vs. e2e tooling).
- T003 (`OwnersPage.js`) and T004 (spec file) touch different files and can run together, though they are not marked [P] because both are foundational blockers.
- Once T004 exists, test tasks (T005, T006, T009–T011, T013, T014) can be written alongside code tasks (T007, T008), since they are in different files. Test tasks themselves are in one file and must be added one after another.
- T017 and T019 in Polish.

---

## Parallel Example: User Story 1

```bash
# Developer A (spec file):
Task: "T005 [US1] Add 'search with no match shows No owners found' test in e2e/tests/owner-search-empty-message.spec.ts"
Task: "T006 [US1] Add 'a second no-match search still shows the message' test in e2e/tests/owner-search-empty-message.spec.ts"

# Developer B (component), at the same time:
Task: "T007 [US1] Add showNoOwnersMessage computed in OwnersPage.js"
Task: "T008 [US1] Switch the 'No owners found' row v-if to showNoOwnersMessage in OwnersPage.js"
```

## Parallel Example: User Story 2 / 3

```bash
# Spec-file tests for US2 and US3 can be written while T012 / T015 reviews run on OwnersPage.js:
Task: "T009–T011 [US2] tests in e2e/tests/owner-search-empty-message.spec.ts"
Task: "T012 [US2] review OwnersPage.js"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1: Setup (baseline build, e2e list).
2. Phase 2: Foundational (`searchPerformed` flag, spec skeleton).
3. Phase 3: US1 (computed + `v-if` change, no-match tests).
4. **STOP and VALIDATE**: `Zzzzzz` shows "No owners found".

Note: US2 is also P1. The MVP is only shippable with US2 verified too, because the message must never appear next to real results.

### Incremental Delivery

1. Setup + Foundational → ready.
2. US1 → message appears for empty searches.
3. US2 → confirmed hidden for matching and cleared searches.
4. US3 → confirmed hidden before any search and after returning to the page.
5. Polish → edge cases, `--list`, Maven gate, scope check.

---

## Notes

- [P] tasks = different files, no dependencies.
- Exact message text: `No owners found` (`data-model.md` → Validation rules).
- No new dependencies, no Java changes, no changes to `useRequest.js` or `client.js`.
- This run makes no commits or branch changes; commits (when made later) must start with `US-17`.
