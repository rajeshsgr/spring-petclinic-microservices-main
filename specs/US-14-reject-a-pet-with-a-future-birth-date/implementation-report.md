# Implementation Report: US-14 Reject a Pet with a Future Birth Date

## Verdict

Ready with caveats: all code, test and review-fix tasks are written and the module compiles, but **no tests were run** (the `verify` gate is still outstanding), and the two spec/plan review findings are left open because this run had to keep spec.md and plan.md as they are.

## What was built

`PetResource` (customers-service) has one private check, `checkBirthDateNotInFuture`. It is the first statement of both `processCreationForm` (POST `/owners/{ownerId}/pets`) and `processUpdateForm` (PUT `/owners/*/pets/{petId}`), so it runs before any repository call. It reads the submitted `birthDate` as a UTC calendar date and compares it with `LocalDate.now()`. A null birth date is skipped. `@PastOrPresent` was removed from `PetRequest.birthDate` in an earlier commit.

Changes in this review round:
- **Dedicated exception type (review item 2).** A date later than today now throws a private nested `PetResource.BirthDateInFutureException`. A controller-local `@ExceptionHandler(BirthDateInFutureException.class)` returns `ProblemDetail.forStatusAndDetail(BAD_REQUEST, "Birth date cannot be in the future")`. The handler no longer matches `ResponseStatusException` by message text, and the untested rethrow path is gone. `ResponseStatusException` is no longer imported in `PetResource`.
- **"Pet unchanged" test (review item 3).** `shouldRejectFutureBirthDateOnUpdateBeforeLoadingPetAndKeepPetUnchanged` stubbed a pet that was never loaded, so its assertions could not fail. It is replaced by `shouldRejectFutureBirthDateOnUpdateWithoutLoadingOrSavingPet`. The new test has no stub and asserts that `findById`, `findPetTypeById` and `save` are never called. US2-2 is shown through these interactions, because the controller can only change a stored pet by loading it and saving it.
- **problem+json (review item 4).** All four new rejection tests now assert `content().contentType(MediaType.APPLICATION_PROBLEM_JSON)`. Two of them also assert `$.status` = 400.
- `tasks.md` has a new Phase 8 (T025–T027) recording these fixes. spec.md and plan.md were **not** changed (see Risks).

## Coverage

Paths: `WEB` = `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web`, `TEST` = `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web`.

### Tasks

| Task | Status | Files / tests |
|---|---|---|
| T001 Baseline `verify` run | **Not done** (tests not run) | — |
| T002 Remove `@PastOrPresent` | Done | `WEB/PetRequest.java` |
| T003 Constant + `checkBirthDateNotInFuture` | Done; now throws `BirthDateInFutureException` instead of `ResponseStatusException` (T025) | `WEB/PetResource.java` |
| T004 Controller-local `@ExceptionHandler` → `ProblemDetail` | Done; replaced by T025 | `WEB/PetResource.java` (`handleBirthDateInFuture`) |
| T005 Stronger POST future-date test | Done as a new test (original kept unchanged, T020) | `shouldRejectFutureBirthDateOnPostBeforeOwnerLookup` |
| T006 Tomorrow on POST | Done | `shouldRejectPetBirthdayOfTomorrowOnPostBeforeOwnerLookup` |
| T007 Check first in `processCreationForm` | Done | `WEB/PetResource.java` |
| T008 Run `PetResourceTest` (US1) | **Not done** (tests not run) | — |
| T009 Stronger PUT future-date test (pet unchanged) | Done as a new test; its unreachable pet assertions were removed (T026) | `shouldRejectFutureBirthDateOnUpdateWithoutLoadingOrSavingPet` |
| T010 Tomorrow on PUT | Done | `shouldRejectPetBirthdayOfTomorrowOnUpdateBeforeAnyLookup` |
| T011 Check first in `processUpdateForm` | Done | `WEB/PetResource.java` |
| T012 Run `PetResourceTest` (US2) | **Not done** (tests not run) | — |
| T013 Create with today | Done | `shouldCreatePetWithTodayBirthDate` |
| T014 Create with past date | Done | `shouldCreatePetWithPastBirthDate` |
| T015 Update with today / past | Done | `shouldUpdatePetWithTodayBirthDate`, `shouldUpdatePetWithPastBirthDate` |
| T016 Run `PetResourceTest` (US3 + existing) | **Not done** (tests not run) | — |
| T017 Review imports / single message / 404 untouched | Done | `grep -rn "PastOrPresent\|ResponseStatusException" spring-petclinic-customers-service/src` finds only `OwnerResource.java` (not touched by this round) |
| T018 Full `verify` gate | **Not done** (tests not run; this is review item 1, the blocker) | — |
| T019 `git status` shows only expected files | Done | This round: `tasks.md`, `PetResource.java`, `PetResourceTest.java`, plus this report |
| T020 Restore original future-date tests; add new ones | Done | `git diff main` on `PetResourceTest.java` shows only added lines |
| T021 `never().findById(anyInt())` in rejection tests | Done | the four new rejection tests |
| T022 Missing-birth-date tests (FR-008) | Done | `shouldCreatePetWithoutBirthDateAsBefore`, `shouldUpdatePetWithoutBirthDateAsBefore` |
| T023 Narrow the exception handler | Superseded by T025 (handler now bound to its own exception type) | `WEB/PetResource.java` |
| T024 Remove chat text from `analysis.md` | Done (earlier round) | `analysis.md` |
| T025 Dedicated exception + direct `ProblemDetail` | Done | `WEB/PetResource.java` (`BirthDateInFutureException`, `handleBirthDateInFuture`) |
| T026 Replace vacuous "pet unchanged" test | Done | `shouldRejectFutureBirthDateOnUpdateWithoutLoadingOrSavingPet` |
| T027 Assert `application/problem+json` | Done | four new rejection tests |

### Acceptance criteria and requirements (spec.md)

All tests below were written but **not run**.

| Criterion | Implemented in | Test(s) |
|---|---|---|
| US1-1 Create with future date → 400 + message | `checkBirthDateNotInFuture`, `processCreationForm`, `handleBirthDateInFuture` | `shouldRejectFuturePetBirthdayOnPost` (original, 400 only), `shouldRejectFutureBirthDateOnPostBeforeOwnerLookup`, `shouldRejectPetBirthdayOfTomorrowOnPostBeforeOwnerLookup` |
| US1-2 Nothing stored on rejected create | check runs before `ownerRepository.findById` / `save` | new POST tests: `never().findById(anyInt())` on both repositories, `never().save(...)` |
| US2-1 Update with future date → 400 + message | `processUpdateForm` calls the same check | `shouldRejectFuturePetBirthdayOnUpdate` (original), `shouldRejectFutureBirthDateOnUpdateWithoutLoadingOrSavingPet`, `shouldRejectPetBirthdayOfTomorrowOnUpdateBeforeAnyLookup` |
| US2-2 Pet unchanged on rejected update | check runs before `findPetById` / `save` | `shouldRejectFutureBirthDateOnUpdateWithoutLoadingOrSavingPet`: `never().findById`, `never().findPetTypeById`, `never().save`. Shown through interactions, not by checking a stored pet's state. |
| US3-1 Create with today | strict `isAfter` | `shouldCreatePetWithTodayBirthDate` |
| US3-2 Create with past date | — | `shouldCreatePetWithPastBirthDate`, existing `shouldCreatePetWithoutBodyId` |
| US3-3 Update with today / past | — | `shouldUpdatePetWithTodayBirthDate`, `shouldUpdatePetWithPastBirthDate`, existing `shouldUpdatePetUsingPathIdWithoutBodyId` |
| FR-001 / FR-002 | check in both handlers | as US1-1 / US2-1 |
| FR-003 400 + message in body | `BirthDateInFutureException` + `ProblemDetail` handler | `$.detail` and `application/problem+json` assertions in the four new rejection tests |
| FR-004 check before anything is looked up or saved | first statement of both handlers | `never().findById(anyInt())` + `never().save(...)` in the four new rejection tests |
| FR-005 today accepted | `LocalDate.isAfter` | today tests |
| FR-006 today/past unchanged | — | today/past tests + existing tests |
| FR-007 single shared rule | one private method used by both handlers | — (by construction) |
| FR-008 missing birth date unchanged | null is skipped | `shouldCreatePetWithoutBirthDateAsBefore`, `shouldUpdatePetWithoutBirthDateAsBefore` |
| FR-009 today = server default zone | `LocalDate.now()` | — (zone not exercised) |
| FR-010 tests in `PetResourceTest`, same style | `TEST/PetResourceTest.java` | all of the above |
| FR-011 existing tests still pass | — | **Not verified** (tests not run). Existing tests are textually unchanged vs `main`. |
| SC-001 / SC-002 / SC-003 | as above | as above, not run |
| SC-004 | existing tests unchanged; scenarios covered | **Not verified** (tests not run). Wording "pass unchanged" in spec.md not revised (analysis F1, left open). |

## Verification

Command run from the worktree root (`/Users/rajeshp/java-ws/.factory-worktrees/US-14`) after all code changes in this round:

```
./mvnw -q -DskipTests test-compile -pl spring-petclinic-customers-service -am
```

Result: completed with no output and no error reported by the shell tool (success). Main and test sources of `spring-petclinic-customers-service` and the modules it depends on compile. (An attempt to also print the exit code with `echo $?` was blocked by the session's permission settings, so the exit status was not printed explicitly; the tool reports non-zero exits as errors and none was reported.)

Other checks run:
- `git diff main -- …/PetResourceTest.java`: only added lines (no existing test changed or removed).
- `grep -rn "PastOrPresent\|ResponseStatusException" spring-petclinic-customers-service/src`: only matches in `OwnerResource.java` (pre-existing, unrelated to this story); none in `PetResource.java` or `PetRequest.java`.
- `git status --short`: modified `tasks.md`, `PetResource.java`, `PetResourceTest.java` (before this report was written).

## Not verified

- **No tests were run** (run instructions). Review item 1 (blocker) asked for `./mvnw -B verify -pl spring-petclinic-customers-service -am` to pass; it has not been executed. Whether the new tests, the original tests and the rest of the customers-service suite pass is unknown. T001, T008, T012, T016 and T018 remain unchecked.
- The new `content().contentType(MediaType.APPLICATION_PROBLEM_JSON)` assertions are untested. They expect Spring to choose `application/problem+json` with no charset for a `ProblemDetail` returned from an `@ExceptionHandler` when the request has no `Accept` header. If a charset parameter is appended, the exact-match assertion would fail and should be relaxed to `contentTypeCompatibleWith`.
- Not confirmed at runtime that Jackson parses `yyyy-MM-dd` at midnight UTC.
- Not checked behind the API gateway, in the UI, or against a real database.

## Risks and assumptions

- **Spec/plan findings left open (review items 5 and 6).** This run was told to keep spec.md and plan.md as they are, so:
  - spec.md SC-004 still says existing tests "pass unchanged", and there is no assumption recording that the rule depends on Jackson's default UTC zone (analysis F1/F2).
  - plan.md (and the original wording of T005/T009 in tasks.md) still describes strengthening the existing future-date tests, whereas T020 kept them unchanged and added new tests. tasks.md Phase 7/8 records the actual approach; plan.md does not.
  These need a spec/plan update in a separate step.
- **Nested exception class vs plan's "no new class".** `BirthDateInFutureException` is a private nested class inside `PetResource` (no new file, not visible outside the controller). It was added because the reviewer asked for a dedicated exception type. Strictly, this departs from plan.md's "no new class" note.
- **Jackson time zone.** The check assumes `spring.jackson.time-zone` is unset (default UTC). If external config (e.g. the config server) sets it, a date could be read one day off around midnight.
- **Midnight flakiness.** Tests use dates relative to `LocalDate.now()`; a run that crosses midnight could make a today/tomorrow test flaky.
- **Missing birth date on update.** `shouldUpdatePetWithoutBirthDateAsBefore` asserts the stored birth date becomes `null`, recording existing behaviour (FR-008), not a new decision.
- **Order of checks.** A future birth date returns 400 even when the owner or pet does not exist (contracts/pets-api.md).
- No commit was made and no branch was created or switched.
