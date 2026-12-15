# Implementation Report: US-14 Reject a Pet with a Future Birth Date

## Verdict

Ready with caveats: all code and test tasks are written and the module compiles, but no tests were run in this session (as instructed), so the new behaviour and the regression suite are unverified.

## What was built

`PetResource` (customers-service) now has one private check, `checkBirthDateNotInFuture`. It is the first statement of both `processCreationForm` (POST `/owners/{ownerId}/pets`) and `processUpdateForm` (PUT `/owners/*/pets/{petId}`), so it runs before any repository call. It reads the submitted `birthDate` as a UTC calendar date and compares it with `LocalDate.now()`. If the date is later than today, it throws `ResponseStatusException(400, "Birth date cannot be in the future")`. A null birth date is skipped. A controller-local `@ExceptionHandler(ResponseStatusException.class)` returns `ex.getBody()` as a `ProblemDetail`, so the message appears in the response as `detail`. The instant-based `@PastOrPresent` annotation and its import were removed from `PetRequest.birthDate`. In `PetResourceTest`, the two existing future-date tests now also check the message and that nothing was saved, and six new tests cover tomorrow, today and a past date.

## Coverage

Paths: `WEB` = `spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web`, `TEST` = `spring-petclinic-customers-service/src/test/java/org/springframework/samples/petclinic/customers/web`.

### Tasks

| Task | Status | Files / tests |
|---|---|---|
| T001 Baseline `verify` run | **Not done** (running tests was out of scope for this run) | — |
| T002 Remove `@PastOrPresent` | Done | `WEB/PetRequest.java` |
| T003 Constant + `checkBirthDateNotInFuture` | Done | `WEB/PetResource.java` (`BIRTH_DATE_IN_FUTURE_MESSAGE`, `checkBirthDateNotInFuture`) |
| T004 Controller-local `@ExceptionHandler` → `ProblemDetail` | Done | `WEB/PetResource.java` (`handleResponseStatusException`) |
| T005 Strengthen `shouldRejectFuturePetBirthdayOnPost` | Done | `TEST/PetResourceTest.java` |
| T006 Add `shouldRejectPetBirthdayOfTomorrowOnPost` | Done | `TEST/PetResourceTest.java` |
| T007 Call check first in `processCreationForm` | Done | `WEB/PetResource.java` |
| T008 Run `PetResourceTest` (US1) | **Not done** (tests not run) | — |
| T009 Strengthen `shouldRejectFuturePetBirthdayOnUpdate` (pre-set 2020-01-01, unchanged birth date and name) | Done | `TEST/PetResourceTest.java` |
| T010 Add `shouldRejectPetBirthdayOfTomorrowOnUpdate` | Done | `TEST/PetResourceTest.java` |
| T011 Call check first in `processUpdateForm` | Done | `WEB/PetResource.java` |
| T012 Run `PetResourceTest` (US2) | **Not done** (tests not run) | — |
| T013 `shouldCreatePetWithTodayBirthDate` | Done | `TEST/PetResourceTest.java` (uses helper `assertPetCreatedWithBirthDate`) |
| T014 `shouldCreatePetWithPastBirthDate` | Done | `TEST/PetResourceTest.java` (helper as above; `shouldCreatePetWithoutBodyId` unchanged) |
| T015 `shouldUpdatePetWithTodayBirthDate`, `shouldUpdatePetWithPastBirthDate` | Done | `TEST/PetResourceTest.java` (uses helper `assertPetUpdatedWithBirthDate`; existing update/404 tests unchanged) |
| T016 Run `PetResourceTest` (US3 + existing) | **Not done** (tests not run) | — |
| T017 Review imports / single message / 404 untouched | Done | Checked by reading the code, a `grep` for `PastOrPresent` in `spring-petclinic-customers-service/src` (no matches) and a successful compile |
| T018 Full `verify` gate | **Not done** (tests not run) | — |
| T019 `git status` shows only expected files | Done | `PetRequest.java`, `PetResource.java`, `PetResourceTest.java` modified, plus `tasks.md` and this report under `specs/` |

### Acceptance criteria and requirements (spec.md)

| Criterion | Implemented in | Test(s) (written, not run) |
|---|---|---|
| US1-1 Create with future date → 400 + message | `PetResource.checkBirthDateNotInFuture`, `processCreationForm`, `handleResponseStatusException` | `shouldRejectFuturePetBirthdayOnPost`, `shouldRejectPetBirthdayOfTomorrowOnPost` |
| US1-2 Nothing stored on rejected create | check runs before `ownerRepository.findById` / `save` | same tests: `verify(petRepository, never()).save(any(Pet.class))` |
| US2-1 Update with future date → 400 + message | `processUpdateForm` calls the same check | `shouldRejectFuturePetBirthdayOnUpdate`, `shouldRejectPetBirthdayOfTomorrowOnUpdate` |
| US2-2 Pet unchanged on rejected update | check runs before `findPetById` / `save` | `shouldRejectFuturePetBirthdayOnUpdate` (never save; birth date 2020-01-01 and name "Basil" unchanged) |
| US3-1 Create with today → created as before | `isAfter` (strict) accepts today; `@PastOrPresent` removed | `shouldCreatePetWithTodayBirthDate` |
| US3-2 Create with past date → created as before | — | `shouldCreatePetWithPastBirthDate`, existing `shouldCreatePetWithoutBodyId` |
| US3-3 Update with today/past → updated as before | — | `shouldUpdatePetWithTodayBirthDate`, `shouldUpdatePetWithPastBirthDate`, existing `shouldUpdatePetUsingPathIdWithoutBodyId` |
| FR-001 / FR-002 | check in both handlers | as US1-1 / US2-1 |
| FR-003 400 + message in body | `ResponseStatusException` + `ProblemDetail` handler | `jsonPath("$.detail")` assertions |
| FR-004 check before any save | first statement of both handlers | `never().save` assertions |
| FR-005 today accepted | `LocalDate.isAfter` | today tests |
| FR-006 today/past unchanged | — | today/past tests + existing tests |
| FR-007 single shared rule | one private method used by both handlers | — (by construction) |
| FR-008 missing birth date unchanged | null is skipped in the check | **No test** (not in tasks.md; analysis finding E1) |
| FR-009 today = server default zone | `LocalDate.now()` | — (zone not exercised by tests) |
| FR-010 tests in `PetResourceTest`, same style | `TEST/PetResourceTest.java` | all of the above |
| FR-011 existing tests still pass | — | **Not verified** (tests not run) |
| SC-001 / SC-002 / SC-003 | as above | as above, not run |
| SC-004 | — | **Not verified**. Two existing tests were strengthened rather than kept unchanged, as tasks T005/T009 specify (analysis finding F1) |

## Verification

Command run from the repo root (`/Users/rajeshp/java-ws/.factory-worktrees/US-14`):

```
./mvnw -q -DskipTests test-compile -pl spring-petclinic-customers-service -am
```

Result: finished with exit code 0 and no output. Main and test sources of `spring-petclinic-customers-service` (and the modules it depends on) compile.

I also ran `git status --short`. Only the three source files above were modified at that point, before `tasks.md` and this report were edited or written. `grep -rn PastOrPresent spring-petclinic-customers-service/src` returned no matches.

## Not verified

- **No tests were run** (per the run instructions). None of the new or strengthened tests have been executed, and it is unknown whether they or the existing customers-service tests pass. Tasks T001, T008, T012, T016 and T018 are left unchecked in tasks.md.
- I did not confirm at runtime that the `@ExceptionHandler` returning `ProblemDetail` produces `application/problem+json` with `detail` set (this matches documented Spring behaviour, but no test or request was run). The tests assert `$.detail` but not the content type.
- I did not confirm at runtime that Jackson parses `yyyy-MM-dd` at midnight UTC in this application (research R2), so that the UTC read-back returns the date the caller sent.
- Not checked behind the API gateway or against a real database (HSQLDB/MySQL).
- No null-birth-date regression test exists (FR-008), and none was added because no task asks for one.

## Risks and assumptions

- **Jackson time zone**: the check assumes `spring.jackson.time-zone` is not set (default UTC). If the external config repo sets it, the UTC read-back could be off by one day around midnight.
- **Midnight flakiness**: tests use `LocalDate.now()`-relative dates. A run that crosses midnight could make a "today" or "tomorrow" test flaky.
- **Handler scope**: `handleResponseStatusException` catches every `ResponseStatusException` thrown by `PetResource`. Today only the new check throws one (`ResourceNotFoundException` is a plain `RuntimeException` with `@ResponseStatus`), so 404s are unchanged. A `ResponseStatusException` added to this controller later would also be rendered as a `ProblemDetail`.
- **Removal of `@PastOrPresent`**: future dates are now rejected only by the explicit check. Any other caller relying on bean validation of `PetRequest.birthDate` would no longer get it (`PetRequest` is package-private and used only by `PetResource`).
- **Order of checks**: a future birth date now returns 400 even when the owner or pet does not exist. Before, an unknown owner or pet with a future date returned 400 from `@PastOrPresent` (when a validation provider was present). The contract documents the new behaviour. No test covers the unknown-owner case (analysis finding U1).
- The unused `ownerRepository.findById(2)` stub in the strengthened POST tests is kept because the task asks for it. It is never called, since the check runs first.
- No commit was made and no branch was changed.
