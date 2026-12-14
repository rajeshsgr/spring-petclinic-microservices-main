# Research: US-10 Search owners by last name

All Technical Context items were resolvable from the repository; no NEEDS CLARIFICATION remained.
Each decision below uses only what is already on the classpath (no new dependencies).

## R1. How the customers-service filters owners

- **Decision**: Add a Spring Data derived query to `OwnerRepository`:
  `List<Owner> findByLastNameStartingWithIgnoreCase(String lastName)`.
- **Rationale**: Spring Data JPA turns `StartingWith` into `LIKE :term%` and automatically escapes
  `%`, `_` and the escape character in the bound value (`EscapeCharacter.DEFAULT`, `\`), so FR-006
  (literal `%`/`_`) is met without hand-written escaping. `IgnoreCase` wraps both sides in `UPPER()`,
  which meets FR-004 on both HSQLDB and MySQL. Matching is anchored at the start of the name, so
  FR-005 holds.
- **Alternatives considered**:
  - `@Query` with JPQL `LIKE ... ESCAPE` and manual escaping: more code, same result.
  - JPA Specification / Criteria API: unnecessary for one optional parameter.
  - Filtering in memory after `findAll()`: wastes work and does not scale; rejected.
- **Note**: `UPPER(last_name)` prevents use of the `owners_last_name` index. At ≤1,000 owners a full
  scan is far below the 1 s target (SC-001), so no schema change is needed (matches the spec).

## R2. Endpoint shape and backward compatibility

- **Decision**: Extend the existing `GET /owners` handler (`OwnerResource.findAll`) with
  `@RequestParam(name = "lastName", required = false) String lastName`. Trim the value; if it is
  `null` or blank, call `ownerRepository.findAll()` exactly as today; otherwise call the new
  repository method.
- **Rationale**: FR-003/FR-007 require the same endpoint, same response type (`List<Owner>`) and an
  unchanged result when no term is given. The gateway route `/api/customer/**` →
  `lb://customers-service` with `StripPrefix=2` already forwards query strings (FR-013).
- **Alternatives considered**: a new `/owners/search` endpoint — rejected: needs no new route but
  adds a second shape to maintain, and the spec names `GET /owners?lastName=`.

## R3. Validation of the term (Constitution VI, FR-010)

- **Decision**: Explicit check in the controller after trimming: if the trimmed length is greater
  than 30, throw `ResponseStatusException(HttpStatus.BAD_REQUEST, "lastName must be at most 30 characters")`.
- **Rationale**: The limit applies *after* trimming (spec edge case), which a `@Size(max = 30)`
  annotation on the raw parameter cannot express (`"  dav" + 30 spaces` would be wrongly rejected).
  `ResponseStatusException` is part of `spring-web`, already used by the stack; no exception
  handler change is needed. The constant 30 matches `owners.last_name VARCHAR(30)`.
- **Alternatives considered**: `@Size(max = 30)` with method validation — rejected for the trimming
  reason above.

## R4. Result ordering

- **Decision**: No `OrderBy` is added; the derived query is left unordered, like `findAll()`.
- **Rationale**: Spec assumption "same order as the existing owners list; no new sort order". Both
  queries scan the same table without `ORDER BY`, so ordering behaviour is unchanged.

## R5. UI: when and how the search runs (gateway static Vue app)

Current state: `OwnersPage.js` loads all owners once and filters them **in the browser, on every
keystroke**, with `matchesQuery` (a "contains" match over *all* owner fields, including pets). This
conflicts with FR-002 (search only on Search/Enter) and FR-004/FR-005 (last-name prefix only).

- **Decision**:
  - Replace the live client-side filter with a server-side search. The form gets a Search button;
    `@submit.prevent` calls `search()`, so both the button and Enter (native form submit) trigger it.
  - The input gets `maxlength="30"` (FR-010). The term lives only in component state (`ref`), never
    in the route/query string (FR-011); navigating away and back re-creates the component with an
    empty box and the full list.
  - `search()` trims the term and requests `/api/customer/owners` when blank, or
    `/api/customer/owners?lastName=<encodeURIComponent(term)>` otherwise.
  - Extend `utils/useRequest.js` to also return its `run` function as `reload` (additive; the other
    six pages that call `useRequest` are unaffected). The page's load function reads the submitted
    term, so the initial mount and each search share one code path, including abort of an in-flight
    request and the existing loading spinner / `load-failure` handling (spec: "same error handling
    as today" when the service is unavailable).
  - A `400` from the service (over-long term sent directly) is caught inside the load function: it
    sets an inline message ("Search term must be 30 characters or fewer.") and leaves the current
    owners list untouched, instead of switching to the full-page failure view.
  - When the loaded list is empty, render a single table row / message "No owners found" instead of
    owner rows (FR-009, SC-005).
  - `utils/matchesQuery.js` becomes unused (only `OwnersPage.js` imports it) and is deleted.
- **Rationale**: Smallest change that follows the existing page patterns (`request`, `requireArray`,
  `useRequest`, `load-failure`). No new JS libraries.
- **Alternatives considered**:
  - Keep client-side filtering but make it prefix/last-name only: rejected — spec FR-003 requires the
    owners list capability (the service endpoint) to accept the term, and it would not exercise the
    server path at all.
  - Debounced live search: rejected by FR-002.
- **Behaviour change to note in the PR**: the old box also matched first name, city, pets, etc.,
  anywhere in the text, live. After this change it matches last-name prefix only, on submit. This is
  the intended behaviour of US-10.

## R6. Table columns

- **Decision**: Keep the table exactly as today (Name = first + last name link, Address, City,
  Telephone, Pets).
- **Rationale**: The spec says "same columns as today"; FR-008 lists first name, last name, city and
  telephone, all of which are already shown. Removing Address/Pets would contradict "exactly as
  today" (US3). The spec's column list is read as a minimum, not a replacement.

## R7. Test strategy without new dependencies (Constitution IV, FR-012)

- **Decision**:
  - `OwnerResourceTest` (new, `@WebMvcTest(OwnerResource.class)` + `@MockitoBean` repository,
    `@ActiveProfiles("test")`) — mirrors the existing `PetResourceTest`: absent/empty/blank term
    calls `findAll()`; non-blank term is trimmed and passed to the new method; 31-char term → 400 and
    no repository call; 30-char term accepted; response JSON shape is identical.
  - `OwnerSearchIntegrationTest` (new, `@SpringBootTest` + `@AutoConfigureMockMvc`,
    `@ActiveProfiles("test")`, HSQLDB `schema.sql`/`data.sql`) — exercises the real query end to end
    against seed data: prefix match (`dav` → Betty & Harold Davis), case-insensitivity
    (`DAVIS`/`davis`), non-start term (`vis`) → empty, literal `%` and `_` → empty, no match (`Zzzz`)
    → empty array, absent/blank → all 10 owners. Test-only owners (e.g. "Davidson", "McDavid",
    "D_vis", "%Smith") are inserted within a `@Transactional` test so they roll back.
- **Rationale**: `@DataJpaTest` lives in a separate test module in Spring Boot 4 that is not on the
  customers-service classpath; adding it would violate "no new dependencies". `@SpringBootTest` +
  `@AutoConfigureMockMvc` are provided by the existing `spring-boot-starter-test` /
  `spring-boot-starter-webmvc-test`. The `test` profile already disables Config Server and Eureka.
- **UI**: The gateway has no JavaScript test tooling (no `package.json`); adding one would be a new
  dependency. UI behaviour is validated manually via `quickstart.md`. Gateway Java tests are run
  unchanged to confirm nothing regressed (no route or Java change in the gateway).
