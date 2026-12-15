---

description: "Task list for US-14 Reject a Pet with a Future Birth Date"
---

# Tasks: Reject a Pet with a Future Birth Date

**Input**: Design documents from `specs/US-14-reject-a-pet-with-a-future-birth-date/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/pets-api.md, quickstart.md

**Tests**: REQUESTED — spec FR-010 requires automated tests in `PetResourceTest` (existing `@WebMvcTest` + `@MockitoBean` + MockMvc style). Within each story, write/strengthen the tests first and confirm they fail before wiring the check.

**Organization**: Tasks are grouped by user story so each story can be implemented and tested independently.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (US1, US2, US3)

## Path Conventions

Single Maven module (customers-service). Abbreviations used below:

- `WEB` = `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web`
- `TEST` = `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web`

No other files are changed (no `model/`, DB scripts, `application.yml`, pom or protected files — plan.md Constitution Check V).

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Confirm a green baseline before changing anything. No new project, dependency or config is needed.

- [ ] T001 Run `./mvnw -B verify -pl spring-petclinic-customers-service -am` from the repo root and record that the existing customers-service tests pass (baseline for FR-011), touching no files under `spring-petclinic-customers-service/`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: The single shared rule (data-model.md Rule BD-1) and the way its message reaches the 400 body. Both US1 and US2 depend on this.

**⚠️ CRITICAL**: No user story wiring can begin until this phase is complete.

- [X] T002 [P] In `WEB/PetRequest.java`, remove the `@PastOrPresent` annotation and its `jakarta.validation.constraints.PastOrPresent` import from `birthDate` (data-model.md `PetRequest.birthDate`; research R1/R2); keep `@JsonFormat(pattern = "yyyy-MM-dd")` on it and leave `PetRequest.name` (data-model.md `PetRequest.name`) and `PetRequest.typeId` (data-model.md `PetRequest.typeId`) unchanged
- [X] T003 In `WEB/PetResource.java`, add a constant `BIRTH_DATE_IN_FUTURE_MESSAGE = "Birth date cannot be in the future"` and a private method `checkBirthDateNotInFuture(PetRequest petRequest)` implementing data-model.md Rule BD-1 for `PetRequest.birthDate`: skip when null; otherwise compute `birthDate().toInstant().atZone(ZoneOffset.UTC).toLocalDate()` and, if it `isAfter(LocalDate.now())`, throw `new ResponseStatusException(HttpStatus.BAD_REQUEST, BIRTH_DATE_IN_FUTURE_MESSAGE)` (plan.md implementation note 1; research R2). Do not call it yet; no service layer or new class
- [X] T004 In `WEB/PetResource.java`, add a controller-local `@ExceptionHandler(ResponseStatusException.class)` method returning `ex.getBody()` as a `ProblemDetail` so the response is `application/problem+json` with `detail` = the message, per contracts/pets-api.md "400 response body" and research R3 (no `@ControllerAdvice`, no `application.yml` change)

**Checkpoint**: Module compiles (`./mvnw -B test-compile -pl spring-petclinic-customers-service -am`); the rule exists once and is ready to be called by both handlers.

---

## Phase 3: User Story 1 - Registering a new pet with a future birth date is refused (Priority: P1) 🎯 MVP

**Goal**: `POST /owners/{ownerId}/pets` with a birth date later than today returns 400 with "Birth date cannot be in the future" and stores nothing (FR-001, FR-003, FR-004).

**Independent Test**: POST a pet for owner 2 with birth date tomorrow → 400, `$.detail` equals the message, `petRepository.save` never called.

### Tests for User Story 1 ⚠️

> Write these first; they MUST fail (missing `$.detail` / save assertions) before T007.

- [X] T005 [US1] In `TEST/PetResourceTest.java`, strengthen the existing `shouldRejectFuturePetBirthdayOnPost` (one year ahead): stub `ownerRepository.findById(2)` with an owner, and additionally assert `jsonPath("$.detail").value("Birth date cannot be in the future")` and `verify(petRepository, never()).save(any(Pet.class))` (research R4; quickstart table row 1)
- [X] T006 [US1] In `TEST/PetResourceTest.java`, add `shouldRejectPetBirthdayOfTomorrowOnPost` using `LocalDate.now().plusDays(1)` (smallest future value, spec Edge Cases) asserting 400, the `$.detail` message, and `verify(petRepository, never()).save(any(Pet.class))`

### Implementation for User Story 1

- [X] T007 [US1] In `WEB/PetResource.java`, call `checkBirthDateNotInFuture(petRequest)` as the first statement of `processCreationForm`, before `ownerRepository.findById` (FR-004; contracts/pets-api.md: future date returns 400 even if owner is unknown)
- [ ] T008 [US1] Run `./mvnw -B test -pl spring-petclinic-customers-service -am -Dtest=PetResourceTest -Dsurefire.failIfNoSpecifiedTests=false` and confirm T005/T006 pass in `TEST/PetResourceTest.java`

**Checkpoint**: Create path enforces the rule; US1 is independently demonstrable.

---

## Phase 4: User Story 2 - Changing an existing pet's birth date to the future is refused (Priority: P1)

**Goal**: `PUT /owners/*/pets/{petId}` with a birth date later than today returns 400 with the same message; the pet is not loaded, modified or saved (FR-002, FR-003, FR-004, FR-007).

**Independent Test**: PUT pet 2 with birth date tomorrow → 400, `$.detail` equals the message, `save` never called, the stubbed pet keeps its original birth date.

### Tests for User Story 2 ⚠️

> Write these first; they MUST fail before T011.

- [X] T009 [US2] In `TEST/PetResourceTest.java`, strengthen the existing `shouldRejectFuturePetBirthdayOnUpdate`: stub `petRepository.findById(2)` with a pet from `setupPet()` whose birth date is pre-set to a known past `Date` (e.g. 2020-01-01), and additionally assert `jsonPath("$.detail").value("Birth date cannot be in the future")`, `verify(petRepository, never()).save(any(Pet.class))`, and that `pet.getBirthDate()` and `pet.getName()` are unchanged (spec US2 scenario 2; quickstart table row 2)
- [X] T010 [US2] In `TEST/PetResourceTest.java`, add `shouldRejectPetBirthdayOfTomorrowOnUpdate` using `LocalDate.now().plusDays(1)` asserting 400, the `$.detail` message, and `verify(petRepository, never()).save(any(Pet.class))`

### Implementation for User Story 2

- [X] T011 [US2] In `WEB/PetResource.java`, call the same `checkBirthDateNotInFuture(petRequest)` as the first statement of `processUpdateForm`, before `findPetById(petId)` (FR-004, FR-007 — single shared rule)
- [ ] T012 [US2] Run `./mvnw -B test -pl spring-petclinic-customers-service -am -Dtest=PetResourceTest -Dsurefire.failIfNoSpecifiedTests=false` and confirm T009/T010 pass in `TEST/PetResourceTest.java`

**Checkpoint**: Both create and update reject future dates with the same message; nothing is stored.

---

## Phase 5: User Story 3 - Today's and past birth dates keep working as before (Priority: P2)

**Goal**: Today's date and past dates are accepted on create (201) and update (204) exactly as before (FR-005, FR-006, FR-008).

**Independent Test**: Create with today and with a past date → 201; update to today and to a past date → 204 with `save` called.

### Tests for User Story 3

> These guard existing behaviour; they should pass once Phase 2 is done (they would fail on servers east of UTC with the old `@PastOrPresent` for the "today" case — research R2).

- [X] T013 [US3] In `TEST/PetResourceTest.java`, add `shouldCreatePetWithTodayBirthDate` (`LocalDate.now().toString()`) in the style of `shouldCreatePetWithoutBodyId`: stub owner, pet type and `save`; expect 201 and `jsonPath("$.name")`; `verify(petRepository).save(any(Pet.class))` (spec US3 scenario 1)
- [X] T014 [US3] In `TEST/PetResourceTest.java`, add `shouldCreatePetWithPastBirthDate` (e.g. `LocalDate.now().minusYears(2)`) expecting 201 and `save` called (spec US3 scenario 2); keep the existing `shouldCreatePetWithoutBodyId` unchanged
- [X] T015 [US3] In `TEST/PetResourceTest.java`, add `shouldUpdatePetWithTodayBirthDate` and `shouldUpdatePetWithPastBirthDate` in the style of `shouldUpdatePetUsingPathIdWithoutBodyId`: expect 204, `verify(petRepository).save(pet)`, and the pet's name updated (spec US3 scenario 3); keep existing update/404 tests unchanged
- [ ] T016 [US3] Run `./mvnw -B test -pl spring-petclinic-customers-service -am -Dtest=PetResourceTest -Dsurefire.failIfNoSpecifiedTests=false` and confirm T013–T015 and all pre-existing `PetResourceTest` tests pass

**Checkpoint**: All three stories verified together in `PetResourceTest`.

---

## Phase 6: Polish & Cross-Cutting Concerns

- [X] T017 Review `WEB/PetResource.java` and `WEB/PetRequest.java`: no unused imports (e.g. `PastOrPresent`), new imports (`java.time.LocalDate`, `java.time.ZoneOffset`, `org.springframework.http.ProblemDetail`, `org.springframework.web.server.ResponseStatusException`) present, message defined once, existing 404 (`ResourceNotFoundException`) behaviour untouched
- [ ] T018 Run the gate `./mvnw -B verify -pl spring-petclinic-customers-service -am` (quickstart.md §1) and confirm `BUILD SUCCESS` with all existing and new customers-service tests passing (FR-011, SC-004)
- [X] T019 Confirm via `git status` that only `WEB/PetResource.java`, `WEB/PetRequest.java`, `TEST/PetResourceTest.java` and `specs/US-14-reject-a-pet-with-a-future-birth-date/tasks.md` changed; do not commit or switch branches (run rules)

---

## Phase 7: Review Fixes

**Purpose**: Changes requested by the code review. T005 and T009 are delivered as *new* tests; the original `shouldRejectFuturePetBirthdayOnPost` / `shouldRejectFuturePetBirthdayOnUpdate` are kept exactly as on `main` (SC-004 "unchanged").

- [X] T020 In `TEST/PetResourceTest.java`, restore `shouldRejectFuturePetBirthdayOnPost` and `shouldRejectFuturePetBirthdayOnUpdate` to their `main` versions; add `shouldRejectFutureBirthDateOnPostBeforeOwnerLookup` and `shouldRejectFutureBirthDateOnUpdateBeforeLoadingPetAndKeepPetUnchanged` carrying the stronger assertions
- [X] T021 In `TEST/PetResourceTest.java`, make every new rejection test assert `verify(..., never()).findById(anyInt())` on the owner and/or pet repository, so the date check is proven to run before any lookup (FR-004)
- [X] T022 In `TEST/PetResourceTest.java`, add `shouldCreatePetWithoutBirthDateAsBefore` and `shouldUpdatePetWithoutBirthDateAsBefore` (FR-008)
- [X] T023 In `WEB/PetResource.java`, narrow the `@ExceptionHandler` so it renders only the future-birth-date 400 and rethrows any other `ResponseStatusException` to Spring's default resolution
- [X] T024 Remove conversational text from `analysis.md` so it contains only the report

---

## Phase 8: Review Fixes (round 2)

**Purpose**: Second code review. spec.md and plan.md are intentionally left unchanged in this round (run instructions), so the spec/plan findings are recorded in the implementation report, not fixed here.

- [X] T025 In `WEB/PetResource.java`, replace the message-string match: `checkBirthDateNotInFuture` throws a private nested `BirthDateInFutureException`, and `@ExceptionHandler(BirthDateInFutureException.class)` returns `ProblemDetail.forStatusAndDetail(BAD_REQUEST, message)` directly (no rethrow path)
- [X] T026 In `TEST/PetResourceTest.java`, replace the vacuous "pet unchanged" test with `shouldRejectFutureBirthDateOnUpdateWithoutLoadingOrSavingPet` (no stubbed pet; asserts `findById`, `findPetTypeById` and `save` are never called)
- [X] T027 In `TEST/PetResourceTest.java`, assert `Content-Type: application/problem+json` in all four new rejection tests (contracts/pets-api.md "400 response body")

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: none.
- **Foundational (Phase 2)**: after Setup; BLOCKS all stories (the shared check T003 and handler T004).
- **US1 (Phase 3)** and **US2 (Phase 4)**: both depend only on Phase 2; logically independent of each other, but they edit the same two files (`PetResource.java`, `PetResourceTest.java`), so run them sequentially (US1 → US2).
- **US3 (Phase 5)**: depends on Phase 2 (T002 removes the instant-based `@PastOrPresent`); independent of US1/US2 in behaviour, same test file → sequential.
- **Polish (Phase 6)**: after all stories.

### Story completion order

```text
T001 → (T002 ∥ T003 → T004) → US1 (T005–T008) → US2 (T009–T012) → US3 (T013–T016) → T017–T019
```

### Within Each User Story

- Tests first (fail) → wire the check → run tests.

### Parallel Opportunities

- **T002** (`PetRequest.java`) ∥ **T003/T004** (`PetResource.java`) — different files.
- All other tasks touch `PetResource.java` or `PetResourceTest.java` and are kept sequential to avoid edit conflicts.

---

## Parallel Example: Phase 2

```text
Task: "T002 Remove @PastOrPresent from birthDate in WEB/PetRequest.java"
Task: "T003 Add checkBirthDateNotInFuture + message constant in WEB/PetResource.java"   (then T004 in same file)
```

## Parallel Example: User Stories

```text
# Single-developer, same files → sequential. With two people on separate worktrees:
Dev A: US1 tests + create wiring (T005–T008)
Dev B: US3 regression tests (T013–T016)  # merge PetResourceTest.java edits afterwards
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1 baseline → Phase 2 shared rule.
2. Phase 3 (US1): create path rejects future dates with the message, nothing saved.
3. **STOP and VALIDATE**: run `PetResourceTest`.

### Incremental Delivery

1. + US2 → update path closed (both P1 stories are needed to fully satisfy the intent; ship together).
2. + US3 → regression coverage for today/past.
3. Polish → full `verify` gate.

---

## Notes

- Field constraints are canonical in data-model.md (`PetRequest.birthDate`, Rule BD-1); tasks cite rather than restate them.
- "Today" = `LocalDate.now()` (JVM default zone, FR-009); incoming date read in UTC (research R2).
- Missing birth date (`null`) stays accepted (FR-008) — the check skips null.
- Do not commit; do not create/switch/merge/push branches.
