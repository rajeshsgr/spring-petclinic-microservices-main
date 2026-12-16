# Implementation Report: US-15 Reject Pets with Blank or Overly Long Names

## Verdict

Ready with caveats: all code and test tasks are written and the module compiles (main + test), but no tests were run, so neither the new tests nor the existing customers-service suite has been confirmed green.

## What was built

In `spring-petclinic-customers-service`, `PetResource` now validates the pet name on `POST /owners/{ownerId}/pets` and `PUT /owners/*/pets/{petId}` as the first step of each handler, before the birth-date check and before any repository call. A null, missing, empty or whitespace-only name is refused with 400 `Pet name must not be blank`. Otherwise, a name longer than 30 characters (counted untrimmed) is refused with 400 `Pet name must be at most 30 characters`. The response is an `application/problem+json` `ProblemDetail`, the same form as the existing US-14 birth-date error, produced by a controller-local `@ExceptionHandler` for a private `InvalidPetNameException`. The redundant `@Size(min = 1)` on `PetRequest.name` was removed so the explicit check is the only name rule. The name is never trimmed or modified. `PetResourceTest` gained 13 new `@WebMvcTest` tests plus request/assert helpers.

## Coverage

Files (all under `spring-petclinic-customers-service/src/.../customers/web/`):
`PetResource.java` (main), `PetRequest.java` (main), `PetResourceTest.java` (test).

### Tasks (tasks.md)

| Task | Status | Implemented in |
|------|--------|----------------|
| T001 Baseline `verify` before changes | **Not done** (tests not run, per instructions) | — |
| T002 Remove `@Size(min = 1)` + import from `PetRequest.name` | Done | `PetRequest.java` |
| T003 Constants, `InvalidPetNameException`, `handleInvalidPetName`, `checkPetName` | Done (stub filled directly by T006/T012) | `PetResource.java` |
| T004 Test constants and POST/PUT/assert helpers (null and omitted name supported) | Done | `PetResourceTest.java`: `PET_NAME_BLANK_MESSAGE`, `PET_NAME_TOO_LONG_MESSAGE`, `postPetWithName`, `postPetWithoutName`, `putPetWithName`, `petJson`, `assertNameProblem`, `assertNameRejectedOnPost`, `assertNameRejectedOnPut` |
| T005 US1 tests (empty/whitespace/null/missing on POST) | Done | `shouldRejectEmptyPetNameOnPost`, `shouldRejectWhitespaceOnlyPetNameOnPost`, `shouldRejectNullPetNameOnPost`, `shouldRejectMissingPetNameOnPost` |
| T006 Blank rule + call in `processCreationForm` first | Done | `PetResource.checkPetName`, `processCreationForm` |
| T007 Run `verify` for US1 | **Not done** (tests not run) | — |
| T008 US2 tests (empty/whitespace/null on PUT) | Done | `shouldRejectEmptyPetNameOnUpdateWithoutLoadingOrSavingPet`, `shouldRejectWhitespaceOnlyPetNameOnUpdateWithoutLoadingOrSavingPet`, `shouldRejectNullPetNameOnUpdate` |
| T009 Call `checkPetName` first in `processUpdateForm` | Done | `PetResource.processUpdateForm` |
| T010 Run `verify` for US2 | **Not done** (tests not run) | — |
| T011 US3 tests (31 chars POST/PUT, 30 chars, 31 spaces, 29+2, 28+2) | Done | `shouldRejectPetNameLongerThan30CharactersOnPost`, `shouldRejectPetNameLongerThan30CharactersOnUpdateWithoutLoadingOrSavingPet`, `shouldCreatePetWithExactly30CharacterName`, `shouldReportBlankMessageForThirtyOneSpaces`, `shouldRejectNameWithTrailingSpacesTotalling31Characters`, `shouldAcceptNameWithTrailingSpacesTotalling30CharactersUnchanged` |
| T012 Length rule (untrimmed, after blank) | Done | `PetResource.checkPetName` |
| T013 Run `verify` for US3 | **Not done** (tests not run) | — |
| T014 Javadoc on `checkPetName` | Done | `PetResource.checkPetName` Javadoc |
| T015 Review scope of diff | Done (via `git status --short` / `git diff --stat`: only the 3 Java files above changed, plus `tasks.md` and this report; no pom, SQL, protected file, or new package; no existing test removed or disabled) | — |
| T016 Final `verify` gate | **Not done** (tests not run) | — |

### Acceptance criteria (spec.md)

| Criterion | Status | Implemented by / tested by |
|-----------|--------|----------------------------|
| US1-1 Empty name on create → 400 blank, no pet added | Implemented, test written | `checkPetName`; `shouldRejectEmptyPetNameOnPost` |
| US1-2 Whitespace-only name on create → 400 blank | Implemented, test written | `shouldRejectWhitespaceOnlyPetNameOnPost` |
| US1-3 Missing/null name on create → 400 blank | Implemented, test written | `shouldRejectNullPetNameOnPost`, `shouldRejectMissingPetNameOnPost` |
| US2-1 Empty/whitespace name on update → 400 blank | Implemented, test written | `shouldRejectEmptyPetNameOnUpdate…`, `shouldRejectWhitespaceOnlyPetNameOnUpdate…`, `shouldRejectNullPetNameOnUpdate` |
| US2-2 Stored pet unchanged after refused update | Implemented, test written (indirect: asserts `findById` and `save` never called; no read-back against a real DB) | same tests as US2-1 |
| US3-1 31-char name on create → 400 length | Implemented, test written | `shouldRejectPetNameLongerThan30CharactersOnPost` |
| US3-2 31-char name on update → 400 length, stored name unchanged | Implemented, test written | `shouldRejectPetNameLongerThan30CharactersOnUpdateWithoutLoadingOrSavingPet` |
| US3-3 30-char name on create works, stored as submitted | Implemented, test written | `shouldCreatePetWithExactly30CharacterName` (captures saved `Pet`) |
| Edge: blank and too long → blank message | Implemented, test written | `shouldReportBlankMessageForThirtyOneSpaces` |
| Edge: trailing spaces counted, 29+2 refused / 28+2 accepted unchanged | Implemented, test written | `shouldRejectNameWithTrailingSpacesTotalling31Characters`, `shouldAcceptNameWithTrailingSpacesTotalling30CharactersUnchanged` |
| Edge: unknown owner/pet with valid name unchanged | No code change on that path; covered by existing `shouldReturnNotFoundWhenUpdatingNonexistentPathPet` (not run) | — |
| Edge: invalid name + future birth date → 400, nothing saved | Name check runs first, so the name message is reported; no dedicated new test | — |
| FR-001 … FR-004 | Implemented, tests written | see rows above |
| FR-005 No trimming; stored as submitted | Implemented (`save` unchanged), tests written | 30-char and 28+2 tests |
| FR-006 Refused requests save/change nothing | Implemented (check before any repository call), tests written | `never()` verifications in all rejection tests |
| FR-007 Valid names behave as before | No change for valid names; existing create/update tests cover it (not run) | existing tests |
| FR-008 Same error form (`ProblemDetail`) | Implemented, tests assert `application/problem+json` + `$.detail` | `assertNameProblem` |
| FR-009 Only pet name validated | No other field rules changed | — |
| FR-010 Required test cases exist; existing tests still pass | Tests written; **not run, so "existing tests still pass" is not verified** | — |
| SC-001 / SC-002 / SC-003 | Covered by the tests above; **not verified by running** | — |
| SC-004 (post-release observation) | Not verifiable here | — |
| SC-005 Full suite passes | **Not verified** (tests not run) | — |

## Verification

Command run from the repository root (worktree `/Users/rajeshp/java-ws/.factory-worktrees/US-15`):

```
./mvnw -q -DskipTests test-compile -pl spring-petclinic-customers-service -am
```

Result: finished with no output and no error (quiet mode), meaning main and test sources of `spring-petclinic-customers-service` and its upstream modules compiled successfully.

Also checked: `git status --short` / `git diff --stat` (only `PetRequest.java`, `PetResource.java` and `PetResourceTest.java` modified before the spec files were updated), and a grep showing no `@ControllerAdvice` in customers-service that could intercept the new exception.

## Not verified

- **No tests were run** (per instructions). None of the 13 new tests and none of the existing `PetResourceTest` / customers-service tests are confirmed to pass. Tasks T001, T007, T010, T013 and T016 (all `./mvnw -B verify` runs) were not executed and stay unchecked in `tasks.md`.
- The tests-first step (confirming the new tests fail before the implementation) was not done.
- The manual curl check in quickstart.md section 2 was not run; the service was not started.
- No check against a real database (HSQLDB/MySQL) that a refused update leaves the stored row unchanged; the tests prove this only through mocks (`findById`/`save` never called).
- The full multi-module build and other modules were not compiled or tested.

## Risks and assumptions

- Removing `@Size(min = 1)` means an empty name is now refused by `checkPetName` (ProblemDetail with the new message) instead of by bean validation. Assumed to be intended (research R2); any client that relied on the old validation error body will see a different body (still 400).
- On create, the name check runs before the owner lookup, so a request with both an invalid name and an unknown owner now returns 400 instead of 404. Same on update for an unknown pet. This matches plan/research R5 ("reject before anything is saved") but changes the status for that combined case.
- When the name and the birth date are both invalid, the name message is reported (the spec leaves this open).
- Length is `String.length()` (UTF-16 code units), so a name with emoji or other supplementary characters counts each such character as 2. The spec says "character as received"; assumed acceptable and consistent with the column length.
- The test JSON is built by string concatenation without escaping; safe only because the test names contain just letters and spaces.
- The 30-char and trailing-space create tests use `typeId` 1 with `findPetTypeById` not stubbed (the Mockito default `Optional.empty()` leaves the type unset); assumed harmless because the response asserts only `$.name`.
