# Contract: Owner search — `GET /owners`

Service: `customers-service`. Through the gateway: `GET /api/customer/owners` (`StripPrefix=2`).
This contract is **unchanged** by US-12 (FR-005); it is recorded here to pin the blank-term behaviour.

## Request

| Part | Value |
|---|---|
| Method | `GET` |
| Path | `/owners` |
| Query param | `lastName` — optional `String` |

## Behaviour

| `lastName` | Status | Body |
|---|---|---|
| absent | 200 | all owners |
| empty (`?lastName=`) | 200 | all owners |
| whitespace only, any length, literal or URL-encoded (`%20`, `%20%20%20`, 40 × `%20`) | 200 | all owners (identical to absent) |
| non-blank, trimmed length ≤ 30 | 200 | owners whose `lastName` starts with the trimmed term, case-insensitive |
| non-blank, trimmed length &gt; 30 | 400 | Spring error body; message `lastName must be at most 30 characters` |

## Response body (200)

JSON array of owner objects; each element has exactly the existing fields:

```json
[
  {
    "id": 1,
    "firstName": "George",
    "lastName": "Franklin",
    "address": "110 W. Liberty St.",
    "city": "Madison",
    "telephone": "6085551023",
    "pets": [ { "id": 1, "name": "Leo", "birthDate": "2010-09-07", "type": { "id": 1, "name": "cat" } } ]
  }
]
```

An empty array is returned when no owners match (or none exist).
