# Implementation Plan: Reject Pets with Blank or Overly Long Names

**Branch**: `feature/US-15-pet-names-sometimes-look-wrong-we-should` | **Date**: 2026-12-16 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/US-15-pet-names-sometimes-look-wrong-we-should/spec.md`

## Summary

In customers-service, refuse pet create (`POST /owners/{ownerId}/pets`) and update
(`PUT /owners/*/pets/{petId}`) requests with `400` when the name is null, missing, empty or
whitespace only (`Pet name must not be blank`), or when it is longer than 30 characters
(`Pet name must be at most 30 characters`). The blank rule wins, and the length is counted without
trimming.

Approach (see [research.md](research.md)): add an explicit `checkPetName(PetRequest)` in
`PetResource`, called first in both handlers, before the US-14 birth-date check and before any
repository call. It throws a private nested exception, which a controller-local `@ExceptionHandler`
renders as `ProblemDetail` (`application/problem+json`, `detail` = message). This is the same form
US-14 introduced. Remove the ineffective `@Size(min = 1)` from `PetRequest.name` so that only the
explicit check applies to the name. No new dependencies, no schema change.

## Technical Context

**Language/Version**: Java 17

**Primary Dependencies**: Spring Boot 4.2.0 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`), Spring Cloud 2026.0.0 (from the root `pom.xml`). No new dependencies.

**Storage**: HSQLDB (default/test) or MySQL (`mysql` profile). Table `pets.name VARCHAR(30)`, unchanged.

**Testing**: JUnit 5, Spring `@WebMvcTest` + MockMvc + `@MockitoBean`, AssertJ, `test` profile (`PetResourceTest`)

**Target Platform**: Linux server / Docker container (customers-service, port 8081 in docker-compose)

**Project Type**: Web service (REST microservice in a Maven multi-module build)

**Performance Goals**: N/A. The check is O(name length) and runs before any database work.

**Constraints**: No new dependencies; customers-service only; existing error format (`ProblemDetail`); reject before anything is saved; store accepted names unchanged

**Scale/Scope**: 2 production files (`PetResource.java`, `PetRequest.java`), 1 test file (`PetResourceTest.java`)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Assessment | Status |
|---|---|---|
| I. Java 17 / Spring Boot / Maven | Existing Spring APIs only (`ProblemDetail`, `@ExceptionHandler`, `String.isBlank`); no new deps; verified with `./mvnw -B verify -pl spring-petclinic-customers-service -am` | PASS |
| II. Existing service layout | Changes stay in `customers/web/` (`PetResource`, `PetRequest`). No service layer, no new package. The exception is a private nested class. | PASS |
| III. Module isolation | Only `spring-petclinic-customers-service`; no cross-service data or code | PASS |
| IV. Tested and verified | New/changed endpoint behavior covered in `PetResourceTest` (FR-010 + edge cases); HSQLDB/`test` profile, mocks; no tests skipped or removed | PASS |
| V. Protected files & external config | No Jenkinsfile, `.github/`, `docker-compose.yml`, root pom versions, `docs/architecture.md` or config changes | PASS |
| VI. Input validation & secrets | Pet name validated by an explicit check, rejected with 4xx; no secrets | PASS |
| VII. Branch/commit/PR conventions | Branch `feature/US-15-…` matches the regex; commits/PR must start with `US-15` (no commits in this run) | PASS |

**Post-design re-check (after Phase 1)**: PASS. The design adds no layers, packages, modules or
dependencies, and touches no protected files. Removing `@Size(min = 1)` from `PetRequest` is a change
inside the named module, covered by the new tests.

## Project Structure

### Documentation (this feature)

```text
specs/US-15-pet-names-sometimes-look-wrong-we-should/
├── intent.md
├── spec.md
├── plan.md              # This file
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   └── pets-api.md      # Phase 1
├── checklists/
└── tasks.md             # Phase 2 (/speckit-tasks, not created here)
```

### Source Code (repository root)

```text
spring-petclinic-customers-service/
├── src/main/java/org/springframework/samples/petclinic/customers/web/
│   ├── PetResource.java      # + PET_NAME_BLANK_MESSAGE / PET_NAME_TOO_LONG_MESSAGE constants,
│   │                         #   MAX_PET_NAME_LENGTH = 30, checkPetName(PetRequest) called first
│   │                         #   in processCreationForm + processUpdateForm,
│   │                         #   private InvalidPetNameException + @ExceptionHandler → ProblemDetail
│   └── PetRequest.java       # remove @Size(min = 1) (and its import) from name
└── src/test/java/org/springframework/samples/petclinic/customers/web/
    └── PetResourceTest.java  # + name-validation tests (FR-010 + edge cases)
```

Not touched: `model/Pet.java`, `db/**/schema.sql`, `data.sql`, `OwnerResource`, `OwnerRequest`,
other modules.

**Structure Decision**: Existing customers-service layout (`web/` for controller and request types,
per `docs/architecture.md` §3). All logic stays in the controller, which already holds the US-14
check.

## Implementation Notes

1. `checkPetName`: `if (name == null || name.isBlank()) throw blank; if (name.length() > 30) throw tooLong;`
   Blank is checked first (FR-004). No trimming, and the name passed to `save` is unchanged (FR-005).
2. Order in both handlers: `checkPetName` → `checkBirthDateNotInFuture` → owner/pet lookup →
   `save`. A refused request makes no repository call (FR-006).
3. Handler: `@ExceptionHandler(InvalidPetNameException.class) ProblemDetail` →
   `ProblemDetail.forStatusAndDetail(BAD_REQUEST, ex.getMessage())` (FR-008, same as US-14).
4. Tests assert status, `application/problem+json`, exact `$.detail`, and
   `verify(petRepository, never()).save(any())` (and `findById` on update). Test names and messages
   come from the spec.

## Risks

- The 400 body format relies on the controller-local `ProblemDetail` handler. It does not depend on
  external config flags (`spring.mvc.problemdetails.enabled`), so it is stable across profiles.
- Whether a Bean Validation provider is on the classpath was not confirmed (no `dependency:tree` in
  this run). The design gives the same result either way (research R1/R2).
- Behavior change: an invalid name with an unknown owner or pet now returns 400 instead of 404. The
  spec allows this, since it only protects valid-name behavior.

## Complexity Tracking

No constitution violations; nothing to justify.
