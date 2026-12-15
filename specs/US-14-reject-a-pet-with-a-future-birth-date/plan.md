# Implementation Plan: Reject a Pet with a Future Birth Date

**Branch**: `feature/US-14-reject-a-pet-with-a-future-birth-date` | **Date**: 2026-12-15 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/US-14-reject-a-pet-with-a-future-birth-date/spec.md`

## Summary

customers-service must answer `POST /owners/{ownerId}/pets` and `PUT /owners/*/pets/{petId}` with
HTTP 400 and the message "Birth date cannot be in the future" when the birth date is later than
today, and store nothing. Approach (see [research.md](research.md)): one private check in
`PetResource`, called first in both handlers, that compares the request's calendar date with
`LocalDate.now()` and throws `ResponseStatusException(BAD_REQUEST, msg)`; a `PetResource`-scoped
`@ExceptionHandler` returns it as a `ProblemDetail` so the message is in the body. The existing
`@PastOrPresent` on `PetRequest.birthDate` is removed, because it compares instants (not dates),
runs before the handler, and does not surface the message. Tests are added/strengthened in
`PetResourceTest`.

## Technical Context

**Language/Version**: Java 17

**Primary Dependencies**: Spring Boot 4.2.0 (spring-boot-starter-webmvc, data-jpa), Spring Cloud 2026.0.0, Jackson (`@JsonFormat`). No new dependencies.

**Storage**: HSQLDB (default/test) or MySQL; table `pets` — unchanged, no schema change

**Testing**: JUnit 5, `@WebMvcTest(PetResource.class)` + MockMvc + `@MockitoBean` repositories, AssertJ; `test` profile

**Target Platform**: Linux server / Docker container (customers-service)

**Project Type**: web-service (one module of a Maven multi-module microservices build)

**Performance Goals**: N/A (one in-memory date comparison per request)

**Constraints**: check before any repository call; same rule for create and update; today accepted; null birth date unchanged; "today" = JVM default zone; no global config changes; no new dependencies

**Scale/Scope**: 1 module, 2 production files (`PetResource.java`, `PetRequest.java`), 1 test file (`PetResourceTest.java`)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Check | Status |
|---|---|---|
| I. Java 17 / Spring Boot / Maven | Java 17, existing Spring APIs only (`ResponseStatusException`, `ProblemDetail`, `java.time`); no new deps; verified with `./mvnw -B verify -pl spring-petclinic-customers-service -am` | PASS |
| II. Existing service layout | Change stays in `web/` (`PetResource`, `PetRequest`); controller keeps calling repositories directly; no service layer, no new package or class | PASS |
| III. Module isolation | Only `spring-petclinic-customers-service` (named in spec); no cross-service data or code | PASS |
| IV. Tested and verified | New/changed endpoint behaviour covered in `PetResourceTest` (WebMvcTest, no external services); existing tests kept; no skipping | PASS |
| V. Protected files / external config | No Jenkinsfile, `.github/`, docker-compose, root pom or `docs/architecture.md` edits; no `application.yml` changes (message surfaced by a controller-local handler, not `server.error.include-message`) | PASS |
| VI. Input validation & secrets | Birth date validated by an explicit check with a 4xx response; no secrets | PASS |
| VII. Branch/commit/PR | Branch `feature/US-14-reject-a-pet-with-a-future-birth-date` matches; no commits in this run | PASS |

**Post-design re-check (after Phase 1)**: PASS — design adds no class, package, dependency or
config; contracts limited to the two existing endpoints. No conflict with `docs/architecture.md`.

## Project Structure

### Documentation (this feature)

```text
specs/US-14-reject-a-pet-with-a-future-birth-date/
├── intent.md
├── spec.md
├── plan.md              # This file
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   └── pets-api.md      # Phase 1
└── tasks.md             # Phase 2 (/speckit-tasks — not created here)
```

### Source Code (repository root)

```text
spring-petclinic-customers-service/
├── src/main/java/org/springframework/samples/petclinic/customers/web/
│   ├── PetResource.java      # MODIFY: private birth-date check called first in
│   │                         #   processCreationForm and processUpdateForm;
│   │                         #   @ExceptionHandler(ResponseStatusException) → ProblemDetail
│   └── PetRequest.java       # MODIFY: remove @PastOrPresent (and its import) from birthDate
└── src/test/java/org/springframework/samples/petclinic/customers/web/
    └── PetResourceTest.java  # MODIFY: strengthen 2 existing future-date tests
                              #   (message + never save); add today/past create & update tests
```

**Structure Decision**: Existing customers-service layout (Constitution II, architecture §3).
All production changes are in `web/`; `model/` (`Pet`, repositories) and DB scripts are untouched.

### Implementation notes (for tasks)

1. **Check** (`PetResource`): if `petRequest.birthDate() != null` and
   `birthDate.toInstant().atZone(ZoneOffset.UTC).toLocalDate().isAfter(LocalDate.now())` →
   `throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Birth date cannot be in the future")`.
   Message as a single constant. Called as the first line of both handlers (before
   `ownerRepository.findById` / `findPetById`). Rationale for UTC: research R2.
2. **Handler** (`PetResource`): `@ExceptionHandler(ResponseStatusException.class)` returning
   `ex.getBody()` (`ProblemDetail`, status 400, `detail` = message).
3. **PetRequest**: drop `@PastOrPresent`; keep `@JsonFormat` and `@Size` unchanged.
4. **Tests** (`PetResourceTest`, existing style): future create/update → 400 +
   `jsonPath("$.detail")` + `verify(petRepository, never()).save(any(Pet.class))`; update test
   asserts pre-set birth date unchanged; today and past for create (201) and update (204).
5. Run `./mvnw -B verify -pl spring-petclinic-customers-service -am`.

## Complexity Tracking

No constitution violations — section not needed.
