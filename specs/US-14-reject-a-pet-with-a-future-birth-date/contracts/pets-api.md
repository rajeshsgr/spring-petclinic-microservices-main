# Contract: customers-service pet endpoints (US-14 changes)

Paths are on customers-service. Through the gateway they are prefixed with `/api/customer`
(`StripPrefix=2`). Only the behaviour for a future `birthDate` changes; all other responses are
unchanged.

## Request body (both endpoints) — `PetRequest`

```json
{ "name": "Basil", "typeId": 6, "birthDate": "2020-01-01" }
```

`birthDate`: `yyyy-MM-dd`, optional. Must not be later than the server's current date.

## POST `/owners/{ownerId}/pets`

| Case | Status | Body |
|---|---|---|
| `birthDate` today, past or absent, owner exists | `201 Created` | Saved `Pet` JSON (unchanged) |
| `birthDate` later than today | `400 Bad Request` | Problem detail (below). Nothing stored. |
| Owner not found (birth date not in future) | `404 Not Found` | unchanged |

## PUT `/owners/*/pets/{petId}`

| Case | Status | Body |
|---|---|---|
| `birthDate` today, past or absent, pet exists | `204 No Content` | none (unchanged) |
| `birthDate` later than today | `400 Bad Request` | Problem detail (below). Pet unchanged. |
| Pet not found (birth date not in future) | `404 Not Found` | unchanged |

The future-date check runs first, so a future birth date returns 400 even when the owner/pet
does not exist; nothing is stored in either case.

## 400 response body

`Content-Type: application/problem+json`

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Birth date cannot be in the future",
  "instance": "/owners/1/pets"
}
```

Contractual parts: status `400` and `detail` == `Birth date cannot be in the future`.
Other fields follow Spring's `ProblemDetail` defaults.
