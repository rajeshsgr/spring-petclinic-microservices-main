# Research: Reject Pets with Blank or Overly Long Names (US-15)

All Technical Context items were known from the code; no NEEDS CLARIFICATION remained. The items
below record the design decisions and the evidence behind them.

Evidence read: `spring-petclinic-customers-service/.../web/PetResource.java`, `PetRequest.java`,
`OwnerResource.java`, `model/Pet.java`, `db/hsqldb/schema.sql`, `PetResourceTest.java`, the module
`pom.xml`, `docs/architecture.md`, and the US-14 plan/research/implementation report.

---

## R1. How to validate the name: explicit check vs. Bean Validation annotations

**Decision**: An explicit check in `PetResource` (`checkPetName(PetRequest)`), called first in both
`processCreationForm` and `processUpdateForm`, before any repository call. Same approach as US-14's
`checkBirthDateNotInFuture`.

**Rationale**:
- The module `pom.xml` declares no `spring-boot-starter-validation`. Whether a Bean Validation
  provider (Hibernate Validator) arrives transitively could not be confirmed in this run
  (`dependency:tree` was not run). US-14 hit the same uncertainty. Without a provider,
  `@NotBlank`/`@Size` on `PetRequest` do nothing. The user input rules out adding the dependency.
- Even with a provider, a failed `@Valid` raises `MethodArgumentNotValidException`. Spring's default
  400 body for it does not include the constraint message in `detail`, so FR-008 would need a
  handler anyway. FR-004 (blank wins over too long) would also need extra work, because Bean
  Validation does not guarantee the order in which constraints are reported.
- An explicit check is a few lines, has a fixed order, and its behavior does not depend on the
  classpath. Constitution VI allows explicit checks.

**Alternatives considered**:
- `@NotBlank(message=…) @Size(max=30, message=…)` on `PetRequest` plus a
  `MethodArgumentNotValidException` handler: depends on an unconfirmed provider, and the order of
  the two messages is not fixed. Rejected.
- Adding `spring-boot-starter-validation`: ruled out by the user ("Add no new dependencies").
- A check in the `Pet` entity setter or a JPA `@PrePersist`: runs after the owner/pet lookup and
  inside persistence. It would turn bad input into a 500 rather than a 400. Rejected.

## R2. The existing `@Size(min = 1)` on `PetRequest.name`

**Decision**: Remove `@Size(min = 1)` (and its import) from `PetRequest.name`. The explicit check
covers that case.

**Rationale**: If a validation provider *is* on the classpath, `""` would fail `@Valid` first and
return Spring's default `MethodArgumentNotValidException` 400, which lacks the
"Pet name must not be blank" message. That would break FR-001/FR-002 for the empty-string case.
Removing the annotation makes the explicit check the only name rule, so the result is the same with
or without a provider. `@Valid` stays on the controller parameters, so the endpoint signatures and
any other constraints are unchanged.

**Alternatives considered**: Keep `@Size(min = 1)` and also handle `MethodArgumentNotValidException`:
two code paths for one rule, and the handler would also catch unrelated validation errors. Rejected.

## R3. What counts as blank and as a character

**Decision**:
- Blank: `name == null || name.isBlank()`. A missing JSON field and an explicit `null` both reach
  the record as `null`. `String.isBlank()` treats every `Character.isWhitespace` code point as
  whitespace (spaces, tabs, newlines).
- Length: `name.length() > 30`, on the untrimmed string as received.
- The blank check runs first, so 31+ spaces report the blank message (FR-004).
- An accepted name is passed to `pet.setName(...)` unchanged, with no trimming (FR-005).

**Rationale**: `String.length()` counts UTF-16 code units. That is what `@Size` and the HSQLDB
`VARCHAR(30)` column (`pets.name`) count, so a name that passes the check always fits the column.
`codePointCount` would let names with supplementary characters (e.g. emoji) through that are longer
than 30 UTF-16 units and could overflow the column. For ordinary names the two counts are the same.

**Alternatives considered**: Trim before checking the length: contradicts FR-005 and the
trailing-space edge case. Rejected.

## R4. Error response format

**Decision**: A private nested `InvalidPetNameException(String message)` thrown by `checkPetName`,
with a controller-local `@ExceptionHandler` that returns
`ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage())`. The two messages are
`static final String` constants in `PetResource`, next to `BIRTH_DATE_IN_FUTURE_MESSAGE`.

**Rationale**: FR-008 says to use the form the service already uses. US-14 introduced exactly this
form (`application/problem+json`, `detail` = message) for the other pet 400. Following the same
pattern keeps one error format and affects no other exception.

**Alternatives considered**:
- `throw new ResponseStatusException(BAD_REQUEST, msg)` with no handler, as in
  `OwnerResource.findAll`: whether `detail` carries the reason depends on
  `spring.mvc.problemdetails.enabled` and `server.error.include-message`, which live in the external
  config repo (Constitution V). That is not reliable. Rejected.
- Making US-14's `BirthDateInFutureException` generic and reusing it: possible, but it renames
  shipped code for no behavior gain. A second small exception type keeps US-14 untouched. Tasks may
  merge the two if review prefers.

## R5. Check order and "nothing is saved"

**Decision**: In both handlers, call `checkPetName` first and then `checkBirthDateNotInFuture`,
before `ownerRepository.findById` / `findPetById` / `save`.

**Rationale**: FR-006 says a refused request must save nothing. Rejecting before any repository call
guarantees that, and tests can prove it with Mockito `verify(..., never())`, the same technique
US-14 used. The spec leaves the message unspecified when both name and birth date are invalid; with
name-first, the name message is reported. An invalid name with an unknown owner or pet now returns
400 instead of 404. That is allowed: the spec only keeps existing behavior for *valid* names.

## R6. Testing approach

**Decision**: Add cases to the existing `PetResourceTest` (`@WebMvcTest(PetResource.class)`,
`test` profile, mocked repositories). Assert `status 400`, `application/problem+json`, and
`$.detail` equal to the exact message. Assert no `save` (and, for update, no `findById`), so the
stored pet cannot change. Cover the FR-010 minimum (blank create, blank update, 31-char create,
31-char update, 30-char create) plus the edge cases: whitespace-only, null/missing, 31 spaces
(blank wins), and trailing spaces (31 refused, 30 accepted and stored as submitted).

**Rationale**: Matches the existing test style. No MySQL, Config Server or Eureka is needed
(Constitution IV). The gate is `./mvnw -B verify -pl spring-petclinic-customers-service -am`.
