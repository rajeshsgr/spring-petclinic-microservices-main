# Implementation Report: US-14 Reject a Pet with a Future Birth Date

## Verdict

Ready with caveats: all code and test tasks and all review fixes are written and the module compiles, but no tests were run (review item 1, `./mvnw -B verify`, was **not** done because this run's instructions forbid running tests), so the behaviour and the regression suite are unverified.

## What was built

`PetResource` (customers-service) has one private check, `checkBirthDateNotInFuture`. It is the first statement of both `processCreationForm` (POST `/owners/{ownerId}/pets`) and `processUpdateForm` (PUT `/owners/*/pets/{petId}`), so it runs before any repository call. It reads the submitted `birthDate` as a UTC calendar date and compares it with `LocalDate.now()`. If the date is later than today, it throws `ResponseStatusException(400, "Birth date cannot be in the future")`. A null birth date is skipped. `@PastOrPresent` was removed from `PetRequest.birthDate`.

Review fixes in this round:
- The controller-local `@ExceptionHandler` (`handleFutureBirthDate`) is now narrowed. It returns a `ProblemDetail` only for a 400 whose reason is exactly the birth-date message. Any other `ResponseStatusException` is rethrown unchanged, which Spring documents as continuing normal exception resolution.
- The two original tests, `shouldRejectFuturePetBirthdayOnPost` and `shouldRejectFuturePetBirthdayOnUpdate`, are back to their exact `main` versions. Compared with `main`, the test file now only has added lines.
- The stronger assertions now live in new tests. Every new rejection test checks `verify(..., never()).findById(anyInt())` on the owner and/or pet repository.
- Two new tests cover a missing birth date (FR-008).
- `analysis.md` no longer contains the conversational opening and closing lines.

## Coverage

Paths: `WEB` = `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web`, `TEST` = `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web`.

### Tasks

| Task | Status | Files / tests |
|---|---|---|
| T001 Baseline `verify` run | **Not done** (tests not run) | — |
| T002 Remove `@PastOrPresent` | Done | `WEB/PetRequest.java` |
| T003 Constant + `checkBirthDateNotInFuture` | Done | `WEB/PetResource.java` |
| T004 Controller-local `@ExceptionHandler` → `ProblemDetail` | Done, narrowed by T023 | `WEB/PetResource.java` (`handleFutureBirthDate`, `isFutureBirthDateRejection`) |
| T005 Stronger POST future-date test | Done as a **new** test (original kept unchanged, T020) | `shouldRejectFutureBirthDateOnPostBeforeOwnerLookup` |
| T006 Tomorrow on POST | Done | `shouldRejectPetBirthdayOfTomorrowOnPostBeforeOwnerLookup` |
| T007 Check first in `processCreationForm` | Done | `WEB/PetResource.java` |
| T008 Run `PetResourceTest` (US1) | **Not done** (tests not run) | — |
| T009 Stronger PUT future-date test (pet unchanged) | Done as a **new** test (original kept unchanged, T020) | `shouldRejectFutureBirthDateOnUpdateBeforeLoadingPetAndKeepPetUnchanged` |
| T010 Tomorrow on PUT | Done | `shouldRejectPetBirthdayOfTomorrowOnUpdateBeforeAnyLookup` |
| T011 Check first in `processUpdateForm` | Done | `WEB/PetResource.java` |
| T012 Run `PetResourceTest` (US2) | **Not done** (tests not run) | — |
| T013 Create with today | Done | `shouldCreatePetWithTodayBirthDate` |
| T014 Create with past date | Done | `shouldCreatePetWithPastBirthDate` |
| T015 Update with today / past | Done | `shouldUpdatePetWithTodayBirthDate`, `shouldUpdatePetWithPastBirthDate` |
| T016 Run `PetResourceTest` (US3 + existing) | **Not done** (tests not run) | — |
| T017 Review imports / single message / 404 untouched | Done | Read the code; `grep -rn PastOrPresent spring-petclinic-customers-service/src` → no matches |
| T018 Full `verify` gate | **Not done** (tests not run; this is also review item 1) | — |
| T019 `git status` shows only expected files | Done | `PetResource.java`, `PetResourceTest.java`, `analysis.md`, `tasks.md` modified in this round, plus this report. `PetRequest.java` was changed in the earlier commit. |
| T020 Restore original future-date tests; add new ones | Done | `git diff main` on `PetResourceTest.java` shows no removed lines |
| T021 `never().findById(anyInt())` in rejection tests | Done | the four new rejection tests above |
| T022 Missing-birth-date tests (FR-008) | Done | `shouldCreatePetWithoutBirthDateAsBefore`, `shouldUpdatePetWithoutBirthDateAsBefore` |
| T023 Narrow the exception handler | Done | `WEB/PetResource.java` |
| T024 Remove chat text from `analysis.md` | Done | `analysis.md` |

### Acceptance criteria and requirements (spec.md)

All tests below were written but **not run**.

| Criterion | Implemented in | Test(s) |
|---|---|---|
| US1-1 Create with future date → 400 + message | `checkBirthDateNotInFuture`, `processCreationForm`, `handleFutureBirthDate` | `shouldRejectFuturePetBirthdayOnPost` (original, 400 only), `shouldRejectFutureBirthDateOnPostBeforeOwnerLookup`, `shouldRejectPetBirthdayOfTomorrowOnPostBeforeOwnerLookup` (`$.detail`) |
| US1-2 Nothing stored on rejected create | check runs before `ownerRepository.findById` / `save` | new POST tests: `never().findById(anyInt())` on both repositories, `never().save(...)` |
| US2-1 Update with future date → 400 + message | `processUpdateForm` calls the same check | `shouldRejectFuturePetBirthdayOnUpdate` (original), `shouldRejectFutureBirthDateOnUpdateBeforeLoadingPetAndKeepPetUnchanged`, `shouldRejectPetBirthdayOfTomorrowOnUpdateBeforeAnyLookup` |
| US2-2 Pet unchanged on rejected update | check runs before `findPetById` / `save` | `…BeforeLoadingPetAndKeepPetUnchanged`: `never().findById`, `never().save`, birth date 2020-01-01 and name "Basil" unchanged |
| US3-1 Create with today | strict `isAfter` | `shouldCreatePetWithTodayBirthDate` |
| US3-2 Create with past date | — | `shouldCreatePetWithPastBirthDate`, existing `shouldCreatePetWithoutBodyId` |
| US3-3 Update with today / past | — | `shouldUpdatePetWithTodayBirthDate`, `shouldUpdatePetWithPastBirthDate`, existing `shouldUpdatePetUsingPathIdWithoutBodyId` |
| FR-001 / FR-002 | check in both handlers | as US1-1 / US2-1 |
| FR-003 400 + message in body | `ResponseStatusException` + narrowed `ProblemDetail` handler | `jsonPath("$.detail")` assertions |
| FR-004 check before anything is looked up or saved | first statement of both handlers | `never().findById(anyInt())` + `never().save(...)` in the four new rejection tests |
| FR-005 today accepted | `LocalDate.isAfter` | today tests |
| FR-006 today/past unchanged | — | today/past tests + existing tests |
| FR-007 single shared rule | one private method used by both handlers | — (by construction) |
| FR-008 missing birth date unchanged | null is skipped by the check | `shouldCreatePetWithoutBirthDateAsBefore` (201, owner looked up, saved), `shouldUpdatePetWithoutBirthDateAsBefore` (204, saved, birth date becomes null as before) |
| FR-009 today = server default zone | `LocalDate.now()` | — (zone not exercised) |
| FR-010 tests in `PetResourceTest`, same style | `TEST/PetResourceTest.java` | all of the above |
| FR-011 existing tests still pass | — | **Not verified** (tests not run). Existing tests are textually unchanged. |
| SC-001 / SC-002 / SC-003 | as above | as above, not run |
| SC-004 | existing tests unchanged; four scenarios covered | **Not verified** (tests not run) |

## Verification

Command run from the repo root (`/Users/rajeshp/java-ws/.factory-worktrees/US-14`) after all code changes:

```
./mvnw -q -DskipTests test-compile -pl spring-petclinic-customers-service -am
```

Result: success, no compiler output, exit status 0 (the chained `&& echo COMPILE_OK` printed `COMPILE_OK`). Main and test sources of `spring-petclinic-customers-service` and the modules it depends on compile.

Other checks:
- `git diff main -- …/PetResourceTest.java | grep '^-'` showed only the file header line. No existing test line was removed or changed.
- `grep -rn PastOrPresent spring-petclinic-customers-service/src` returned no matches.
- `git status --short` lists only `analysis.md`, `tasks.md`, `PetResource.java` and `PetResourceTest.java` as modified (before this report was written).

## Not verified

- **No tests were run.** Review item 1 asked for `./mvnw -B verify -pl spring-petclinic-customers-service -am` to pass, but this run's instructions say not to run tests, so it was not executed. Nobody knows yet whether the new tests, the original tests or the rest of the customers-service suite pass. T001, T008, T012, T016 and T018 remain unchecked.
- The narrowed handler's rethrow path is not run by any test or request. Spring documents that rethrowing from an `@ExceptionHandler` hands the exception back to the remaining resolvers, but no test triggers a different `ResponseStatusException` in `PetResource`, because none exists today.
- Not confirmed at runtime: the `ProblemDetail` response is `application/problem+json` with `detail` set. Tests assert `$.detail` but not the content type.
- Not confirmed at runtime: Jackson parses `yyyy-MM-dd` at midnight UTC, so the UTC read-back returns the date the caller sent.
- Not checked behind the API gateway, in the UI, or against a real database.

## Risks and assumptions

- **Handler matching by message**: the handler picks out the birth-date rejection by status 400 plus the exact reason `BIRTH_DATE_IN_FUTURE_MESSAGE`. A dedicated exception type would be more robust, but plan.md says "no new class", and the plan is kept unchanged. A future `ResponseStatusException` with the same status and message would also be rendered as a `ProblemDetail`. Any other one falls through to Spring's default handling.
- **Jackson time zone**: the check assumes `spring.jackson.time-zone` is not set (default UTC). If external config sets it, the date could be read one day off around midnight.
- **Midnight flakiness**: tests use dates relative to `LocalDate.now()`. A run that crosses midnight could make a today or tomorrow test flaky.
- **Missing birth date on update**: `shouldUpdatePetWithoutBirthDateAsBefore` asserts that the stored birth date becomes `null`. This records the existing behaviour (`save` copies the request's birth date), which FR-008 says must not change. It is not a new design decision.
- **Order of checks**: a future birth date returns 400 even when the owner or pet does not exist. The new POST tests leave the owner unstubbed, so the mock returns an empty `Optional`, and they still expect 400, which demonstrates this.
- **`@PastOrPresent` removed**: future dates are rejected only by the explicit check. `PetRequest` is package-private and used only by `PetResource`.
- No commit was made and no branch was created or switched.
