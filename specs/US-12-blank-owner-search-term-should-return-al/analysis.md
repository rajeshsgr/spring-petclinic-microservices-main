## Specification Analysis Report

**Feature**: `specs/US-12-blank-owner-search-term-should-return-al` · **Artifacts**: spec.md, plan.md, tasks.md, plus data-model.md, research.md and the constitution v1.0.0.

I read the files with the Read tool because a Bash call to the prerequisite script was denied (it used a shell variable that couldn't be checked first). All required files exist, and `.specify/extensions.yml` does not exist, so no hooks apply.

I also checked the code that the tasks name. `OwnerResourceTest` already has every test that T004 and T005 list, plus the `verifyFindAllOnly()` helper and a `@MockitoBean` repository. `OwnerResource.findAll` trims the term (`trim()`), returns all owners when the result is empty, then applies the `MAX_LAST_NAME_SEARCH_LENGTH = 30` check. The root `pom.xml` declares Spring Boot 4.2.0 and Spring Cloud 2026.0.0, which matches the plan.

| ID | Category | Severity | Location(s) | Summary | Recommendation |
|----|----------|----------|-------------|---------|----------------|
| I1 | Inconsistency | MEDIUM | research.md:L47-48, tasks.md:L66, plan.md:L89-90 | research.md R2's preferred shape is `@ParameterizedTest` with `@ValueSource`. tasks.md T002 prefers `@MethodSource` supplying `RequestBuilder`s, and the plan allows either a parameterized test or several requests. A `@ValueSource` of strings sent through `.param` would send `%20` as literal text rather than an encoded space, which would not test the encoded form FR-006 requires. | Make research.md R2 match T002 (`@MethodSource` with `RequestBuilder`s). T002 is the version to follow during implementation. |
| I2 | Inconsistency (field identity) | MEDIUM | tasks.md:L66, L70, L94; data-model.md:L14, L20-36 | T002, T003 and T005 tie the 30-character search limit to `Owner.lastName`. In data-model.md that limit belongs to the request-only **Search term** (`MAX_LAST_NAME_SEARCH_LENGTH`, non-blank terms only). `Owner.lastName` is a separate constraint: the database column, VARCHAR(30). Both are 30, so nothing contradicts today, but the tasks mix up a stored field with a request parameter. | In the tasks, cite "data-model.md › Search term (`lastName` query param) validation rules" for the limit. Mention `Owner.lastName` only as the field the prefix filter matches. |
| C1 | Coverage | LOW | spec.md:L65, L91 (SC-001); tasks.md:L56-59 | SC-001 covers "1 to at least 40 spaces, literal **or** URL-encoded". T002 tests literal spaces only at length 3 and the 40-space case only in encoded form. The spec's "mixed literal and encoded spaces" edge case has no test case. | Optionally add a 40-literal-space `.param` case and a mixed case (e.g. `+%20 `) to the T002 cases. |
| C2 | Coverage | LOW | spec.md:L68 | The edge case "No owners registered → a blank term returns an empty list" has no task. The code path is the same `findAll()`, so the risk is minimal. | Optionally add one case that stubs `findAll()` to return an empty list, or state in tasks.md that the existing `findAll()` path already covers it. |
| A1 | Ambiguity | LOW | spec.md:L66; data-model.md:L30 | The spec handles tabs and line breaks conditionally ("if the existing blank check already treats them…"). data-model.md settles it: `trim()` removes them, so they count as blank. No task checks that. | Change the spec edge case to state the actual behaviour, or say that no test is required for it. |
| U1 | Underspecification | LOW | spec.md:L102; plan.md:L26 | The spec assumes the tests run against an in-memory database. The plan uses `@WebMvcTest` with a mocked `OwnerRepository`, so no database is involved. This doesn't conflict with Constitution IV, but the wording is misleading. | Change the assumption to "web-layer tests with a mocked repository under the `test` profile". |

**Coverage Summary Table:**

| Requirement Key | Has Task? | Task IDs | Notes |
|-----------------|-----------|----------|-------|
| FR-001 blank-term-is-no-filter | Yes | T002, T003 | Covers the encoded, repeated, literal and over-length forms |
| FR-002 no-filter-returns-all | Yes | T002, T004 | JSON length check plus `verifyFindAllOnly()` |
| FR-003 blank-skips-length-check | Yes | T002 (40×`%20`), T003 | |
| FR-004 non-blank-unchanged | Yes | T003, T005 | Existing trim, prefix and 30/31-character tests |
| FR-005 path/param/shape-unchanged | Yes | T003, T005, T007 | `shouldReturnSameOwnerFieldsAsUnfilteredList` |
| FR-006 test `shouldReturnAllOwnersWhenTermIsBlank` | Yes | T002 | Keeps the method name |
| FR-007 build and suite pass | Yes | T001, T006 | `./mvnw -B verify -pl spring-petclinic-customers-service -am` |
| SC-001 100% of spaces-only searches return all owners | Partial | T002 | See C1 |
| SC-002 0 spaces-only searches rejected | Yes | T002 | 40-space case expects 200 |
| SC-003 non-blank checks keep the same outcomes | Yes | T001, T005 | |
| SC-004 blank test passes, zero failing tests | Yes | T003, T006 | |

**Constrained-Field Coverage:**

| Field | Canonical Location | Implementing Task IDs | Coverage / Consistency Notes |
|-------|--------------------|-----------------------|------------------------------|
| `Owner.lastName` (VARCHAR(30)) | data-model.md:L14 | — (entity unchanged) | No task implements or changes the entity column. Tasks cite this field for the search limit instead (I2). |
| Search term `lastName`: max 30, non-blank only, after trimming | data-model.md:L20-36 | T003, T005 (T002 cites the classification) | Task values match the canonical rules (30, non-blank only, after `trim()`). There is no contradiction, only the imprecise citation in I2. |

**Constitution Alignment Issues:** None. The plan's Constitution Check covers principles I–VII:
- **Module scope (III):** only customers-service is touched.
- **Protected files (V):** T007 checks that none are changed.
- **Input validation (VI):** the explicit check and the 400 response for over-length non-blank terms stay.
- **Tests (IV):** no test is skipped or deleted, per T004, T005 and T006.

**Unmapped Tasks:** None. T001 and T007 are baseline and scope checks that serve FR-007 and Constitution III/V.

**Metrics:**
- Total requirements: 11 (FR-001 to FR-007, SC-001 to SC-004)
- Total tasks: 7
- Coverage: 100% of requirements have at least one task (SC-001 only partly, see C1)
- Ambiguity count: 1
- Duplication count: 0
- Critical issues: 0

### Next Actions
- There are no CRITICAL or HIGH issues, so you can go ahead with `/speckit-implement`.
- When writing the test, follow T002's `@MethodSource` + `RequestBuilder` shape, not research.md's `@ValueSource` (I1).
- Optional improvements:
  - Edit tasks.md by hand to fix the citation for the 30-character limit (I2) and add the 40-literal-space and mixed-space cases (C1).
  - Run `/speckit-specify` to tighten the wording of the tabs edge case and the database assumption (A1, U1).

Would you like me to suggest concrete remediation edits for the top 2 issues? I won't apply anything; this run was read-only and I changed no files.

ANALYZE_RESULT critical=0 high=0 medium=2 low=4
