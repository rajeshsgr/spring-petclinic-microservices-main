# Contract: customers-service pet endpoints (US-15 changes)

Paths are on customers-service. Through the gateway they are prefixed with `/api/customer`
(`StripPrefix=2`). Only the behavior for an invalid `name` changes; all other responses, including
US-14's future-birth-date 400, are unchanged.

## Request body (both endpoints): `PetRequest`

```json
{ "name": "Basil", "typeId": 6, "birthDate": "2020-01-01" }
```

`name`: required. Must not be null, missing, empty or whitespace only. At most 30 characters,
counted as submitted (no trimming). Stored exactly as submitted.

## POST `/owners/{ownerId}/pets`

| Case | Status | Body |
|---|---|---|
| Valid name (1–30 chars, not blank), other fields valid, owner exists | `201 Created` | Saved `Pet` JSON (unchanged) |
| Name null / missing / empty / whitespace only (any length) | `400 Bad Request` | Problem detail, `detail` = `Pet name must not be blank`. Nothing stored. |
| Name not blank and longer than 30 characters | `400 Bad Request` | Problem detail, `detail` = `Pet name must be at most 30 characters`. Nothing stored. |
| Valid name, owner not found | `404 Not Found` | unchanged |

## PUT `/owners/*/pets/{petId}`

| Case | Status | Body |
|---|---|---|
| Valid name, other fields valid, pet exists | `204 No Content` | none (unchanged) |
| Name null / missing / empty / whitespace only | `400 Bad Request` | `detail` = `Pet name must not be blank`. Pet unchanged. |
| Name not blank and longer than 30 characters | `400 Bad Request` | `detail` = `Pet name must be at most 30 characters`. Pet unchanged. |
| Valid name, pet not found | `404 Not Found` | unchanged |

The name check runs first, before the birth-date check and before any owner or pet lookup. So an
invalid name returns 400 even when the owner or pet does not exist, and nothing is stored. When both
name and birth date are invalid, the name message is reported (the spec leaves this open).

## 400 response body

`Content-Type: application/problem+json` (same form as US-14)

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Pet name must not be blank",
  "instance": "/owners/1/pets"
}
```

Contractual parts: status `400`, and `detail` is exactly one of:

- `Pet name must not be blank`
- `Pet name must be at most 30 characters`

Other fields follow Spring's `ProblemDetail` defaults.
