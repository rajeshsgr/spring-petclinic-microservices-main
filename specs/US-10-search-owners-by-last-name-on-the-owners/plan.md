# Implementation Plan: Search owners by last name on the owners list

**Branch**: `feature/US-10-search-owners-by-last-name-on-the-owners` | **Date**: 2026-12-14 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/US-10-search-owners-by-last-name-on-the-owners/spec.md`

## Summary

Add an optional `lastName` query parameter to the existing `GET /owners` endpoint in
customers-service. Blank/absent ⇒ unchanged `findAll()`; otherwise trim, reject if longer than 30
characters (400), and return owners whose last name starts with the term, case-insensitive, with
`%`/`_` treated literally, via a Spring Data derived query
(`findByLastNameStartingWithIgnoreCase`). In the api-gateway's Vue UI, replace the owners page's
live client-side "contains" filter with a Search button / Enter submit that calls
`/api/customer/owners?lastName=...` through the existing gateway route, and show "No owners found"
for empty results. No new dependencies, no schema, route or configuration changes.
Details and alternatives: [research.md](research.md).

## Technical Context

**Language/Version**: Java 17; browser ES modules (Vue 3, already vendored in the gateway's static UI)

**Primary Dependencies**: Spring Boot 4.2.0 (WebMVC, Data JPA), Spring Cloud 2026.0.0 Gateway (unchanged) — no new dependencies

**Storage**: HSQLDB (default and tests), MySQL (`mysql` profile); existing `owners` table, no schema change

**Testing**: JUnit 5, Spring Boot test (`@WebMvcTest`, `@SpringBootTest` + `@AutoConfigureMockMvc`), Mockito, AssertJ, `test` profile with HSQLDB; manual UI validation (no JS test tooling exists)

**Target Platform**: Linux containers via docker-compose (local Docker host); browser UI served by api-gateway

**Project Type**: Microservices web application (Maven multi-module)

**Performance Goals**: search result on screen ≤ 1 s with ≤ 1,000 owners (SC-001)

**Constraints**: term ≤ 30 chars after trim; response shape identical to unfiltered list; no gateway route/config change; touch only customers-service and api-gateway

**Scale/Scope**: 1 endpoint extended, 1 repository method, 1 UI page + 1 shared UI helper (additive), 2 new test classes

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principle | Check | Pre-design | Post-design |
|---|---|---|---|
| I. Java 17 / Boot / Maven stack | Only existing stack; no new libs, languages or build tools | PASS | PASS |
| II. Existing service layout | Controller change in `customers/web/OwnerResource`; query in `customers/model/OwnerRepository`; no service/repository package. Gateway UI stays in `static/scripts/pages` and `utils` | PASS | PASS |
| III. Module isolation & REST | Only `spring-petclinic-customers-service` and `spring-petclinic-api-gateway` (both named in spec); UI → gateway `lb://` route → service; no cross-service data or Maven deps | PASS | PASS |
| IV. Tested & verified | New/changed endpoint covered by `OwnerResourceTest` (WebMvc) and `OwnerSearchIntegrationTest` (HSQLDB, `test` profile); `verify` for both modules; no tests skipped | PASS | PASS |
| V. Protected files & external config | No edits to Jenkinsfiles, `.github/`, `docker-compose.yml`, root `pom.xml`, `docs/architecture.md`, or `application.yml` | PASS | PASS |
| VI. Input validation & secrets | `lastName` trimmed and length-checked, 400 on violation; LIKE wildcards escaped by Spring Data; no secrets | PASS | PASS |
| VII. Branch/commit/PR | Branch `feature/US-10-...` matches the regex; commits/PR title to start with `US-10` (this run does not commit) | PASS | PASS |

Architecture constraints: customers-service reads only its own `owners` table; no schema change.
No conflict with `docs/architecture.md`. **Result: all gates pass; Complexity Tracking not needed.**

## Project Structure

### Documentation (this feature)

```text
specs/US-10-search-owners-by-last-name-on-the-owners/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/
│   ├── owners-list-api.md   # GET /owners?lastName= contract
│   └── owners-list-ui.md    # Owners screen behaviour contract
└── tasks.md             # Phase 2 output (/speckit-tasks — not created here)
```

### Source Code (repository root)

```text
spring-petclinic-customers-service/
├── src/main/java/org/springframework/samples/petclinic/customers/
│   ├── model/OwnerRepository.java          # + findByLastNameStartingWithIgnoreCase(String)
│   └── web/OwnerResource.java              # findAll(@RequestParam lastName optional): trim, ≤30 check, branch
└── src/test/java/org/springframework/samples/petclinic/customers/web/
    ├── OwnerResourceTest.java              # NEW @WebMvcTest: param handling, 400, shape, findAll fallback
    └── OwnerSearchIntegrationTest.java     # NEW @SpringBootTest + HSQLDB: real prefix/case/wildcard/no-match

spring-petclinic-api-gateway/
└── src/main/resources/static/scripts/
    ├── pages/OwnersPage.js                 # Search button + submit, maxlength=30, server search,
    │                                       # "No owners found", inline 400 message
    ├── utils/useRequest.js                 # additive: also return `reload` (existing `run`)
    └── utils/matchesQuery.js               # DELETE (only user was OwnersPage)
```

**Structure Decision**: Existing Maven modules and their existing package layouts (Constitution II).
No new packages, modules, routes or configuration. Gateway Java code and `application.yml` are not
changed; the gateway module is touched only for its static UI.

## Implementation Notes

- **Controller** (`OwnerResource.findAll`): keep the method signature's return type `List<Owner>`
  and the `@GetMapping` mapping. `String term = lastName == null ? "" : lastName.trim();`
  blank ⇒ `findAll()`; `term.length() > 30` ⇒ `ResponseStatusException(BAD_REQUEST)`; else
  `findByLastNameStartingWithIgnoreCase(term)`. Use a named constant for 30.
- **UI**: the page's `useRequest` loader reads a `submittedTerm` ref; `search()` sets it from the
  trimmed `query` and calls `reload()`. Inside the loader, a 400 `ApiError` sets `searchError` and
  returns without changing `owners`; any other error rethrows (existing failure view). Clear
  `searchError` on each new search.
- **Behaviour change**: the old box filtered live on any field ("contains"); it now searches
  last-name prefix on submit only. Call this out in the PR description.
- **Gateway tests**: no gateway Java change, but run `verify` on the module to prove no regression.

## Complexity Tracking

Not applicable — no constitution violations.
