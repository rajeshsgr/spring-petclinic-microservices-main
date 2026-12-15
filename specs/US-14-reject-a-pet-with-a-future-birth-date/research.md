# Research: US-14 Reject a Pet with a Future Birth Date

**Feature**: `specs/US-14-reject-a-pet-with-a-future-birth-date` | **Date**: 2026-12-15

All findings come from reading the current code in `spring-petclinic-customers-service`
and `docs/architecture.md`. No new dependencies are considered (user constraint).

## Current state (what exists today)

- `web/PetRequest.java` is a record `(Date birthDate, String name, int typeId)`.
  `birthDate` is annotated `@JsonFormat(pattern = "yyyy-MM-dd")` **and `@PastOrPresent`**.
  `name` has `@Size(min = 1)`.
- `web/PetResource.java`:
  - `POST /owners/{ownerId}/pets` (`processCreationForm`) → looks up the owner (404 if missing),
    creates a `Pet`, calls the private `save(pet, petRequest)`.
  - `PUT /owners/*/pets/{petId}` (`processUpdateForm`) → `findPetById` (404 if missing), then
    `save(pet, petRequest)`.
  - Both use `@Valid @RequestBody PetRequest`.
- `model/Pet.java` stores `birthDate` as `java.util.Date` with `@Temporal(TemporalType.DATE)`.
- `PetResourceTest` (`@WebMvcTest(PetResource.class)`, `@MockitoBean` repositories, MockMvc)
  already has `shouldRejectFuturePetBirthdayOnUpdate` / `...OnPost` which only assert `400`
  (no message, no "nothing saved" check).
- There is no `@ControllerAdvice` / `@ExceptionHandler` in customers-service. `ResourceNotFoundException`
  uses `@ResponseStatus(NOT_FOUND)`, so its body is Spring Boot's default error JSON, which
  **does not include the message** (`server.error.include-message` defaults to `never`).

## R1 — Where and how to enforce the rule

**Decision**: An explicit check inside `PetResource`: one private method
(e.g. `checkBirthDateNotInFuture(PetRequest)`) called as the **first statement** of both
`processCreationForm` and `processUpdateForm`, before any repository call. On failure it throws
`ResponseStatusException(HttpStatus.BAD_REQUEST, "Birth date cannot be in the future")`.
The `@PastOrPresent` annotation is removed from `PetRequest.birthDate`.

**Rationale**:
- FR-004/intent: the check must run before any `save`. Running it first also means the update
  path never loads or mutates the `Pet` entity, so the old birth date is guaranteed to stay.
- FR-007: one method used by both paths → one rule.
- `@PastOrPresent` must go because (a) it runs during argument resolution, before the handler, and
  produces a `MethodArgumentNotValidException` whose default 400 body does not carry our message;
  (b) for `java.util.Date` it compares *instants*, not calendar dates (see R2), so "today" can be
  rejected on servers east of UTC — violating FR-005. Keeping both would give two rules that can
  disagree (violates FR-007).
- Works whether or not a Bean Validation provider is on the classpath (the module pom declares no
  `spring-boot-starter-validation`; this could not be checked with `dependency:tree` in this run),
  so the behaviour does not depend on a transitive dependency.
- Constitution II: stays in the controller, no service layer or new package.
- Constitution VI: input is still validated, now by an explicit check (explicitly allowed).

**Alternatives considered**:
- *Keep `@PastOrPresent`, only add `message = "..."`*: instant comparison bug (R2) remains, and the
  message still would not appear in the response body without extra handling. Rejected.
- *Custom constraint annotation + validator class*: more code (two new types) for one rule; message
  still needs an exception handler for `MethodArgumentNotValidException`. Rejected as heavier.
- *Global `@ControllerAdvice`*: new cross-cutting class affecting all controllers; not needed for one
  endpoint pair. Rejected.

## R2 — Comparing dates correctly ("today" in server default time zone)

**Decision**: Convert the incoming `Date` to the calendar date the client sent with
`birthDate.toInstant().atZone(ZoneOffset.UTC).toLocalDate()` and reject when it
`isAfter(LocalDate.now())` (`LocalDate.now()` = JVM default zone, FR-009). `null` is skipped (FR-008).

**Rationale**: `@JsonFormat(pattern = "yyyy-MM-dd")` without a `timezone` attribute makes Jackson
parse the string at midnight in the mapper's time zone, which is **UTC** by default (Spring Boot only
changes it if `spring.jackson.time-zone` is set; no such setting exists in this repo). Reading the
instant back in UTC therefore returns exactly the `yyyy-MM-dd` value the caller sent, independent of
the JVM zone. Comparing that `LocalDate` with `LocalDate.now()` gives "strictly after today" with
today accepted.

**Risk / note**: If the external config repo ever sets `spring.jackson.time-zone`, the UTC
conversion would need to follow it. Recorded as an assumption; no change to config in this story.

**Alternatives considered**:
- *Change `PetRequest.birthDate` to `LocalDate`*: cleaner, but changes how the date is converted to
  the stored `Date` and could change stored values on non-UTC servers (violates FR-006). Rejected.
- *Add `timezone` to `@JsonFormat`*: same stored-data risk. Rejected.
- *Inject a `java.time.Clock` bean for testability*: adds a bean/config for a single call; tests can
  use `LocalDate.now()` relative dates instead. Rejected (keep minimal).

## R3 — Getting the message into the HTTP 400 body

**Decision**: Add a controller-local handler in `PetResource`:
`@ExceptionHandler(ResponseStatusException.class) ProblemDetail ... { return ex.getBody(); }`.
The response is `400` with an RFC 9457 `application/problem+json` body whose `detail` is
`"Birth date cannot be in the future"`.

**Rationale**: `ResponseStatusException` alone is resolved via `sendError`, and Spring Boot's
default error body omits the message. A handler scoped to `PetResource` makes the message visible
without touching global config (`server.error.include-message` would expose messages of *all*
errors service-wide, and config belongs to the external config repo per Constitution V).
`ProblemDetail` is part of Spring Framework already on the classpath — no new dependency.
Only this new check throws `ResponseStatusException` inside `PetResource`
(`ResourceNotFoundException` is a plain `RuntimeException`), so existing 404 behaviour is unchanged.

**Alternatives considered**: `server.error.include-message: always` (global, config-repo concern) —
rejected; returning `ResponseEntity<String>` from the handlers — changes handler signatures/return
types, rejected.

## R4 — Test approach

**Decision**: Extend `PetResourceTest` (same `@WebMvcTest` + `@MockitoBean` + MockMvc style):
- Create future (tomorrow / +1 year) → `400`, `jsonPath("$.detail")` equals the message,
  `verify(petRepository, never()).save(any())`.
- Update future → `400`, message, `never().save(...)`, and a pet stub whose birth date is asserted
  unchanged.
- Create with today and with a past date → `201` as before.
- Update with today and with a past date → `204` as before, `save` called.
The two existing future-date tests are strengthened (message + no save) rather than duplicated.

**Rationale**: FR-010 requires tests in the existing class and style; `@WebMvcTest` does not need
HSQLDB, MySQL, Eureka or Config Server (Constitution IV).

**Note**: Tests use `LocalDate.now()`-relative dates; a run spanning midnight could in theory flake
for the "tomorrow" case. Accepted (same pattern as existing tests).
