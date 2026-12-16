# Data Model: Reject Pets with Blank or Overly Long Names (US-15)

No schema change, no migration, no new entity. This feature adds request validation for one existing
field.

## PetRequest (web request record, `customers/web/PetRequest.java`)

| Field | Type | Rule before US-15 | Rule after US-15 |
|---|---|---|---|
| `name` | `String` | `@Size(min = 1)` (only enforced if a Bean Validation provider is present) | **Required, not blank, ≤ 30 characters**, checked explicitly in `PetResource` (annotation removed, see research R2) |
| `birthDate` | `Date` (`yyyy-MM-dd`) | optional, not in the future (US-14) | unchanged |
| `typeId` | `int` | none | unchanged |

### Name validation rules (in order, first failure wins)

1. `name == null` (missing or explicit null) **or** `name.isBlank()` (empty / whitespace only)
   → 400 `"Pet name must not be blank"`.
2. `name.length() > 30` (untrimmed, UTF-16 units as received) → 400
   `"Pet name must be at most 30 characters"`.
3. Otherwise the name is accepted and stored **exactly as submitted** (no trim).

Both rules apply identically to create (`POST`) and update (`PUT`). They run before any repository
access.

## Pet (JPA entity, `customers/model/Pet.java`, table `pets`)

| Column | Type | Change |
|---|---|---|
| `name` | `VARCHAR(30)` | None. The new 30-character limit matches the existing column width. |
| `birth_date`, `type_id`, `owner_id` | — | None |

- Existing rows with blank or long names are not touched (spec edge case). They are subject to the
  rules only when next updated.
- A refused update performs no `findById`/`save`, so no stored field changes (FR-006).

## Owner

Unchanged. Used only as the parent when a pet is created.

## State transitions

None. Validation is stateless and happens per request.
