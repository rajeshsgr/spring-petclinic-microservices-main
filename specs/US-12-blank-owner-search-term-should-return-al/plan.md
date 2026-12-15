# Implementation Plan: Blank Owner Search Term Returns All Owners

**Branch**: `feature/US-12-blank-owner-search-term-should-return-al` | **Date**: 2026-12-14 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/US-12-blank-owner-search-term-should-return-al/spec.md`

## Summary

A whitespace-only `lastName` term on `GET /owners` (customers-service) must return all owners, the
same as no term, and must never hit the 30-character limit. Reading `OwnerResource.findAll` shows
this already holds: the term is `trim()`-ed before the empty check and before the length check, and
Spring MVC URL-decodes `%20` before binding ([research.md](research.md) R1). The plan is therefore
**test-first confirmation with no production change**: widen
`OwnerResourceTest.shouldReturnAllOwnersWhenTermIsBlank` to cover `%20`, `%20%20%20`, literal spaces
and a 40-space term, asserting `findAll()` is used, the filter is not, and the full list is returned.
Production code is changed only if that test fails.

## Technical Context

**Language/Version**: Java 17

**Primary Dependencies**: Spring Boot 4.2.0 (Spring MVC, Spring Data JPA), Spring Cloud 2026.0.0 — existing only, no new dependencies

**Storage**: Unchanged. HSQLDB (`test` profile) / MySQL; table `owners` owned by customers-service

**Testing**: JUnit 5 (incl. `@ParameterizedTest`), Mockito `@MockitoBean`, MockMvc `@WebMvcTest` — all via existing `spring-boot-starter-test`

**Target Platform**: Linux server / container (Spring Boot service behind the api-gateway)

**Project Type**: Web service (Maven multi-module microservices)

**Performance Goals**: N/A (no change to query paths; blank term uses the existing `findAll()`)

**Constraints**: Do not change path `/owners`, param `lastName`, or response shape; no service layer; no new dependencies; only `spring-petclinic-customers-service`

**Scale/Scope**: 1 test method widened in 1 test class; 0–1 production line touched (only if the test fails)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Check | Status |
|---|---|---|
| I. Java 17 / Spring Boot / Maven | No new languages, frameworks or dependencies; verify with `./mvnw -B verify -pl spring-petclinic-customers-service -am` | PASS |
| II. Existing service layout | Controller stays in `web/`, repository in `model/`; no service layer or new package | PASS |
| III. Module isolation | Only `spring-petclinic-customers-service` touched; no gateway/UI/genai changes | PASS |
| IV. Tested and verified | No new public method / endpoint; changed behaviour coverage via JUnit 5 `@WebMvcTest` with `test` profile; full `verify` must pass; no tests skipped/removed | PASS |
| V. Protected files | No Jenkinsfile, `.github/`, `docker-compose.yml`, root pom versions or `docs/architecture.md` edits | PASS |
| VI. Input validation | `lastName` remains validated (trim, 30-char limit → 400 for non-blank); blank classified as "no filter" by explicit check | PASS |
| VII. Branch/commit conventions | Branch already `feature/US-12-…`; commits (by later steps) prefixed `US-12` | PASS |

**Post-design re-check (after Phase 1)**: Design adds no entities, endpoints, packages or
dependencies; all gates still PASS. No violations → Complexity Tracking empty.

## Project Structure

### Documentation (this feature)

```text
specs/US-12-blank-owner-search-term-should-return-al/
├── intent.md
├── spec.md
├── plan.md              # This file
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   └── owner-search.md  # Phase 1 — GET /owners contract (unchanged, pinned)
├── checklists/
└── tasks.md             # Phase 2 (/speckit-tasks — not created here)
```

### Source Code (repository root)

```text
spring-petclinic-customers-service/
├── src/main/java/org/springframework/samples/petclinic/customers/
│   ├── web/OwnerResource.java          # findAll(lastName) — expected unchanged; edit only if new test fails
│   └── model/OwnerRepository.java      # unchanged
└── src/test/java/org/springframework/samples/petclinic/customers/web/
    └── OwnerResourceTest.java          # widen shouldReturnAllOwnersWhenTermIsBlank
```

**Structure Decision**: Existing customers-service layout (`web/` controllers, `model/` entities +
repositories) per `docs/architecture.md` §3. No new files in `src/main`.

## Implementation Approach

1. **Test (red/green check)** — in `OwnerResourceTest`, turn `shouldReturnAllOwnersWhenTermIsBlank`
   into a parameterized test (or one test with several requests) covering:
   - `GET /owners?lastName=%20`
   - `GET /owners?lastName=%20%20%20`
   - `GET /owners` with `.param("lastName", "   ")` (literal spaces)
   - `GET /owners?lastName=` + 40 × `%20` (longer than the 30-char limit)

   For each: stub `ownerRepository.findAll()` to return a known non-empty list; expect 200, the
   same JSON length; and call the existing `verifyFindAllOnly()` helper (findAll once, prefix search
   never). See research R2 for the mock-reset note and fallback shape.
2. **Production code** — run the test. Expected: green, no change to `OwnerResource`. If any case
   fails, make the minimal fix in `OwnerResource.findAll` so the blank check runs on the trimmed
   term before the length check, without altering non-blank trimming/length/prefix rules (FR-004).
3. **Non-regression** — leave all other `OwnerResourceTest` tests untouched; they cover absent,
   empty, trim+prefix, 30/31-char limits and response fields (FR-004, FR-005, SC-003).
4. **Verify** — `./mvnw -B verify -pl spring-petclinic-customers-service -am` (FR-007). See
   [quickstart.md](quickstart.md).

## Complexity Tracking

No Constitution violations; nothing to justify.
