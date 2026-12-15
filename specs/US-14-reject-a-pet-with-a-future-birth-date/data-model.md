# Data Model: US-14 Reject a Pet with a Future Birth Date

No schema change, no entity change. This story only adds a validation rule on request input.

## PetRequest (web request type, `web/PetRequest.java`) — changed

| Field | Type | JSON format | Validation (after this story) |
|---|---|---|---|
| `birthDate` | `java.util.Date` | `"yyyy-MM-dd"` | Optional (null allowed, unchanged). If present, its calendar date MUST NOT be after today (server default zone). Enforced by an explicit check in `PetResource`; the `@PastOrPresent` annotation is **removed** (see research R1/R2). |
| `name` | `String` | string | `@Size(min = 1)` — unchanged |
| `typeId` | `int` | number | unchanged |

### Rule BD-1 — Birth date not in the future

- Input: `birthDate` → calendar date `d` = `birthDate` read in UTC (the zone Jackson parsed it in).
- `today` = `LocalDate.now()` (JVM default time zone).
- `d.isAfter(today)` → reject with HTTP 400, message `Birth date cannot be in the future`.
- `d == today` or earlier → accept. `birthDate == null` → accept (unchanged behaviour).
- Applied identically to create and update (single shared check, FR-007), before any repository call.

## Pet (JPA entity, `model/Pet.java`) — unchanged

`id`, `name`, `birthDate` (`@Temporal(DATE)`), `type` (→ `PetType`), `owner` (→ `Owner`).
Table `pets`. No column, constraint or mapping changes.

## State transitions

| Request | Birth date | Result | Stored data |
|---|---|---|---|
| Create | future | 400 | No new pet; `save` never called |
| Create | today / past / null | 201 (as before) | New pet saved (as before) |
| Update | future | 400 | Pet not loaded, not modified; `save` never called |
| Update | today / past / null | 204 (as before) | Pet updated (as before) |
