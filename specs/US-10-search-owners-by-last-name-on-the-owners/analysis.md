## Specification Analysis Report

**Feature**: `specs/US-10-search-owners-by-last-name-on-the-owners`. I checked spec.md, plan.md, tasks.md, data-model.md and the constitution v1.0.0. I also spot-checked the current code: `OwnersPage.js`, `OwnerResource.java`, the existing tests, and where `matchesQuery` is used.

| ID | Category | Severity | Location(s) | Summary | Recommendation |
|----|----------|----------|-------------|---------|----------------|
| C1 | Coverage | MEDIUM | spec.md:L101 (SC-001); plan.md:L33 | SC-001 sets a target: results on screen within 1 s with up to 1,000 owners. No task measures or checks this. The plan restates the target but no task delivers it. | Add a check to T018 (time a search in the quickstart walkthrough). Or explicitly mark SC-001 as met by design and not tested. |
| I1 | Inconsistency | MEDIUM | spec.md:L17, L28, L94 (US1, FR-008); tasks.md:L91 (T012); `OwnersPage.js:45-49` | The spec says the list has 4 columns: first name, last name, city, telephone. The real table has 5: Name, Address, City, Telephone, Pets. T012 uses `colspan="5"` and T007 keeps the markup "unchanged", so the tasks follow the code, not the spec. | Change FR-008 and US1 to "the same columns as today (Name, Address, City, Telephone, Pets)" so the acceptance check matches the screen. |
| U1 | Underspecification | LOW | spec.md:L86 (FR-009), L58 (US3 AS1); tasks.md:L91 (T012) | FR-009 only covers the case where a **search** returns nothing. T012 shows "No owners found" whenever `owners` is empty, including the first load when there are no owners at all. Today that case shows an empty table, so this is a small change to the "exactly as today" behaviour. | Say in the spec that the message also appears on an empty unfiltered list, or limit T012 to searches with a term. |
| I2 | Inconsistency | LOW | spec.md:L9 | The spec points to the intent file as `specs/US-10/intent.md`. The file is actually `specs/US-10-search-owners-by-last-name-on-the-owners/intent.md`. | Fix the path. |
| I3 | Inconsistency | LOW | tasks.md:L45, L63 | Phase 2 blocks all story work, so T002 and T003 are done before T005 and T006. The note that T005/T006 "must fail before T002/T003" therefore can't happen in the stated order. The note's own fallback ("or be confirmed against them immediately") covers this, but the wording is contradictory. | Reword the note as "write tests first; if Phase 2 is already done, confirm they pass", or move T005/T006 ahead of T003. |
| A1 | Ambiguity | LOW | spec.md:L113 (Assumptions); data-model.md:L31 | The spec says the existing `owners.last_name` index makes the 1 s target achievable. But the match uses `UPPER(last_name) LIKE …`, which a plain index usually can't serve. At 1,000 rows a full table scan is still fast, so the target holds; only the stated reason is wrong. | Rephrase the assumption: the data set is small enough without index use. |
| U2 | Underspecification | LOW | spec.md:L70 (non-ASCII edge case) | No test or task covers the non-ASCII case (for example "Ö"). FR-012 doesn't require one, so this is only advisory. | Optionally add an "ö"/"Ö" case to T006, or leave it as manual validation. |

**Coverage Summary Table**

| Requirement Key | Has Task? | Task IDs | Notes |
|-----------------|-----------|----------|-------|
| FR-001 search box + button | Yes | T007 | |
| FR-002 submit only (button or Enter) | Yes | T007 | Manual check (T018) |
| FR-003 optional term; blank returns all | Yes | T003, T013, T014, T015 | |
| FR-004 prefix match, ignores case, trimmed | Yes | T002, T003, T005, T006 | |
| FR-005 no match mid-name | Yes | T002, T006 | |
| FR-006 `%` and `_` matched literally | Yes | T002, T006 | |
| FR-007 same response shape | Yes | T005 | |
| FR-008 same columns | Yes | T007 | See I1 |
| FR-009 "No owners found" | Yes | T011, T012 | See U1 |
| FR-010 >30 chars rejected; input limited to 30 | Yes | T003, T005, T006, T007, T008 | |
| FR-011 term never stored | Yes | T007, T015 | |
| FR-012 automated tests | Yes | T005, T006, T011, T013, T014 | All listed cases are covered |
| FR-013 no route or config change | Yes | T017 | |
| SC-001 ≤1 s at 1,000 owners | **No** | — | C1 |
| SC-002 100% precision and recall | Yes | T006 | |
| SC-003 one search action finds the owner | Yes | T007, T018 | Manual |
| SC-004 unfiltered list unchanged | Yes | T001, T014, T016 | |
| SC-005 empty result shows the message | Yes | T012 | |

**Constrained-Field Coverage**

| Field (`Entity.field`) | Canonical Location | Implementing Task IDs | Coverage / Consistency Notes |
|------------------------|--------------------|-----------------------|------------------------------|
| `Owner.lastName` (VARCHAR(30)) | data-model.md:L14 | T002, T003 | Cited; the 30-character constant matches |
| `Search term.Presence` | data-model.md:L28 | T003 (T013 is a test) | Cited; consistent |
| `Search term.Normalisation` | data-model.md:L29 | T003 | Cited; consistent (trim before the length check) |
| `Search term.Length` (≤30, else 400) | data-model.md:L30 | T003, T007 | Cited; 400 and `maxlength="30"` match |
| `Search term.Match` | data-model.md:L31 | T002 | Cited; consistent (Spring Data escapes the wildcards) |
| `Search term.Persistence` | data-model.md:L32 | T007, T015 | Cited; consistent |
| `Search term.Name` | data-model.md:L27 | T003 (name not cited) | This is the parameter's name, not a constraint. T003 uses `lastName`, which matches. Not flagged. |
| Other `Owner.*` fields | data-model.md:L12-18 | — | Read only and unchanged, so no implementing task applies |

**Constitution Alignment Issues**: None.
- **I (stack):** no new libraries.
- **II (layout):** changes stay in `web/` and `model/`.
- **III (modules):** only the 2 modules named in the spec are touched.
- **IV (tests):** JUnit 5 tests cover the changed endpoint and the new repository method, on the HSQLDB `test` profile, and `verify` runs for both modules.
- **V (protected files):** T017 guards these.
- **VI (input validation):** the term is trimmed, length-checked, and rejected with a 400.
- **VII (branch/commit naming):** the branch name matches; commits are deferred.

**Unmapped Tasks**: None. T001, T009, T010 and T016–T018 are setup, cleanup or verification tasks that support FR-012, FR-013 and SC-004.

**Metrics**
- Total requirements: 18 (13 FR + 5 SC)
- Total tasks: 18
- Coverage: 94% (17 of 18)
- Ambiguity count: 1
- Duplication count: 0
- Critical issues: 0

## Next Actions

There are no CRITICAL or HIGH issues, so you can go ahead with `/speckit-implement`. Suggested fixes first:
- **I1 and U1:** edit spec.md by hand, or run `/speckit-specify` with a refinement, to correct the column list and say when the empty-list message appears.
- **C1:** add a timing check to T018 in tasks.md, or record SC-001 as met by design.
- **I2, I3, A1:** small wording fixes in spec.md and tasks.md.

There is no `.specify/extensions.yml`, so there were no before or after hooks to run. No files were changed.

Would you like me to suggest concrete remediation edits for the top 3 issues (C1, I1, U1)?

ANALYZE_RESULT critical=0 high=0 medium=2 low=5
