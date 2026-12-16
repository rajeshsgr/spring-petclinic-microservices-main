## Specification Analysis Report

**Feature**: `specs/US-15-pet-names-sometimes-look-wrong-we-should`. There is no `.specify/extensions.yml`, so no pre- or post-analysis hooks ran.

**Permission note**: My first attempt to read all the files with one shell command was denied automatically, because this session has no way to approve prompts. I read each file individually instead. Nothing was skipped and no file was modified.

| ID | Category | Severity | Location(s) | Summary | Recommendation |
|----|----------|----------|-------------|---------|----------------|
| C1 | Coverage | LOW | spec.md:L74 (FR-002); tasks.md:L88 (T008) | FR-002 rejects a *missing* name on update. T008 tests the empty, whitespace-only and null cases on update, but not a body with no `name` field. T005 covers that case for create only. The code path is the same, so the risk is low. | Add `shouldRejectMissingPetNameOnUpdate` to T008. The T004 helper already supports leaving out the field. |
| U1 | Underspecification | LOW | spec.md:L35, L82 (US2 Independent Test, FR-010); tasks.md:L88; quickstart.md:L24 | The spec says to "read the pet back" and confirm the name is unchanged. The tasks prove this indirectly: the mocks show `findById` and `save` are never called. This is sound for a `@WebMvcTest` with mocks, but it is not the read-back check the spec describes. The optional manual curl check in quickstart §2 does read the pet back. | Accept the indirect check, and add a sentence to T008 saying why "no `findById`/`save`" means the data is unchanged. Alternatively, reword FR-010 to allow verification through the repository mocks. |
| I1 | Inconsistency | LOW | tasks.md:L50 (T003), L131 (T014) | T003 adds an empty private `checkPetName` stub that nothing calls yet, which may trigger an unused-method warning. T014 says to "remove the stub note if any remains", but T003 never creates a stub note, so the instruction is vague. | Either call the stub in T006/T009 only, or drop the stub from T003 and create the method in T006. Make T014's wording concrete. |
| I2 | Inconsistency | LOW | plan.md:L117-118 (Risks); spec.md:L65 | The plan accepts a behavior change: an invalid name sent with an unknown owner or pet now returns 400 instead of 404. The spec only guarantees unchanged behavior when the name is valid, so this does not contradict it. However, no spec edge case says this explicitly, and no test pins it down. | Optionally add a spec edge case ("an invalid name is reported before an unknown owner or pet") and a test. |

**Coverage Summary Table:**

| Requirement Key | Has Task? | Task IDs | Notes |
|-----------------|-----------|----------|-------|
| FR-001 blank-name-create-refused | Yes | T004, T005, T006 | Empty, whitespace-only, null and missing cases all covered |
| FR-002 blank-name-update-refused | Yes | T008, T009 | Missing-field case not tested (C1) |
| FR-003 over-30-chars-refused | Yes | T011, T012 | Create and update |
| FR-004 blank-wins | Yes | T011, T012 | `shouldReportBlankMessageForThirtyOneSpaces` |
| FR-005 no-trim-count-and-store | Yes | T006, T011, T012 | Trailing-space 30/31 tests |
| FR-006 nothing-saved-on-refusal | Yes | T005, T006, T008, T009, T011 | `never()` checks on the mocks |
| FR-007 valid-names-unchanged | Yes | T011, T007/T010/T013 | Exact-30-character test; existing tests rerun |
| FR-008 existing-error-format | Yes | T003, T004 | `ProblemDetail`, same as US-14 |
| FR-009 name-only-validated | Yes | T002, T015 | `birthDate`/`typeId` untouched; scope review |
| FR-010 required-tests | Yes | T005, T008, T011, T016 | See U1 |
| SC-001 | Yes | T005, T008 | |
| SC-002 | Yes | T011 | |
| SC-003 | Yes | T011, T013 | |
| SC-004 | N/A | — | Post-release outcome; excluded |
| SC-005 | Yes | T001, T016 | |

**Constrained-Field Coverage:**

| Field (`Entity.field`) | Canonical Location | Implementing Task IDs | Coverage / Consistency Notes |
|------------------------|--------------------|-----------------------|------------------------------|
| `PetRequest.name` | data-model.md:L10, L14-20 | T002, T006, T009, T012 | Cited explicitly. The task prose ("not blank", "> 30", "untrimmed", "blank first") matches the canonical rules. |
| `Pet.name` | data-model.md:L25-29 | T012 | Cited explicitly. The 30-character limit matches `VARCHAR(30)`. No schema change, which is consistent. |

**Constitution Alignment Issues:** None. The work stays in the customers-service `web/` package, adds no dependencies or packages, and touches no protected files. The changed endpoints are covered by JUnit 5 tests, `verify` is the gate, the input check returns a 4xx, and the branch name matches the required pattern.

**Unmapped Tasks:** None. T001 and T013–T016 are baseline, gate and polish tasks that trace back to SC-005 and Constitution II–V.

**Metrics:**
- Total requirements: 14 (10 FR + 4 buildable SC)
- Total tasks: 16
- Coverage: 100% (14/14)
- Ambiguities: 0
- Duplications: 0
- Critical issues: 0

### Next Actions
There are only LOW findings, so you can go ahead with `/speckit-implement`. Two optional improvements:
- Edit `tasks.md` by hand: add a test for a missing name field on update to T008 (C1), and tidy the stub wording in T003 and T014 (I1).
- Optionally run `/speckit-specify` to add the "invalid name is reported before an unknown owner or pet" edge case (I2) and to make the FR-010 verification wording clearer (U1).

Would you like me to suggest concrete remediation edits for the top 4 issues?

ANALYZE_RESULT critical=0 high=0 medium=0 low=4
