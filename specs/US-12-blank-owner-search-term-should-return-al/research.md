# Research: US-12 Blank Owner Search Term Returns All Owners

All Technical Context items were resolvable from the code and `docs/architecture.md`; no
NEEDS CLARIFICATION items remained. The findings below record the decisions.

## R1. Current behaviour of `GET /owners?lastName=...`

**Finding** (`spring-petclinic-customers-service/src/main/java/org/springframework/samples/petclinic/customers/web/OwnerResource.java`, `findAll`):

```text
term = lastName == null ? "" : lastName.trim()
if term is empty            -> ownerRepository.findAll()
if term.length() > 30       -> 400 BAD_REQUEST
otherwise                   -> ownerRepository.findByLastNameStartingWithIgnoreCase(term)
```

- Servlet/Spring MVC decodes `%20` before binding the `@RequestParam`, so `%20`, `%20%20%20`
  and literal spaces all arrive as a spaces-only `String`.
- `String.trim()` removes every char `<= U+0020` (spaces, tabs, CR/LF), so a whitespace-only term
  of any length becomes `""` **before** the length check. A 40-space term is therefore never
  rejected (FR-003).

**Decision**: The production code already satisfies FR-001 – FR-005. No production change is
required. The work is test coverage (FR-006) plus verification (FR-007).

**Rationale**: Changing working code adds regression risk with no benefit; the spec explicitly
allows "production changes only where they are needed".

**Alternatives considered**:
- *Replace `trim()` with `isBlank()`/`strip()`*: `strip()` also removes Unicode whitespace, which
  would change how non-blank terms with Unicode spaces are trimmed — forbidden by FR-004.
  Rejected.
- *Add `StringUtils.hasText` from Spring*: equivalent behaviour, pure churn. Rejected.
- *Add a repository method for blank handling*: violates "no new layers" spirit and is unneeded.
  Rejected.

## R2. Test approach for `shouldReturnAllOwnersWhenTermIsBlank`

**Finding**: `OwnerResourceTest` is a `@WebMvcTest(OwnerResource.class)` with `@ActiveProfiles("test")`
and a `@MockitoBean OwnerRepository`. A test `shouldReturnAllOwnersWhenTermIsBlank` exists but only
covers `?lastName=%20%20%20`. A helper `verifyFindAllOnly()` asserts `findAll()` once and
`findByLastNameStartingWithIgnoreCase` never.

**Decision**: Widen the existing test to cover, each as its own request, a single encoded space
(`?lastName=%20`), repeated encoded spaces (`?lastName=%20%20%20`), literal spaces via
`.param("lastName", "   ")`, and an over-length blank term (40 spaces, encoded) that must return
200, not 400. Preferred shape: a JUnit 5 `@ParameterizedTest` with `@ValueSource` named
`shouldReturnAllOwnersWhenTermIsBlank` (JUnit Jupiter params is already provided by
`spring-boot-starter-test`; no new dependency). `@MockitoBean` mocks are reset after every test
invocation, including each parameterized invocation (default `MockReset.AFTER`), so
`verifyFindAllOnly()`'s `times(1)` stays valid per case.

Each case also stubs `findAll()` to return a non-empty list and asserts the JSON length, so the
test proves "all owners returned", not just "status 200".

**Rationale**: Keeps the test name required by the intent, adds the forms FR-006 / SC-001 call for,
covers FR-003 explicitly, reuses existing helpers and style.

**Alternatives considered**:
- *Several separately named tests*: would still need one named `shouldReturnAllOwnersWhenTermIsBlank`;
  splitting obscures the single acceptance criterion. Acceptable fallback if the parameterized form
  conflicts with URL-template vs. `.param` usage (literal spaces need `.param`, encoded forms need a
  raw URI) — in that case use a `@MethodSource` supplying `RequestBuilder`s, or a plain test with
  several `mvc.perform` calls and `clearInvocations(ownerRepository)` between them.
- *`@SpringBootTest` + HSQLDB integration test*: heavier, and the web-layer test already exercises
  decoding + binding + controller logic. Not needed; the existing repository is unchanged.

## R3. Dependencies

**Decision**: No new dependencies (user constraint, Constitution I). JUnit 5 (incl. `junit-jupiter-params`),
Mockito, MockMvc and AssertJ all come from `spring-boot-starter-test`, already on the test classpath.

## R4. Verification command

**Decision**: `./mvnw -B verify -pl spring-petclinic-customers-service -am` (Constitution I/IV,
intent acceptance criterion).
