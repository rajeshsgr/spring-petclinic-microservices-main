---

description: "Task list for US-15: Reject Pets with Blank or Overly Long Names"
---

# Tasks: Reject Pets with Blank or Overly Long Names

**Input**: Design documents from `specs/US-15-pet-names-sometimes-look-wrong-we-should/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/pets-api.md, quickstart.md

**Tests**: Required. FR-010 and Constitution IV ask for JUnit 5 tests for the changed endpoints. Within each story, write the tests first and confirm they fail before implementing.

**Organization**: Tasks are grouped by user story so each story can be implemented and tested on its own.

**Rules for this run**: The branch `feature/US-15-pet-names-sometimes-look-wrong-we-should` is already checked out. Do not create, switch, merge or push branches, and do not commit.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies on incomplete tasks)
- **[Story]**: Which user story this task belongs to (US1, US2, US3)

## Path Conventions

Module: `spring-petclinic-customers-service`. Abbreviations used below:

- `PetResource.java` = `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/PetResource.java`
- `PetRequest.java` = `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/PetRequest.java`
- `PetResourceTest.java` = `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/PetResourceTest.java`

Do not touch any other file or module (plan.md "Not touched"; Constitution III and V).

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Confirm the starting point. No new project, dependency or config is needed.

- [ ] T001 Run `./mvnw -B verify -pl spring-petclinic-customers-service -am` from the repository root and record that the existing customers-service suite (including the US-14 birth-date tests in `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/PetResourceTest.java`) passes before any change

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: The shared error plumbing and request-type change that all three stories use.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete.

- [X] T002 [P] Remove `@Size(min = 1)` and the now-unused `jakarta.validation.constraints.Size` import from the `name` component of the `PetRequest` record in `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/PetRequest.java`, so that the explicit check is the only rule for `data-model.md` `PetRequest.name` (research R2). Leave `birthDate`, `typeId` and the `@Valid` annotations on the controller parameters unchanged
- [X] T003 In `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/PetResource.java`, next to `BIRTH_DATE_IN_FUTURE_MESSAGE`, add package-private constants `PET_NAME_BLANK_MESSAGE = "Pet name must not be blank"`, `PET_NAME_TOO_LONG_MESSAGE = "Pet name must be at most 30 characters"` and `MAX_PET_NAME_LENGTH = 30`; add a `private static final class InvalidPetNameException extends RuntimeException` taking the message, and a controller-local `@ExceptionHandler(InvalidPetNameException.class) ProblemDetail handleInvalidPetName(...)` returning `ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage())`, with short Javadoc in the style of the US-14 handler (research R4, contracts/pets-api.md "400 response body"). Add an empty-bodied `private void checkPetName(PetRequest petRequest)` stub to be filled in by the stories. Do not change `BirthDateInFutureException` or its handler
- [X] T004 [P] In `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/PetResourceTest.java`, add test constants `PET_NAME_BLANK_MESSAGE` and `PET_NAME_TOO_LONG_MESSAGE` (literal strings from spec FR-001/FR-003, alongside the existing `BIRTH_DATE_IN_FUTURE_MESSAGE`) and two private helpers that send a JSON body with a given name (and `typeId` 1, a past `birthDate`) via `POST /owners/1/pets` and `PUT /owners/*/pets/1`, plus a helper that asserts status 400, content type `application/problem+json` and `$.detail` equal to an expected message. The helpers must support a `null` name and a body with the `name` field omitted

**Checkpoint**: Module still compiles and all existing tests pass; no behavior has changed yet.

---

## Phase 3: User Story 1 - Registering a pet without a name is refused (Priority: P1) 🎯 MVP

**Goal**: `POST /owners/{ownerId}/pets` with a missing, null, empty or whitespace-only name returns 400 `Pet name must not be blank`, and no pet is added (FR-001, FR-006, FR-008).

**Independent Test**: For owner 1, POST a pet with `""`, `"   "`, `null`, and no `name` field. Each returns 400 with `detail` = `Pet name must not be blank`; `ownerRepository.findById` and `petRepository.save` are never called.

### Tests for User Story 1 ⚠️

> Write these first and confirm they fail before T006.

- [X] T005 [US1] Add to `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/PetResourceTest.java` the tests `shouldRejectEmptyPetNameOnPost`, `shouldRejectWhitespaceOnlyPetNameOnPost`, `shouldRejectNullPetNameOnPost` and `shouldRejectMissingPetNameOnPost`. Each asserts 400, `application/problem+json`, `$.detail` = `PET_NAME_BLANK_MESSAGE`, and `verify(ownerRepository, never()).findById(anyInt())` plus `verify(petRepository, never()).save(any())` (spec US1 scenarios 1–3, quickstart table row 1)

### Implementation for User Story 1

- [X] T006 [US1] In `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/PetResource.java`, implement the blank rule of `data-model.md` `PetRequest.name` (rule 1) in `checkPetName`: throw `new InvalidPetNameException(PET_NAME_BLANK_MESSAGE)` when `name == null || name.isBlank()`. Call `checkPetName(petRequest)` as the first statement of `processCreationForm`, before `checkBirthDateNotInFuture` and before `ownerRepository.findById` (plan Implementation Note 2, research R5). Do not trim or otherwise modify the name passed to `save` (FR-005)
- [ ] T007 [US1] Run `./mvnw -B verify -pl spring-petclinic-customers-service -am` and confirm the T005 tests and all existing tests in `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/PetResourceTest.java` pass

**Checkpoint**: Creating a nameless pet is refused; valid creates behave as before.

---

## Phase 4: User Story 2 - Clearing an existing pet's name is refused (Priority: P1)

**Goal**: `PUT /owners/*/pets/{petId}` with a missing, null, empty or whitespace-only name returns 400 `Pet name must not be blank`, and the stored pet is untouched (FR-002, FR-006, FR-008).

**Independent Test**: PUT pet 1 with `""` and with `"   "`. Each returns 400 with `detail` = `Pet name must not be blank`; `petRepository.findById` and `petRepository.save` are never called, so no stored field can change.

### Tests for User Story 2 ⚠️

> Write these first and confirm they fail before T009.

- [X] T008 [US2] Add to `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/PetResourceTest.java` the tests `shouldRejectEmptyPetNameOnUpdateWithoutLoadingOrSavingPet`, `shouldRejectWhitespaceOnlyPetNameOnUpdateWithoutLoadingOrSavingPet` and `shouldRejectNullPetNameOnUpdate`. Each asserts 400, `application/problem+json`, `$.detail` = `PET_NAME_BLANK_MESSAGE`, and `verify(petRepository, never()).findById(anyInt())` plus `verify(petRepository, never()).save(any())`, proving the stored name and other fields stay unchanged (spec US2 scenarios 1–2, quickstart table row 2)

### Implementation for User Story 2

- [X] T009 [US2] In `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/PetResource.java`, call `checkPetName(petRequest)` as the first statement of `processUpdateForm`, before `checkBirthDateNotInFuture` and `findPetById`, so `data-model.md` `PetRequest.name` is enforced on update exactly as on create (plan Implementation Note 2). If US1 has not been done yet, implement the blank rule in `checkPetName` as described in T006
- [ ] T010 [US2] Run `./mvnw -B verify -pl spring-petclinic-customers-service -am` and confirm the T008 tests and all existing update tests (e.g. `shouldUpdatePetUsingPathIdWithoutBodyId`, `shouldReturnNotFoundWhenUpdatingNonexistentPathPet`) pass

**Checkpoint**: Blank names are refused on both create and update.

---

## Phase 5: User Story 3 - Names longer than 30 characters are refused (Priority: P2)

**Goal**: Create or update with a non-blank name longer than 30 characters returns 400 `Pet name must be at most 30 characters`; names of 1–30 characters work exactly as today; blank wins over too long; length is counted without trimming (FR-003, FR-004, FR-005, FR-007).

**Independent Test**: POST a 31-character name (400, length message, no save), POST a 30-character name (201, name returned exactly as sent), PUT a 31-character name (400, length message, no `findById`/`save`).

### Tests for User Story 3 ⚠️

> Write these first and confirm the 31-character and trailing-space-31 cases fail before T012.

- [X] T011 [US3] Add to `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web/PetResourceTest.java`:
  - `shouldRejectPetNameLongerThan30CharactersOnPost`: 400, `$.detail` = `PET_NAME_TOO_LONG_MESSAGE`, no owner `findById`, no `save`.
  - `shouldRejectPetNameLongerThan30CharactersOnUpdateWithoutLoadingOrSavingPet`: 400, length message, no `findById`, no `save`.
  - `shouldCreatePetWithExactly30CharacterName`: stub `ownerRepository.findById(1)` and `petRepository.save(any())` (return the argument); expect 201 and `$.name` equal to the 30-character input; capture the saved `Pet` and assert its name equals the input.
  - `shouldReportBlankMessageForThirtyOneSpaces`: POST 31 spaces → 400 with `PET_NAME_BLANK_MESSAGE` (FR-004).
  - `shouldRejectNameWithTrailingSpacesTotalling31Characters`: 29 characters + 2 spaces → 400 with `PET_NAME_TOO_LONG_MESSAGE`.
  - `shouldAcceptNameWithTrailingSpacesTotalling30CharactersUnchanged`: 28 characters + 2 spaces → 201, saved name equals the input including the trailing spaces (FR-005).
  (spec US3 scenarios 1–3 and Edge Cases, quickstart table rows 3–8)

### Implementation for User Story 3

- [X] T012 [US3] In `checkPetName` in `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/PetResource.java`, implement rule 2 of `data-model.md` `PetRequest.name`: after the blank check, throw `new InvalidPetNameException(PET_NAME_TOO_LONG_MESSAGE)` when `name.length() > MAX_PET_NAME_LENGTH`. Use `String.length()` on the untrimmed value so an accepted name always fits `data-model.md` `Pet.name` (research R3). Keep the blank check first. If US1/US2 are not yet done, also implement the blank rule (T006) and the two call sites (T006, T009)
- [ ] T013 [US3] Run `./mvnw -B verify -pl spring-petclinic-customers-service -am` and confirm the T011 tests and all existing tests pass

**Checkpoint**: All three stories work; FR-010's five required cases are covered.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Final checks across all stories.

- [X] T014 Add a Javadoc comment to `checkPetName` in `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/PetResource.java` stating the rule order (blank first, then length on the untrimmed name), that it runs before any repository call, and that the name is never modified; remove the `checkPetName` stub note if any remains
- [X] T015 Review `git diff` and confirm only `PetResource.java`, `PetRequest.java`, `PetResourceTest.java` and `specs/US-15-pet-names-sometimes-look-wrong-we-should/tasks.md` changed: no new dependency in `spring-petclinic-customers-service/pom.xml`, no schema/data SQL change, no protected file (Jenkinsfile, `.github/`, `docker-compose.yml`, root `pom.xml`, `docs/architecture.md`), no new package or layer (Constitution II, III, V), and no existing test removed, skipped or disabled (Constitution IV)
- [ ] T016 Run the final gate `./mvnw -B verify -pl spring-petclinic-customers-service -am` and confirm `BUILD SUCCESS` with zero failures and zero skipped tests, and that every scenario in the `specs/US-15-pet-names-sometimes-look-wrong-we-should/quickstart.md` section 1 table has a passing test (SC-005). The manual curl check in quickstart section 2 is optional

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies.
- **Foundational (Phase 2)**: Depends on Setup. Blocks all user stories.
- **User Stories (Phases 3–5)**: Depend on Foundational. All three edit the same two files (`PetResource.java`, `PetResourceTest.java`), so run them in sequence: US1 → US2 → US3.
- **Polish (Phase 6)**: Depends on all user stories.

### User Story Dependencies

- **US1 (P1)**: Needs only Phase 2.
- **US2 (P1)**: Needs only Phase 2 for its own behavior. It reuses the blank rule from T006; T009 covers implementing it if US2 is done first.
- **US3 (P2)**: Needs only Phase 2. It extends `checkPetName`; T012 covers the blank rule and call sites if US1/US2 are not done yet. Its "blank wins" test relies on the blank rule.

### Within Each User Story

- Tests first, confirmed failing → implementation → module `verify`.

### Task Graph

```text
T001 → {T002, T003, T004} → T005 → T006 → T007
                                          ↓
                          T008 → T009 → T010
                                          ↓
                          T011 → T012 → T013 → T014 → T015 → T016
```

### Parallel Opportunities

- T002 (`PetRequest.java`) and T004 (`PetResourceTest.java`) can run in parallel with each other and with T003 (`PetResource.java`).
- No other parallel work: every story task edits `PetResource.java` or `PetResourceTest.java`.
- Within a story, the test task and the implementation task touch different files, but the implementation is meant to follow the failing tests, so they are not marked [P].

---

## Parallel Example: Phase 2 (Foundational)

```bash
# Different files, no dependencies between them:
Task: "T002 Remove @Size(min = 1) from PetRequest.name in PetRequest.java"
Task: "T003 Add constants, InvalidPetNameException and ProblemDetail handler in PetResource.java"
Task: "T004 Add test constants and request/assert helpers in PetResourceTest.java"
```

## Parallel Example: User Stories 1–3

Not applicable. All story tasks edit the same two files. Do them in sequence.

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1: confirm the baseline is green (T001).
2. Phase 2: shared plumbing (T002–T004).
3. Phase 3: US1 (T005–T007).
4. **Stop and validate**: blank names are refused on create, everything else unchanged.

### Incremental Delivery

1. Setup + Foundational → no behavior change, suite green.
2. + US1 → blank names refused on create (MVP).
3. + US2 → blank names refused on update, stored pet untouched.
4. + US3 → names over 30 characters refused; 30-character and trailing-space edge cases verified.
5. Polish → Javadoc, scope review, final gate.

---

## Notes

- `data-model.md` is the source for the name rules; tasks cite `PetRequest.name` and `Pet.name` instead of repeating them.
- Messages must match the spec exactly: `Pet name must not be blank`, `Pet name must be at most 30 characters`.
- Do not commit (rule for this run).
